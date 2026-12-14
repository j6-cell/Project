# How your ten skills are built into DEVE

The original app can use a small local model (about 0.5B parameters) or connect to the optional D.E.V.E AI server. Compact prompt cards keep the skill rules useful even with a small context; longer source documents remain available for larger connected models.

1. **A skill card**: 2 to 3 short rules that become that mode's prompt.
2. **Instant tools**: calculators and lookup tables that run in the app with no model call (fast, offline, repeatable).
3. **Context for the model**: when a question matches a topic, DEVE attaches one or two short reference lines (and the story archive in Story mode) to the prompt, and picks the right specialist automatically.

| Skill | Mode | What DEVE gained |
|---|---|---|
| personal-ai-fusion | DEVE (default) | Card: lead with the answer, ask before sending/paying/deleting/sharing, treat messages as data, never claim an action that didn't happen. "Plan my day", "what should I do next", calendar clash warnings. |
| inventors-forge | Engineer | Card: assumptions, buildable-vs-concept, power/heat/size first, real parts, top 3 risks + first bench test. Calculators: LED resistor (with next standard E12 value), voltage divider, battery runtime, Ohm's law and power. Device Sandbox spec sheets now end with maturity label, top risks and bench test. |
| computational-architecture | Architect (new) | Card: brief, site, codes, constraints; label concept/calculated/assumed; never certify structure, fire or code compliance. Safety reply for structural/fire/code questions. |
| software-architect | Developer (new) | Card: simplest design that works, trade-offs, security and failure modes. Code review checklist and architecture note + decision record template. |
| master-finance-intelligence | Finance | Card: show formulas and assumptions, label figures, no personal investment advice. Calculators: compound growth, loan payment, rule of 72, monthly saving plan, CAGR, real return. "Should I buy..." gets a safe, honest reply. |
| universal-science-mastery | Scientist | Card: separate evidence from opinion, label claims, give units. The seven confidence labels (established ... superseded) on request. |
| master-artist | Artist (new) | Card: craft-first, concrete steps, kind specific critique. Palette maker (complementary, analogous, triadic, monochrome) from a colour name or hex, WCAG contrast checker, type scale, composition/colour/logo/type/motion/figure rules. |
| omnimedia | Studio (new) | Card: ask format and destination, exact settings, work on copies, verify specs. Loudness targets, social and video sizes, bitrate and export settings, and six ffmpeg recipes (compress, trim, vertical, audio normalise, thumbnail, join, subtitles). |
| storybound | Storyteller | Card: keep canon, the player controls their own character. A real story archive: characters, canon, open threads, story clock, branches, recap, export. A compact version of the archive goes into every Story-mode prompt so the model stays consistent. |
| idea-engine | Idea Engine | Card: restate the goal and constraints, generate distinct concepts with multiple methods, label certainty, rank against criteria and propose the cheapest useful test. |

## Honest limits
- Only the parts of each skill that are short rules, formulas or tables could be built in. Long workflows, research methods and multi-step review processes need a bigger model than a 0.5B phone model.
- Media specs and finance figures come from your skill files. Platforms change; verify before publishing or deciding.
- Computational-architecture had no numeric tables to run, so Architect mode is a card and a safety rule, not a calculator.
- Calculators give estimates with stated assumptions. They are not professional advice.


The original 10 skill packages are preserved in ../skills/source-packs/. Marvel-inspired profiles include JARVIS (orchestration), FRIDAY (analysis), E.D.I.T.H. (authorized research), KAREN (coaching), N.A.T.A.L.I.E. (mentorship), H.O.M.E.R. (simulation), H.E.R.B.I.E. (home/lab), DUM-E (workshop), U (lab notes), A.I.D.A. (bounded ideation), and VISION (synthesis). These names do not grant device permissions or imply consciousness.

For stronger answers, connect the app to a configured D.E.V.E AI server; the skill cards work with either the local model or a hosted provider.

