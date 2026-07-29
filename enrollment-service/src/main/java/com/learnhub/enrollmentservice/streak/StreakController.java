package com.learnhub.enrollmentservice.streak;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/streaks")
@RequiredArgsConstructor
@Tag(name = "Streak", description = "Daily learning streak tracking")
public class StreakController {

    private final StreakService streakService;

    @GetMapping
    @Operation(summary = "Get a user's current and longest daily learning streak")
    public ResponseEntity<StreakResponse> getStreak(@RequestParam Long userId) {
        return ResponseEntity.ok(streakService.getStreak(userId));
    }
}
