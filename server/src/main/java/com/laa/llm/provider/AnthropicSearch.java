package com.laa.llm.provider;

import java.util.ArrayList;
import java.util.List;

import com.anthropic.client.AnthropicClient;
import com.anthropic.models.messages.ContentBlock;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.ServerToolUsage;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.WebSearchTool20250305;

import com.laa.llm.ChatMessage;

/**
 * The calls that search the web ({@code Task.Needs.webSearch}: today a lesson's sources, issue #82), sent to Anthropic
 * with its own Java SDK rather than through Spring AI (issue #91).
 *
 * <p>Why not Spring AI: it always sends the newer web search tool, which runs its searches inside code execution, and
 * it skips the code-execution parts of the reply ("Unsupported content block type"). On the one real run, the search
 * hit its limit inside that code and no source came back. This class sends the basic web search tool
 * ({@code web_search_20250305}: plain searches, results straight into the model's context, no code execution), reads
 * every block of the reply, and keeps only the model's final answer: the text after its last search.
 *
 * <p>The client is the one Spring AI built for Anthropic (same key, address, timeout and retries), so tests' canary
 * settings apply here too. Only {@link SpringAiProviderClient} uses this, for the Anthropic provider; any other provider
 * refuses search calls. Costs: the tokens, plus up to {@link #MAX_SEARCHES} searches a call, each billed.
 */
final class AnthropicSearch {

    /** The most web searches one call may run (Anthropic bills each one; failed searches count too). */
    static final long MAX_SEARCHES = 3;
    /** How many times a paused turn ({@code pause_turn}: a long search turn the API stopped early) is sent back. */
    private static final int MAX_CONTINUATIONS = 2;
    private static final long DEFAULT_MAX_TOKENS = 16_000;

    private final AnthropicClient client;

    AnthropicSearch(AnthropicClient client) {
        this.client = client;
    }

    /**
     * Runs one search call: the system prompt and messages as given, with the web search tool (limited to the
     * request's sites, a child-safe reader's, when it names any).
     *
     * @param request the call; its {@code outputSchema} is ignored (a search call gets its schema as instructions, and
     *                the gateway reads the JSON out of the answer)
     * @return the final answer's text, the tokens used across every request, and the searches run
     * @throws RuntimeException the SDK's errors, unchanged: the gateway classifies them and tries the next provider
     */
    ProviderReply call(ProviderRequest request) {
        WebSearchTool20250305.Builder search = WebSearchTool20250305.builder().maxUses(MAX_SEARCHES);
        if (request.searchDomains() != null) search.allowedDomains(request.searchDomains());
        long maxTokens = request.params().get(SpringAiProviderClient.MAX_TOKENS) instanceof Number n ? n.longValue() : DEFAULT_MAX_TOKENS;
        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(request.model())
                .maxTokens(maxTokens)
                .addTool(search.build());
        if (request.system() != null && !request.system().isBlank()) params.system(request.system());
        for (ChatMessage m : request.messages()) {
            switch (m.role()) {
                case USER -> params.addUserMessage(m.content());
                case ASSISTANT -> params.addAssistantMessage(m.content());
            }
        }

        List<ContentBlock> blocks = new ArrayList<>();
        long in = 0;
        long out = 0;
        long searches = 0;
        for (int turn = 0; ; turn++) {
            Message reply = client.messages().create(params.build());
            blocks.addAll(reply.content());
            in += reply.usage().inputTokens();
            out += reply.usage().outputTokens();
            searches += reply.usage().serverToolUse().map(ServerToolUsage::webSearchRequests).orElse(0L);
            boolean paused = reply.stopReason().map(StopReason.PAUSE_TURN::equals).orElse(false);
            if (!paused || turn >= MAX_CONTINUATIONS) break;
            // A paused turn is sent back as it is, with nothing added, and the model carries on where it stopped.
            params.addMessage(reply);
        }
        return new ProviderReply(answer(blocks), positiveOrNull(in), positiveOrNull(out), (int) searches);
    }

    /**
     * The model's final answer: the text blocks after its last non-text block (a search or its results). Earlier text
     * is its running commentary ("I'll search for…"), which isn't part of the answer. With citations on, one answer
     * comes as several text blocks in a row, so they're joined as they are.
     */
    static String answer(List<ContentBlock> blocks) {
        int start = 0;
        for (int i = 0; i < blocks.size(); i++) {
            if (!blocks.get(i).isText()) start = i + 1;
        }
        StringBuilder text = new StringBuilder();
        for (ContentBlock b : blocks.subList(start, blocks.size())) b.text().ifPresent(t -> text.append(t.text()));
        if (text.isEmpty()) { // ended on a search with no words after it: fall back to everything it wrote
            for (ContentBlock b : blocks) b.text().ifPresent(t -> text.append(t.text()).append('\n'));
        }
        return text.toString().strip();
    }

    private static Integer positiveOrNull(long n) {
        return n <= 0 ? null : (int) n;
    }
}
