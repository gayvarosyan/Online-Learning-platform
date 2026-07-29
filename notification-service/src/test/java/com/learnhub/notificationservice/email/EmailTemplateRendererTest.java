package com.learnhub.notificationservice.email;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailTemplateRendererTest {

    private final EmailTemplateRenderer renderer = new EmailTemplateRenderer();

    @Test
    void render_substitutesPlaceholders() {
        String html = renderer.render("welcome", Map.of("fullName", "Jane Doe"));

        assertThat(html).contains("Jane Doe");
        assertThat(html).doesNotContain("{{fullName}}");
    }

    @Test
    void render_throwsWhenTemplateMissing() {
        assertThatThrownBy(() -> renderer.render("does-not-exist", Map.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does-not-exist");
    }
}
