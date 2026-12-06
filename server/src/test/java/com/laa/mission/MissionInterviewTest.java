package com.laa.mission;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.laa.IntegrationTest;
import com.laa.llm.Calls;
import com.laa.llm.Provider;
import com.laa.llm.provider.fake.FailureMode;

/** The preface: streamed mission interview, mission card, MISSION.md (BRIEF section 6.2, milestone M2). */
class MissionInterviewTest extends IntegrationTest {

    private static final Map<String, Object> EDITED = Map.of(
            "headline", "Climb a V3 by spring",
            "why", "You want to climb V3 problems with your friends by spring.",
            "successLooksLike", List.of("Send a V3 at the gym", "Read a problem before climbing it"),
            "constraints", List.of("Two sessions a week"),
            "outOfScope", List.of()); // the learner cleared "Saving for later": theirs to clear, unlike the AI

    private static final String EXPECTED_MISSION_MD = """
            # Mission: Bouldering

            ## Why
            You want to climb V3 problems with your friends by spring.

            ## Success looks like
            - Send a V3 at the gym
            - Read a problem before climbing it

            ## Constraints
            - Two sessions a week

            ## Out of scope
            - None stated yet
            """;

    @Test
    void aFullPrefaceEndsInAMissionCardAndAnExactMissionMd() {
        String learner = login("preface@test.dev");
        String id = newTextbook(learner, "Bouldering");
        String base = "/textbooks/" + id + "/mission";

        // Opening question: no answer yet.
        SseResp open = sse(base + "/messages", learner, null);
        assertThat(open.status()).as(open.raw()).isEqualTo(200);
        assertThat(open.text()).startsWith("[FAKE] Hello!");
        assertThat(open.named("done").getFirst().data().get("interviewComplete").asBoolean()).isFalse();
        assertThat(open.named("draft")).isEmpty();

        SseResp first = sse(base + "/messages", learner, Map.of("content", "I want to climb V3 with my friends by spring."));
        assertThat(first.text()).contains("What would success look like");
        assertThat(first.named("token")).hasSize(1); // sent in one piece, once it has been checked (BRIEF section 8)

        SseResp last = sse(base + "/messages", learner, Map.of("content", "Sending a V3 at my gym, twice a week."));
        assertThat(last.text()).isEqualTo("[FAKE] Thank you, I have what I need to draft your mission.");
        assertThat(last.raw()).doesNotContain(MissionInterview.MARKER);
        var draft = last.named("draft").getFirst().data();
        assertThat(draft.get("why").asString()).contains("climb V3 with my friends"); // built from the learner's answers
        assertThat(draft.get("motif").asString()).isEqualTo("MOUNTAIN"); // the cover motif, picked with the mission
        // "Keep in mind" and "Saving for later" are filled in, never left empty (issue #89).
        assertThat(draft.get("constraints").size()).isPositive();
        assertThat(draft.get("outOfScope").size()).isPositive();
        assertThat(last.named("done").getFirst().data().get("interviewComplete").asBoolean()).isTrue();
        // Events arrive in order: text, then the card, then done.
        assertThat(last.events().getLast().name()).isEqualTo("done");

        Resp state = get(base, learner);
        ok(state);
        assertThat(state.body().get("answers").asInt()).isEqualTo(2);
        assertThat(state.body().get("messages").size()).isEqualTo(5);
        assertThat(state.body().get("messages").get(4).get("content").asString()).doesNotContain(MissionInterview.MARKER);
        assertThat(state.body().get("draft").get("headline").asString()).isNotBlank();

        // Once the card is up, edits happen on the card, not in the chat.
        assertThat(sse(base + "/messages", learner, Map.of("content", "one more thing")).status()).isEqualTo(409);

        // "Write my textbook" with the learner's edits. The app sends a different motif back; the cover keeps the
        // one the draft picked, which the server kept.
        Map<String, Object> editedWithOtherMotif = new java.util.HashMap<>(EDITED);
        editedWithOtherMotif.put("motif", "STARS");
        Resp confirmed = post(base + "/confirm", learner, Map.of("draft", editedWithOtherMotif));
        ok(confirmed);
        assertThat(confirmed.body().get("content").asString()).isEqualTo(EXPECTED_MISSION_MD);
        assertThat(confirmed.body().get("version").asInt()).isEqualTo(1);

        Resp file = get("/textbooks/" + id + "/files/MISSION.md", learner);
        ok(file);
        assertThat(file.body().get("content").asString()).isEqualTo(EXPECTED_MISSION_MD);
        Resp book = get("/textbooks/" + id, learner);
        assertThat(book.body().get("status").asString()).isEqualTo("ACTIVE");
        assertThat(book.body().get("missionHeadline").asString()).isEqualTo("Climb a V3 by spring");
        assertThat(book.body().get("coverMotif").asString()).isEqualTo("mountain");
        assertThat(jdbc.sql("SELECT cover_motif FROM textbooks WHERE id = :id::uuid").param("id", id).query(String.class).single())
                .isEqualTo("mountain");
        assertThat(jdbc.sql("SELECT count(*) FROM workspace_file_versions WHERE path = 'MISSION.md'")
                .query(Integer.class).single()).isEqualTo(1);

        assertThat(post(base + "/confirm", learner, Map.of("draft", EDITED)).status()).isEqualTo(409);
        assertThat(sse(base + "/messages", learner, Map.of("content", "hi")).status()).isEqualTo(409);

        // Three streamed turns and one structured draft, all metered against this textbook.
        var runs = jdbc.sql("SELECT status, textbook_id::text AS tb FROM model_runs WHERE task = 'MISSION_INTERVIEW'")
                .query().listOfRows();
        assertThat(runs).hasSize(4).allSatisfy(r -> assertThat(r).containsEntry("status", "OK").containsEntry("tb", id));
    }

