package com.learnhub.enrollmentservice.assistant;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/assistant")
@RequiredArgsConstructor
@Tag(name = "Assistant", description = "AI learning assistant")
public class AssistantController {

    private final AssistantService assistantService;

    @GetMapping("/history")
    @Operation(summary = "Get a user's conversation history with the assistant")
    public ResponseEntity<List<ChatMessageResponse>> getHistory(@RequestParam Long userId) {
        return ResponseEntity.ok(assistantService.getHistory(userId));
    }

    @PostMapping("/chat")
    @Operation(summary = "Send a message to the assistant")
    public ResponseEntity<ChatMessageResponse> chat(@RequestParam Long userId, @Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(assistantService.chat(userId, request.message()));
    }

    @PostMapping("/recommend")
    @Operation(summary = "Ask the assistant for personalized learning recommendations")
    public ResponseEntity<ChatMessageResponse> recommend(@RequestParam Long userId) {
        return ResponseEntity.ok(assistantService.recommend(userId));
    }

    @PostMapping("/explain-lesson")
    @Operation(summary = "Ask the assistant to explain a lesson")
    public ResponseEntity<ChatMessageResponse> explainLesson(
            @RequestParam Long userId, @RequestParam Long courseId, @RequestParam Long lessonId) {
        return ResponseEntity.ok(assistantService.explainLesson(userId, courseId, lessonId));
    }

    @PostMapping("/summarize-material")
    @Operation(summary = "Ask the assistant to summarize a lesson material (PDF)")
    public ResponseEntity<ChatMessageResponse> summarizeMaterial(
            @RequestParam Long userId, @RequestParam Long lessonId, @RequestParam Long materialId) {
        return ResponseEntity.ok(assistantService.summarizeMaterial(userId, lessonId, materialId));
    }
}
