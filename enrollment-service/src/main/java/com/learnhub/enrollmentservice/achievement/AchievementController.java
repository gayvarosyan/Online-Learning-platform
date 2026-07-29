package com.learnhub.enrollmentservice.achievement;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/achievements")
@RequiredArgsConstructor
@Tag(name = "Achievement", description = "Gamified learning achievements")
public class AchievementController {

    private final AchievementService achievementService;

    @GetMapping
    @Operation(summary = "List the full achievement catalog for a user, earned and locked")
    public ResponseEntity<List<AchievementResponse>> getByUser(@RequestParam Long userId) {
        return ResponseEntity.ok(achievementService.getCatalogForUser(userId));
    }
}
