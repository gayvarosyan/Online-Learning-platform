package com.learnhub.enrollmentservice.assistant;

import java.util.List;

public interface AssistantService {

    List<ChatMessageResponse> getHistory(Long userId);

    ChatMessageResponse chat(Long userId, String message);

    ChatMessageResponse recommend(Long userId);

    ChatMessageResponse explainLesson(Long userId, Long courseId, Long lessonId);

    ChatMessageResponse summarizeMaterial(Long userId, Long lessonId, Long materialId);
}
