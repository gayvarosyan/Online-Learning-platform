package com.learnhub.enrollmentservice.ai;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LmStudioAiServiceTest {

    private HttpServer server;
    private int port;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        port = server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void generate_returnsMessageContentOnSuccess() {
        server.createContext("/v1/chat/completions", exchange -> {
            String body = "{\"choices\":[{\"message\":{\"content\":\"You did great!\"}}]}";
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        LmStudioProperties properties = new LmStudioProperties("http://127.0.0.1:" + port, "local-model", 2000, 0.8, 100);
        LmStudioAiService service = new LmStudioAiService(properties);

        Optional<String> result = service.generate("Congratulate the learner");

        assertThat(result).contains("You did great!");
    }

    @Test
    void generate_returnsEmptyWhenServerUnavailable() {
        server.start();
        int deadPort = port;
        server.stop(0);

        LmStudioProperties properties = new LmStudioProperties("http://127.0.0.1:" + deadPort, "local-model", 500, 0.8, 100);
        LmStudioAiService service = new LmStudioAiService(properties);

        Optional<String> result = service.generate("Congratulate the learner");

        assertThat(result).isEmpty();
    }

    @Test
    void generate_returnsEmptyWhenChoicesMissing() {
        server.createContext("/v1/chat/completions", exchange -> {
            String body = "{\"choices\":[]}";
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();

        LmStudioProperties properties = new LmStudioProperties("http://127.0.0.1:" + port, "local-model", 2000, 0.8, 100);
        LmStudioAiService service = new LmStudioAiService(properties);

        Optional<String> result = service.generate("Congratulate the learner");

        assertThat(result).isEmpty();
    }
}
