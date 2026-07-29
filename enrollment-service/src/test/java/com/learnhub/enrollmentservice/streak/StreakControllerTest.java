package com.learnhub.enrollmentservice.streak;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StreakControllerTest {

    private final StreakService streakService = Mockito.mock(StreakService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new StreakController(streakService)).build();
    }

    @Test
    void getStreak_returns200WithStreakData() throws Exception {
        when(streakService.getStreak(9L)).thenReturn(new StreakResponse(4, 6, 8, LocalDate.now()));

        mockMvc.perform(get("/api/streaks").param("userId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(4))
                .andExpect(jsonPath("$.longestStreak").value(6))
                .andExpect(jsonPath("$.totalActiveDays").value(8));
    }
}
