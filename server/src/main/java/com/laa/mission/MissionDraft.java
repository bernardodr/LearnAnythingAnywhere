package com.laa.mission;

import java.util.List;
import java.util.function.UnaryOperator;

import com.laa.llm.structured.AiOutput;
import com.laa.safety.ShownText;
import com.laa.textbook.Motif;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The mission the interview ends with (BRIEF section 6.2): the four sections of /teach's MISSION.md,
 * plus a one-line headline for the library, and the cover's subject motif. The learner can edit the text before
 * confirming; the motif rides along unchanged.
 *
 * <p>The same shape is the AI's draft ({@code Calls.MISSION_DRAFT}) and the learner's confirmed version (the
 * confirm request). The AI must fill every part (issue #89: the card never shows an empty "Keep in mind" or
 * "Saving for later"), so those two lists have a minimum in the {@link AiOutput} group, which only model replies
 * are checked against; the learner may still clear them.
 */
public record MissionDraft(
        /** One line for the library shelf, in the learner's terms, e.g. "Climb a V3 with my friends by spring". */
        @NotBlank @Size(max = 90) String headline,
        /** 1–3 sentences: the concrete real-world outcome they're chasing. */
        @NotBlank @Size(max = 600) String why,
        @NotNull @Size(min = 1, max = 6) List<@NotBlank @Size(max = 200) String> successLooksLike,
        /** "Keep in mind" on the card: the learner's time, budget, tools, commitments or how they like to learn. */
        @NotNull @Size(max = 6)
        @Size(min = 1, groups = AiOutput.class, message = "list at least one thing to keep in mind (their time, budget, tools or how they like to learn)")
        List<@NotBlank @Size(max = 200) String> constraints,
        /** "Saving for later" on the card: nearby topics this book leaves out for now. */
        @NotNull @Size(max = 6)
        @Size(min = 1, groups = AiOutput.class, message = "list at least one nearby topic to save for later")
        List<@NotBlank @Size(max = 200) String> outOfScope,
        /**
         * The cover's motif, the AI's pick from {@link Motif}'s fixed set. Not required: a draft from before motifs
         * existed has none, and confirming it then falls back to {@link Motif#guess}.
         */
        Motif motif) implements ShownText<MissionDraft> {

    /** All of the text is shown: on the mission card, and in MISSION.md. The motif isn't text, so it's kept as it is. */
    @Override
    public MissionDraft mapShown(UnaryOperator<String> f) {
        return new MissionDraft(f.apply(headline), f.apply(why), map(successLooksLike, f), map(constraints, f), map(outOfScope, f), motif);
    }

    private static List<String> map(List<String> items, UnaryOperator<String> f) {
        return items == null ? null : items.stream().map(f).toList();
    }
}
