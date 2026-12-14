# Skill evaluation bundle

The portable skill-evaluation-cases.zip includes the YAML cases, prompts, grader rubrics and small fixtures for the supplied skill evaluations. It includes 56 cases. The large voice.wav and clip.mp4 fixtures are omitted from the GitHub bundle to keep it compact; they remain in the full attached archive kept in the local workspace.

The supplied run_all_tests.py only discovers files matching */tests/test_*.py. The archive has no files matching that pattern, so it runs no tests and does not evaluate the YAML cases. No model-backed evaluations were run. Use these cases with a compatible evaluation harness and configured local or hosted model; provider calls may incur costs.
