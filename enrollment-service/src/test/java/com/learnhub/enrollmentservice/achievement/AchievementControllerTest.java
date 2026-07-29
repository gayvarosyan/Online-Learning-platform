package com.learnhub.enrollmentservice.achievement;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AchievementControllerTest {

    private final AchievementService achievementService = Mockito.mock(AchievementService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AchievementController(achievementService)).build();
    }

    @Test
    void getByUser_returns200WithCatalog() throws Exception {
        when(achievementService.getCatalogForUser(9L)).thenReturn(List.of(
                new AchievementResponse("WELCOME_ABOARD", "Welcome Aboard", "You enrolled!", true, Instant.now()),
                new AchievementResponse("EAGER_LEARNER", "Eager Learner", "Enroll in 5 courses.", false, null)));

        mockMvc.perform(get("/api/achievements").param("userId", "9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WELCOME_ABOARD"))
                .andExpect(jsonPath("$[0].earned").value(true))
                .andExpect(jsonPath("$[1].earned").value(false));
    }
}
