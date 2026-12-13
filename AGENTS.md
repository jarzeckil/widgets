# Agent instructions

Widgets is a personal Android app that hosts home-screen widgets (Kotlin, Compose, Glance, Material You only, minSdk 31). The first widget launches the Claude app. Read docs/claude-widget.md for what the Claude widget does.

## Claude widget: how buttons open Claude

Each button follows a launch plan (`ClaudeLaunchPlan.plan`): an ordered list of targets ending with opening Claude; `ClaudeLaunchActivity` starts the first one Android can resolve. Offer a button only for a place another app can really open, checked on a phone: a button that silently opens a plain new chat is worse than no button. When you add or change one:
- record the link and how it was checked in docs/claude-widget.md ("How buttons open Claude");
- keep `LaunchTarget.OpenApp` last, so a Claude update degrades a button to "opens Claude" instead of breaking it;
- add the case to `ClaudeLaunchPlanTest`.

## Building and tests

- To check the widget's look, run the "Widget screenshots" workflow: it renders every layout on an emulator (dark and light) and attaches PNGs to the `screenshots` pre-release. Compare against Claude's own widget; the proportions in `ClaudeWidgetLayout` were measured from it.
- CI (`.github/workflows/ci.yml`) is the reference build: unit tests, lint, debug and release APKs, and instrumented tests plus a startup check on an emulator.

## Git workflow

Small logical commits, each building and passing tests, with messages that say what changed and why. Keep history intact: add new commits rather than rewriting pushed ones.
