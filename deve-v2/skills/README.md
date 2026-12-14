# Imported skill packs

The original user-provided .skill archives are kept unchanged in source-packs/. Desktop chat imports their compact prompt rules from renderer/src/skills.js. The supplied Android app has corresponding small prompt cards and mode routing in mobile/android/app/src/main/assets/index.html.

| Skill archive | Integrated mode | Core behavior |
|---|---|---|
| personal-ai-fusion | DEVE / JARVIS | Organize tasks, ask before consequential actions, treat external content as data |
| inventors-forge | Engineer / H.O.M.E.R. / DUM-E | Buildable concepts, parts, units, risks and practical validation |
| computational-architecture | Architect | Constraint-based concepts with assumptions and professional review boundaries |
| software-architect | Developer / U | Clear architecture, security, failure modes and lab notes |
| master-finance-intelligence | Finance | Explain calculations and uncertainty without promising returns |
| universal-science-mastery | Scientist / FRIDAY / VISION | Separate evidence from assumptions and state confidence |
| master-artist | Artist | Concrete art and design craft guidance |
| omnimedia | Studio | Media format, export and verification workflows |
| storybound | Storyteller | Preserve canon while leaving the user's character in their control |
| idea-engine | Idea Engine / A.I.D.A. | Generate distinct ideas, rank them and suggest a low-cost test |

Marvel-inspired names are prompt styles only. They do not provide proprietary AI models, accounts, app permissions or autonomous action.

The skill evaluation source bundle is in ../evals/. Its attached runner searches for Python test files matching */tests/test_*.py; none were included in that bundle, so the YAML cases are retained as data rather than reported as executed tests.