    @Test
    void theAiMustFillKeepInMindAndSavingForLaterButTheLearnerMayClearThem() {
        String learner = login("keep@test.dev");
        String id = newTextbook(learner, "Houseplants");
        String base = "/textbooks/" + id + "/mission";
        fakes.setCannedText(Calls.INTERVIEW_TURN, "Thanks, that helps. " + MissionInterview.MARKER);
        Map<String, Object> empty = new java.util.HashMap<>(Map.of("headline", "Keep Monica healthy",
                "why", "You want Monica to stop drooping.", "successLooksLike", List.of("Check Monica once a week"),
                "constraints", List.of(), "outOfScope", List.of(), "motif", "LEAF"));
        fakes.setCanned(Calls.MISSION_DRAFT, JSON.writeValueAsString(empty));

        // A model that leaves both parts empty is told what's missing (the one corrective retry); still empty, the
        // draft isn't saved and the learner can try again. The answer itself is kept.
        ok(sse(base + "/messages", learner, null));
        SseResp answer = sse(base + "/messages", learner, Map.of("content", "My plant Monica keeps drooping."));
        assertThat(answer.named("draft")).isEmpty();
        assertThat(answer.named("draft_failed")).hasSize(1);
        String why = jdbc.sql("SELECT error_message FROM model_runs WHERE task = 'MISSION_INTERVIEW' AND status <> 'OK'")
                .query(String.class).single();
        assertThat(why).contains("after one retry").contains("keep in mind").contains("save for later");

        // Filled in, the draft comes through.
        Map<String, Object> filled = new java.util.HashMap<>(empty);
        filled.put("constraints", List.of("About 10 minutes a week", "No special tools"));
        filled.put("outOfScope", List.of("Pests and diseases"));
        fakes.setCanned(Calls.MISSION_DRAFT, JSON.writeValueAsString(filled));
        Resp redone = post(base + "/draft", learner, null);
        ok(redone);
        assertThat(redone.body().get("constraints").get(1).asString()).isEqualTo("No special tools");
        assertThat(redone.body().get("outOfScope").get(0).asString()).isEqualTo("Pests and diseases");

        // The learner may clear both before confirming: MISSION.md then says none were stated.
        Resp confirmed = post(base + "/confirm", learner, Map.of("draft", empty));
        ok(confirmed);
        assertThat(confirmed.body().get("content").asString())
                .contains("## Constraints\n- None stated yet").contains("## Out of scope\n- None stated yet");
    }

    @Test
    void theInterviewEndsAfterFiveAnswersEvenIfTheModelKeepsAsking() {
        String learner = login("cap@test.dev");
        String id = newTextbook(learner, "Sourdough");
        String base = "/textbooks/" + id + "/mission";
        fakes.setCannedText(Calls.INTERVIEW_TURN, "And what else would you like to know about it?");

        ok(sse(base + "/messages", learner, null));
        for (int answer = 1; answer <= 4; answer++) {
            SseResp turn = sse(base + "/messages", learner, Map.of("content", "Answer " + answer));
            assertThat(turn.named("draft")).as("answer %d", answer).isEmpty();
        }
        SseResp fifth = sse(base + "/messages", learner, Map.of("content", "Answer 5"));
        assertThat(fifth.named("draft")).hasSize(1);
        assertThat(fifth.named("done").getFirst().data().get("interviewComplete").asBoolean()).isTrue();
    }

