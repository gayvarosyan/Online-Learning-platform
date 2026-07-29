package com.learnhub.enrollmentservice.assistant;

import com.learnhub.enrollmentservice.achievement.AchievementRepository;
import com.learnhub.enrollmentservice.ai.AiTextGenerationService;
import com.learnhub.enrollmentservice.client.CourseClient;
import com.learnhub.enrollmentservice.client.LessonDto;
import com.learnhub.enrollmentservice.client.LessonMaterialDto;
import com.learnhub.enrollmentservice.client.UserLookupHelper;
import com.learnhub.enrollmentservice.exception.ResourceNotFoundException;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.streak.StreakService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AssistantServiceImpl implements AssistantService {

    private static final String GENERIC_FALLBACK =
            "I'm having trouble reaching my AI backend right now. Please try again in a moment.";
    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final int MAX_MESSAGE_CONTENT_CHARS = 4000;

    private final AiMessageRepository aiMessageRepository;
    private final AiTextGenerationService aiTextGenerationService;
    private final EnrollmentRepository enrollmentRepository;
    private final AchievementRepository achievementRepository;
    private final StreakService streakService;
    private final CourseClient courseClient;
    private final UserLookupHelper userLookupHelper;
    private final MaterialDownloader materialDownloader;
    private final PdfTextExtractor pdfTextExtractor;

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getHistory(Long userId) {
        return aiMessageRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ChatMessageResponse chat(Long userId, String message) {
        save(userId, AiMessageRole.USER, message);
        String prompt = "You are LearnHub's friendly AI learning assistant. " + learningContext(userId)
                + "\n\nRespond helpfully and concisely to the student's message.\n\nStudent: " + message;
        return respond(userId, prompt);
    }

    @Override
    @Transactional
    public ChatMessageResponse recommend(Long userId) {
        save(userId, AiMessageRole.USER, "Give me personalized learning recommendations.");
        String prompt = "You are LearnHub's friendly AI learning assistant. " + learningContext(userId)
                + "\n\nBased on this, give the student 2-3 short, specific, encouraging recommendations for "
                + "what to do next in their learning journey.";
        return respond(userId, prompt);
    }

    @Override
    @Transactional
    public ChatMessageResponse explainLesson(Long userId, Long courseId, Long lessonId) {
        LessonDto lesson = findLesson(courseId, lessonId);
        save(userId, AiMessageRole.USER, "Explain the lesson: " + lesson.title());
        String prompt = "You are LearnHub's friendly AI learning assistant. Explain the following lesson in "
                + "simple, encouraging terms for a student who is just learning it.\n\nLesson title: "
                + lesson.title() + "\n\nLesson content:\n" + truncate(lesson.content(), 3000);
        return respond(userId, prompt);
    }

    @Override
    @Transactional
    public ChatMessageResponse summarizeMaterial(Long userId, Long lessonId, Long materialId) {
        List<LessonMaterialDto> materials = courseClient.getMaterials(lessonId);
        LessonMaterialDto material = (materials == null ? Collections.<LessonMaterialDto>emptyList() : materials).stream()
                .filter(candidate -> candidate.id().equals(materialId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Material not found with id: " + materialId));
        save(userId, AiMessageRole.USER, "Summarize the document: " + material.fileName());

        if (!PDF_CONTENT_TYPE.equalsIgnoreCase(material.contentType())) {
            return save(userId, AiMessageRole.ASSISTANT,
                    "I can currently only summarize PDF documents, and \"" + material.fileName() + "\" isn't one.");
        }

        try {
            byte[] bytes = materialDownloader.download(material.downloadUrl());
            String text = pdfTextExtractor.extractText(bytes);
            if (text.isBlank()) {
                return save(userId, AiMessageRole.ASSISTANT,
                        "I couldn't find any readable text in \"" + material.fileName() + "\".");
            }
            String prompt = "Summarize the following document for a student in a few short, clear sentences.\n\n"
                    + "Document: " + material.fileName() + "\n\n" + truncate(text, 6000);
            return respond(userId, prompt);
        } catch (Exception e) {
            log.warn("Could not summarize material={}: {}", materialId, e.getMessage());
            return save(userId, AiMessageRole.ASSISTANT,
                    "I couldn't access \"" + material.fileName() + "\" right now. Please try again later.");
        }
    }

    private ChatMessageResponse respond(Long userId, String prompt) {
        String reply = aiTextGenerationService.generate(prompt).orElse(GENERIC_FALLBACK);
        return save(userId, AiMessageRole.ASSISTANT, reply);
    }

    private LessonDto findLesson(Long courseId, Long lessonId) {
        List<LessonDto> lessons = courseClient.getLessons(courseId);
        return (lessons == null ? Collections.<LessonDto>emptyList() : lessons).stream()
                .filter(lesson -> lesson.id().equals(lessonId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Lesson not found with id: " + lessonId));
    }

    private String learningContext(Long userId) {
        String name = userLookupHelper.resolveFullName(userId, "the student");
        int enrollmentCount = enrollmentRepository.findByUserId(userId).size();
        int achievementCount = achievementRepository.findByUserId(userId).size();
        int currentStreak = streakService.getStreak(userId).currentStreak();
        return "The student's name is " + name + ". They are enrolled in " + enrollmentCount
                + " course(s), have earned " + achievementCount + " achievement(s), and have a current "
                + "learning streak of " + currentStreak + " day(s).";
    }

    private String truncate(String text, int maxChars) {
        return text.length() <= maxChars ? text : text.substring(0, maxChars);
    }

    private ChatMessageResponse save(Long userId, AiMessageRole role, String content) {
        AiMessage saved = aiMessageRepository.save(AiMessage.builder()
                .userId(userId)
                .role(role)
                .content(truncate(content, MAX_MESSAGE_CONTENT_CHARS))
                .build());
        return toResponse(saved);
    }

    private ChatMessageResponse toResponse(AiMessage message) {
        return new ChatMessageResponse(message.getRole().name(), message.getContent(), message.getCreatedAt());
    }
}
