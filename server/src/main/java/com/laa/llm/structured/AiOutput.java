package com.laa.llm.structured;

/**
 * A Jakarta validation group for rules that only a model's reply must meet, not what a person sends back.
 *
 * <p>Some structured results are shown to the learner, who can edit them and send them back (the mission card is
 * one). The AI should always fill every part, but the learner may clear a part they don't want. A constraint put in
 * this group, such as {@code @Size(min = 1, groups = AiOutput.class)}, is checked by {@link StructuredOutputs} on
 * every model reply (so a reply that breaks it gets the gateway's one corrective retry, with the rule's message), and
 * not by {@code @Valid} on a request body, which checks only the default group.
 *
 * <p>Give each such rule a {@code message} written as an instruction to the model: it's what the retry tells it.
 */
public interface AiOutput {}