    @Test
    void aMarkerBeforeTheFirstAnswerIsIgnored() {
        String learner = login("early@test.dev");
        String id = newTextbook(learner, "Chess");
        fakes.setCannedText(Calls.INTERVIEW_TURN, "Hi! Why chess? " + MissionInterview.MARKER);

        SseResp open = sse("/textbooks/" + id + "/mission/messages", learner, null);
        assertThat(open.text()).isEqualTo("Hi! Why chess?");
        assertThat(open.named("draft")).isEmpty();
        assertThat(open.named("done").getFirst().data().get("interviewComplete").asBoolean()).isFalse();
    }

    @Test
    void aFailedReplySavesNothingSoTheSameAnswerCanBeResent() {
        String learner = login("retry@test.dev");
        String id = newTextbook(learner, "Bouldering");
        String base = "/textbooks/" + id + "/mission";
        ok(sse(base + "/messages", learner, null));

        safetyCheckOnFakeB();
        fakes.set(Provider.FAKE, FailureMode.SERVER_ERROR);
        SseResp failed = sse(base + "/messages", learner, Map.of("content", "To climb with friends."));
        assertThat(failed.status()).isEqualTo(200);
        assertThat(failed.named("error").getFirst().data().get("message").asString()).contains("send it again");
        assertThat(failed.named("done")).isEmpty();
        assertThat(get(base, learner).body().get("messages").size()).isEqualTo(1);

        fakes.reset();
        SseResp again = sse(base + "/messages", learner, Map.of("content", "To climb with friends."));
        assertThat(again.named("done")).hasSize(1);
        assertThat(get(base, learner).body().get("messages").size()).isEqualTo(3);
    }

    @Test
    void aDraftThatFailsCanBeRetriedWithoutRedoingTheInterview() {
        String learner = login("draft-retry@test.dev");
        String id = newTextbook(learner, "Bouldering");
        String base = "/textbooks/" + id + "/mission";
        fakes.setCannedText(Calls.INTERVIEW_TURN, "Got it, thanks! " + MissionInterview.MARKER);
        ok(sse(base + "/messages", learner, null));

        safetyCheckOnFakeB();
        fakes.set(Provider.FAKE, FailureMode.INVALID_OUTPUT); // streams still work; structured output doesn't validate
        SseResp turn = sse(base + "/messages", learner, Map.of("content", "I want to climb a V3."));
        assertThat(turn.named("draft_failed")).hasSize(1);
        assertThat(turn.named("done").getFirst().data().get("interviewComplete").asBoolean()).isTrue();
        assertThat(get(base, learner).body().get("draft").isNull()).isTrue();

        fakes.set(Provider.FAKE, FailureMode.NONE);
        Resp draft = post(base + "/draft", learner, null);
        ok(draft);
        assertThat(draft.body().get("why").asString()).contains("climb a V3");
        assertThat(get(base, learner).body().get("draft").get("why").asString()).contains("climb a V3");
    }

    @Test
    void turnsAndConfirmationAreValidated() {
        String learner = login("checks@test.dev");
        String id = newTextbook(learner, "Bouldering");
        String base = "/textbooks/" + id + "/mission";

        assertThat(sse(base + "/messages", learner, Map.of("content", "too early")).status()).isEqualTo(400);
        assertThat(post(base + "/confirm", learner, Map.of("draft", EDITED)).status()).isEqualTo(409); // no draft yet
        assertThat(post(base + "/draft", learner, null).status()).isEqualTo(409);                       // no answers yet

        ok(sse(base + "/messages", learner, null));
        assertThat(sse(base + "/messages", learner, null).status()).isEqualTo(400);                     // answer required
        assertThat(sse(base + "/messages", learner, Map.of("content", "x".repeat(2001))).status()).isEqualTo(400);

        Map<String, Object> noWhy = new java.util.HashMap<>(EDITED);
        noWhy.put("why", " ");
        assertThat(post(base + "/confirm", learner, Map.of("draft", noWhy)).status()).isEqualTo(400);
        Map<String, Object> noSuccess = new java.util.HashMap<>(EDITED);
        noSuccess.put("successLooksLike", List.of());
        assertThat(post(base + "/confirm", learner, Map.of("draft", noSuccess)).status()).isEqualTo(400);
    }

    private String newTextbook(String token, String topic) {
        Resp r = post("/textbooks", token, Map.of("topic", topic));
        assertThat(r.status()).as(r.raw()).isEqualTo(201);
        return r.body().get("textbook").get("id").asString();
    }
}
