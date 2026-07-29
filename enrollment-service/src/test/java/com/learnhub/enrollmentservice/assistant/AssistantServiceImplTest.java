package com.learnhub.enrollmentservice.assistant;

import com.learnhub.enrollmentservice.achievement.Achievement;
import com.learnhub.enrollmentservice.achievement.AchievementRepository;
import com.learnhub.enrollmentservice.achievement.AchievementType;
import com.learnhub.enrollmentservice.ai.AiTextGenerationService;
import com.learnhub.enrollmentservice.client.CourseClient;
import com.learnhub.enrollmentservice.client.LessonDto;
import com.learnhub.enrollmentservice.client.LessonMaterialDto;
import com.learnhub.enrollmentservice.client.UserLookupHelper;
import com.learnhub.enrollmentservice.entity.Enrollment;
import com.learnhub.enrollmentservice.exception.ResourceNotFoundException;
import com.learnhub.enrollmentservice.repository.EnrollmentRepository;
import com.learnhub.enrollmentservice.streak.StreakResponse;
import com.learnhub.enrollmentservice.streak.StreakService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantServiceImplTest {

    @Mock
    private AiMessageRepository aiMessageRepository;

    @Mock
    private AiTextGenerationService aiTextGenerationService;

    @Mock
    private EnrollmentRepository enrollmentRepository;

    @Mock
    private AchievementRepository achievementRepository;

    @Mock
    private StreakService streakService;

    @Mock
    private CourseClient courseClient;

    @Mock
    private UserLookupHelper userLookupHelper;

    @Mock
    private MaterialDownloader materialDownloader;

    @Mock
    private PdfTextExtractor pdfTextExtractor;

    @InjectMocks
    private AssistantServiceImpl assistantService;

    @BeforeEach
    void setUp() {
        lenient().when(aiMessageRepository.save(any())).thenAnswer(inv -> {
            AiMessage message = inv.getArgument(0);
            message.setId(1L);
            message.setCreatedAt(java.time.Instant.now());
            return message;
        });
        lenient().when(enrollmentRepository.findByUserId(anyLong())).thenReturn(List.of());
        lenient().when(achievementRepository.findByUserId(anyLong())).thenReturn(List.of());
        lenient().when(streakService.getStreak(anyLong())).thenReturn(new StreakResponse(0, 0, 0, null));
        lenient().when(userLookupHelper.resolveFullName(anyLong(), any())).thenReturn("Jane Doe");
    }

    @Test
    void getHistory_returnsOrderedMessages() {
        AiMessage userMsg = AiMessage.builder().id(1L).userId(9L).role(AiMessageRole.USER).content("hi").createdAt(java.time.Instant.now()).build();
        when(aiMessageRepository.findByUserIdOrderByCreatedAtAsc(9L)).thenReturn(List.of(userMsg));

        List<ChatMessageResponse> history = assistantService.getHistory(9L);

        assertThat(history).hasSize(1);
        assertThat(history.get(0).role()).isEqualTo("USER");
        assertThat(history.get(0).content()).isEqualTo("hi");
    }

    @Test
    void chat_savesUserAndAssistantMessagesAndReturnsAssistantReply() {
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.of("Hello Jane!"));

        ChatMessageResponse response = assistantService.chat(9L, "Hi there");

        assertThat(response.role()).isEqualTo("ASSISTANT");
        assertThat(response.content()).isEqualTo("Hello Jane!");
        verify(aiMessageRepository, org.mockito.Mockito.times(2)).save(any());
    }

    @Test
    void chat_fallsBackToGenericMessageWhenAiUnavailable() {
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.empty());

        ChatMessageResponse response = assistantService.chat(9L, "Hi there");

        assertThat(response.content()).contains("trouble reaching my AI backend");
    }

    @Test
    void recommend_includesLearningContextInPrompt() {
        when(enrollmentRepository.findByUserId(9L)).thenReturn(List.of(Enrollment.builder().id(1L).userId(9L).courseId(2L).build()));
        when(achievementRepository.findByUserId(9L)).thenReturn(List.of(
                Achievement.builder().id(1L).userId(9L).type(AchievementType.WELCOME_ABOARD).description("x").build()));
        when(streakService.getStreak(9L)).thenReturn(new StreakResponse(4, 4, 4, null));
        when(aiTextGenerationService.generate(any())).thenAnswer(inv -> {
            String prompt = inv.getArgument(0);
            assertThat(prompt).contains("Jane Doe").contains("1 course(s)").contains("1 achievement(s)").contains("4 day(s)");
            return Optional.of("Keep it up!");
        });

        ChatMessageResponse response = assistantService.recommend(9L);

        assertThat(response.content()).isEqualTo("Keep it up!");
    }

    @Test
    void explainLesson_returnsExplanationBasedOnLessonContent() {
        when(courseClient.getLessons(2L)).thenReturn(List.of(new LessonDto(5L, 2L, "Intro to Java", "Java is a language...")));
        when(aiTextGenerationService.generate(any())).thenAnswer(inv -> {
            String prompt = inv.getArgument(0);
            assertThat(prompt).contains("Intro to Java").contains("Java is a language...");
            return Optional.of("Java is a programming language used to build apps.");
        });

        ChatMessageResponse response = assistantService.explainLesson(9L, 2L, 5L);

        assertThat(response.content()).isEqualTo("Java is a programming language used to build apps.");
    }

    @Test
    void explainLesson_throwsWhenLessonNotFound() {
        when(courseClient.getLessons(2L)).thenReturn(List.of());

        assertThatThrownBy(() -> assistantService.explainLesson(9L, 2L, 5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void explainLesson_throwsNotFoundInsteadOfNpeWhenFeignReturnsNull() {
        when(courseClient.getLessons(2L)).thenReturn(null);

        assertThatThrownBy(() -> assistantService.explainLesson(9L, 2L, 5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void chat_truncatesOverlongAiReplyBeforePersisting() {
        String overlong = "x".repeat(5000);
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.of(overlong));

        ChatMessageResponse response = assistantService.chat(9L, "Hi");

        assertThat(response.content()).hasSize(4000);
    }

    @Test
    void summarizeMaterial_returnsSummaryForPdf() throws Exception {
        LessonMaterialDto material = new LessonMaterialDto(3L, 5L, "notes.pdf", "application/pdf", 1000L, "http://s3/notes.pdf");
        when(courseClient.getMaterials(5L)).thenReturn(List.of(material));
        when(materialDownloader.download("http://s3/notes.pdf")).thenReturn(new byte[]{1, 2, 3});
        when(pdfTextExtractor.extractText(any())).thenReturn("Some extracted PDF text.");
        when(aiTextGenerationService.generate(any())).thenReturn(Optional.of("A short summary."));

        ChatMessageResponse response = assistantService.summarizeMaterial(9L, 5L, 3L);

        assertThat(response.content()).isEqualTo("A short summary.");
    }

    @Test
    void summarizeMaterial_returnsFriendlyMessageForNonPdf() {
        LessonMaterialDto material = new LessonMaterialDto(3L, 5L, "video.mp4", "video/mp4", 1000L, "http://s3/video.mp4");
        when(courseClient.getMaterials(5L)).thenReturn(List.of(material));

        ChatMessageResponse response = assistantService.summarizeMaterial(9L, 5L, 3L);

        assertThat(response.content()).contains("only summarize PDF documents");
    }

    @Test
    void summarizeMaterial_returnsFriendlyMessageWhenDownloadFails() {
        LessonMaterialDto material = new LessonMaterialDto(3L, 5L, "notes.pdf", "application/pdf", 1000L, "http://s3/notes.pdf");
        when(courseClient.getMaterials(5L)).thenReturn(List.of(material));
        when(materialDownloader.download(any())).thenThrow(new RuntimeException("connection refused"));

        ChatMessageResponse response = assistantService.summarizeMaterial(9L, 5L, 3L);

        assertThat(response.content()).contains("couldn't access");
    }

    @Test
    void summarizeMaterial_throwsWhenMaterialNotFound() {
        when(courseClient.getMaterials(5L)).thenReturn(List.of());

        assertThatThrownBy(() -> assistantService.summarizeMaterial(9L, 5L, 3L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void summarizeMaterial_throwsNotFoundInsteadOfNpeWhenFeignReturnsNull() {
        when(courseClient.getMaterials(5L)).thenReturn(null);

        assertThatThrownBy(() -> assistantService.summarizeMaterial(9L, 5L, 3L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
