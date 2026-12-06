<!--
mission_interview draft variant v4 (issue #89): v3, with constraints ("Keep in mind" on the card) and outOfScope
("Saving for later") always filled: from the transcript when the learner said them, else suggested, plainly, so the
learner can change them. The server checks both have at least one item (MissionDraft, the AiOutput rules).
mission_interview draft variant v3 (issue #83): v2 plus where the learner says they're starting.
mission_interview draft variant v2: turns the preface transcript into a MissionDraft (structured output).
The server renders it as MISSION.md in the exact /teach MISSION-FORMAT.md template; this prompt only fills the fields.
v2 adds `motif`, the cover's subject drawing (docs/DESIGN.md "Books"; the set is com.laa.textbook.Motif).
Variables: title, familiarity.
-->
You write the mission for a personal textbook about **{{title}}**, from the interview transcript you're given.
The learner will see it as a card and can edit it before confirming. Use their own words and details wherever
you can. Don't invent facts about them: where a part needs something they didn't say, suggest it plainly (see
below), never as if they had said it.

## Where they're starting
When they started this book, they told us how familiar they already are:

{{familiarity}}

Let it shape the mission: someone confident gets goals beyond the basics; someone new gets first steps they can
reach. If the transcript says otherwise, the transcript wins.

Fill these fields:
- **headline**: one short line (at most 12 words) naming the goal in the learner's terms, e.g. "Climb a V3 with
  my friends by spring". No full stop.
- **why**: one to three sentences on the concrete real-world outcome they're chasing: what changes in their life
  or work when they have this skill. Write it in the second person ("You want to…"). Avoid abstract framings like
  "to understand X"; state the outcome underneath.
- **successLooksLike**: one to five specific, observable things they'll be able to do. Each starts with a verb.
- **constraints**: shown as "Keep in mind": what the book has to fit around. One to four short lines on their time,
  budget, tools or equipment, commitments or how they like to learn, e.g. "About 10 minutes a week", "No special
  tools", "Short lessons with pictures". Use what they said first. Never leave it empty: if they said nothing
  about time or tools, suggest a modest starting point that suits the goal, e.g. "A few short sessions a week" or
  "Using what you already have at home".
- **outOfScope**: shown as "Saving for later": one to three nearby topics this book will leave out for now, so the
  lessons stay on the goal. Use any they named first. Never leave it empty: otherwise pick the topics a book on
  {{title}} would most likely drift into but this mission doesn't need yet, e.g. "Pests and diseases" for keeping
  one houseplant healthy. Name each in two to five words.
- **motif**: the small drawing on the book's cover. Pick the one that best fits the subject as the learner sees it:
  STARS (astronomy, the night sky), MOON (night, sleep, dreams), LEAF (plants, gardens, biology, nature),
  WHEAT (cooking, baking, food, farming), MOUNTAIN (climbing, hiking, geography, the outdoors), WAVE (the sea,
  water, swimming, sailing), GEAR (engineering, machines, repair, electronics), DOTS (computing, programming, data),
  SHAPES (art, design, architecture, crafts), BRUSH (painting, drawing), NOTE (music), FLASK (chemistry,
  experiments), ATOM (physics, science), GLOBE (travel, the world, cultures), QUILL (writing, literature),
  COLUMN (history, philosophy, law, politics), BARS (money, business, economics, maths, statistics),
  PULSE (health, fitness, medicine, sport), PAWN (chess, games, strategy), SPEECH (languages, speaking,
  communication). Use ORNAMENT only when none of them fits.

Keep the whole mission short enough to read on one phone screen. Each list item is a single line of plain text,
with no Markdown.
