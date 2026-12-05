package com.laa.llm;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.laa.llm.prompt.PromptLibrary;

class PromptLibraryTest {

    private final PromptLibrary prompts = new PromptLibrary();

    @Test
    void everyTaskShipsV1WithAllItsVariants() {
        for (Task task : Task.values()) {
            assertThat(prompts.exists(task, "v1")).as(task.name()).isTrue();
        }
        assertThat(prompts.exists(Task.MISSION_INTERVIEW, "v9")).isFalse();
    }

    @Test
    void aNewRouteStartsOnTheNewestCompleteVersion() {
        // Lesson writing has v2 (it can place diagrams), the preface v2 (its draft picks the cover motif) and diagrams
        // v2 (more hands-on); everything else is still on v1.
        assertThat(prompts.latest(Task.LESSON_WRITE)).isEqualTo("v3");
        assertThat(prompts.latest(Task.MISSION_INTERVIEW)).isEqualTo("v4");
        assertThat(prompts.latest(Task.LESSON_PLAN)).isEqualTo("v2");
        assertThat(prompts.latest(Task.DIAGRAM)).isEqualTo("v2");
        assertThat(prompts.latest(Task.SAFETY_CHECK)).isEqualTo("v1");
        assertThat(prompts.render(Calls.LESSON_WRITE, "v2", java.util.Map.of())).contains("DIAGRAM", "brief", "caption");
        assertThat(prompts.render(Calls.LESSON_WRITE, "v1", java.util.Map.of())).doesNotContain("DIAGRAM");
    }

    @Test
    void thePrefaceDraftV2AsksForAMotifFromEveryOneInTheSet() {
        String draft = prompts.render(Calls.MISSION_DRAFT, "v2", java.util.Map.of("title", "Bouldering"));
        for (com.laa.textbook.Motif m : com.laa.textbook.Motif.values()) assertThat(draft).contains(m.name());
        assertThat(prompts.render(Calls.MISSION_DRAFT, "v1", java.util.Map.of("title", "Bouldering"))).doesNotContain("motif");
        // The interview itself is unchanged: v2 only exists so the task's two prompts share a version.
        String v1 = prompts.render(Calls.INTERVIEW_TURN, "v1", java.util.Map.of("title", "Bouldering"));
        assertThat(prompts.render(Calls.INTERVIEW_TURN, "v2", java.util.Map.of("title", "Bouldering"))).isEqualTo(v1);
    }

    /** Issue #83: the preface, its draft, lesson planning and lesson writing are told where the learner is starting. */
    @Test
    void theNewestTeachingPromptsAreToldWhereTheLearnerIsStarting() {
        Map<String, String> vars = Map.of("title", "The Night Sky", "familiarity", "Very confident. They know it well.");
        for (var call : List.of(Calls.INTERVIEW_TURN, Calls.MISSION_DRAFT)) {
            for (String version : List.of("v3", "v4")) {
                assertThat(prompts.render(call, version, vars)).as(call.id() + " " + version).contains("Very confident. They know it well.");
            }
        }
        assertThat(prompts.render(Calls.LESSON_PLAN, "v2", vars)).contains("### Where they started\nVery confident. They know it well.",
                "Match their starting point");
        assertThat(prompts.render(Calls.LESSON_WRITE, "v3", vars)).contains("### Where they started\nVery confident. They know it well.",
                "Write at that level");
        assertThat(prompts.render(Calls.LESSON_WRITE, "v2", vars)).as("the previous version is unchanged").doesNotContain("Very confident");
    }

    /** Issue #89: the preface v4 finds out the learner's time and tools, and its draft always fills both parts. */
    @Test
    void thePrefaceV4AlwaysFillsKeepInMindAndSavingForLater() {
        Map<String, String> vars = Map.of("title", "Houseplants", "familiarity", "Brand new.");
        assertThat(prompts.render(Calls.INTERVIEW_TURN, "v4", vars)).contains("Keep in mind", "Saving for later",
                "How much time could you give this in a week").doesNotContain("none stated");
        assertThat(prompts.render(Calls.MISSION_DRAFT, "v4", vars)).contains("Keep in mind", "Saving for later",
                "Never leave it empty", "Houseplants would most likely drift into").doesNotContain("Leave the list empty");
        assertThat(prompts.render(Calls.MISSION_DRAFT, "v3", vars)).as("the previous version is unchanged").contains("Leave the list empty");
    }

    @Test
    void theDiagramPromptStatesTheFramesLimitsAndTheLook() {
        for (String version : List.of("v1", "v2")) {
            String prompt = prompts.render(Calls.DIAGRAM, version, java.util.Map.of("title", "Bouldering"));
            assertThat(prompt).as(version).contains("Bouldering", "No internet", "--accent", "laa-button", "44px", "textVersion", "whole")
                    .doesNotContain("<!--");
        }
    }

    /** v2 (issue #78) asks for the most hands-on diagram the idea allows, says how to drag on a phone, and keeps text
     * readable on any fill: the owner found a chosen button's text unreadable. */
    @Test
    void theDiagramPromptV2IsHandsOnAndKeepsTextReadable() {
        String v2 = prompts.render(Calls.DIAGRAM, "v2", java.util.Map.of("title", "Bouldering"));
        assertThat(v2).contains("Drag to explore", "Predict, then reveal", "Build it up", "Change a value", "Explore the parts",
                "Step through", "Compare", "touch-action: none", "setPointerCapture", "Dragging must never be the only way",
                "don't restyle `.laa-button`", "set its text colour in the same rule", "--forest", "--ochre", "--blue");
        assertThat(v2).doesNotContain("--slate", "--olive", "--navy");
    }

    @Test
    void variantsRenderTheirOwnFileWithVariablesAndWithoutAuthoringComments() {
        String draft = prompts.render(Calls.MISSION_DRAFT, "v1", Map.of("title", "Bouldering"));
        assertThat(draft).contains("**Bouldering**").contains("successLooksLike").doesNotContain("<!--");

        String main = prompts.render(Calls.INTERVIEW_TURN, "v1",
                Map.of("title", "Bouldering", "marker", "[[MISSION_READY]]", "max_answers", "5"));
        assertThat(main).contains("the marker [[MISSION_READY]] exactly as written").doesNotContain("{{");

        assertThat(prompts.render(Calls.TOPIC_GATE, "v1", Map.of())).contains("topic gate");
    }

    @Test
    void aCallWithNoPromptFileNamesTheMissingFile() {
        assertThatThrownBy(() -> prompts.render(new TextCall(Task.TUTOR, "draft", "Not registered"), "v1", Map.of()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("tutor.draft.v1.md");
    }
}
