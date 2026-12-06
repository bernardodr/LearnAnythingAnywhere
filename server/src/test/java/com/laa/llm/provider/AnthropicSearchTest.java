package com.laa.llm.provider;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;

import com.laa.llm.Calls;
import com.laa.llm.ChatMessage;
import com.sun.net.httpserver.HttpServer;

/**
 * {@link AnthropicSearch} (issue #91) against a stand-in for Anthropic's API on this machine, so it runs with no key and
 * no network: what it sends (the basic web search tool, its limits, never code execution) and how it reads the reply
 * (only the final answer, every request's tokens and searches, a paused turn carried on).
 */
class AnthropicSearchTest {

    private HttpServer server;
    private final Deque<String> replies = new ArrayDeque<>();
    private final List<String> requests = new ArrayList<>();
    private AnthropicSearch search;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = replies.removeFirst().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        var model = AnthropicChatModel.builder().options(AnthropicChatOptions.builder()
                .apiKey("test-key").baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .timeout(Duration.ofSeconds(5)).maxRetries(0).model("claude-sonnet-5-5").build()).build();
        search = new AnthropicSearch(model.getAnthropicClient());
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsTheBasicSearchToolAndKeepsOnlyTheFinalAnswer() {
        replies.add(message("end_turn", 1200, 80, 2, """
                {"type": "text", "text": "I'll look for trustworthy pages.", "citations": null},
                %s,
                {"type": "text", "text": "{\\"sources\\": [{\\"title\\": \\"Polaris\\", ", "citations": null},
                {"type": "text", "text": "\\"url\\": \\"https://example.org/polaris\\"}]}", "citations": null}
                """.formatted(searchAndResult("srvtoolu_1"))));

        ProviderReply reply = search.call(request(List.of("nasa.gov")));

        assertThat(reply.text()).isEqualTo("{\"sources\": [{\"title\": \"Polaris\", \"url\": \"https://example.org/polaris\"}]}");
        assertThat(reply.tokensIn()).isEqualTo(1200);
        assertThat(reply.tokensOut()).isEqualTo(80);
        assertThat(reply.searches()).isEqualTo(2);
        String sent = requests.getFirst().replace(" ", "");
        assertThat(sent).contains("\"type\":\"web_search_20250305\"", "\"max_uses\":3", "\"allowed_domains\":[\"nasa.gov\"]",
                "\"model\":\"claude-sonnet-5-5\"", "\"max_tokens\":16000").doesNotContain("code_execution");
    }

    @Test
    void aPausedTurnIsSentBackAndCarriesOnWithEveryRequestCounted() {
        replies.add(message("pause_turn", 900, 40, 1, """
                {"type": "text", "text": "Searching.", "citations": null},
                %s
                """.formatted(searchAndResult("srvtoolu_1"))));
        replies.add(message("end_turn", 1500, 60, 1, """
                %s,
                {"type": "text", "text": "{\\"sources\\": []}", "citations": null}
                """.formatted(searchAndResult("srvtoolu_2"))));

        ProviderReply reply = search.call(request(null));

        assertThat(requests).hasSize(2);
        assertThat(requests.get(1)).contains("srvtoolu_1").as("the paused turn went back as the assistant's").contains("\"assistant\"");
        assertThat(requests.getFirst()).doesNotContain("allowed_domains");
        assertThat(reply.text()).isEqualTo("{\"sources\": []}");
        assertThat(reply.tokensIn()).isEqualTo(2400);
        assertThat(reply.tokensOut()).isEqualTo(100);
        assertThat(reply.searches()).isEqualTo(2);
    }

    private static ProviderRequest request(List<String> domains) {
        return new ProviderRequest(Calls.RESEARCH, "claude-sonnet-5-5", "Find sources.",
                List.of(ChatMessage.user("Find sources for this lesson.")), Map.of("maxTokens", 16000), null, domains);
    }

    private static String searchAndResult(String id) {
        return """
                {"type": "server_tool_use", "id": "%1$s", "name": "web_search", "input": {"query": "polaris"}},
                {"type": "web_search_tool_result", "tool_use_id": "%1$s", "content": [
                  {"type": "web_search_result", "url": "https://example.org/polaris", "title": "Polaris", "encrypted_content": "e1", "page_age": null}]}
                """.formatted(id);
    }

    private static String message(String stopReason, int in, int out, int searches, String content) {
        return """
                {"id": "msg_test", "type": "message", "role": "assistant", "model": "claude-sonnet-5-5",
                 "stop_reason": "%s", "stop_sequence": null, "content": [%s],
                 "usage": {"input_tokens": %d, "output_tokens": %d, "server_tool_use": {"web_search_requests": %d}}}
                """.formatted(stopReason, content, in, out, searches);
    }
}
