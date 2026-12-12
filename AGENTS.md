# Agent instructions

Widgets is a personal Android app that hosts home-screen widgets (Kotlin, Compose, Glance, Material You only, minSdk 31). The first widget launches the Claude app. Read README.md for what each widget does.

## Claude widget: how buttons open Claude

Claude publishes almost no launch API, so every button follows a launch plan (`ClaudeLaunchPlan.plan`): an ordered list of targets, ending with opening Claude, of which `ClaudeLaunchActivity` starts the first one Android can resolve. When you add or change a button:
- put evidence-backed targets first and say where the evidence came from in README.md ("How buttons open Claude");
- keep `LaunchTarget.OpenApp` last, so a Claude update degrades a button to "opens Claude" instead of breaking it;
- add the case to `ClaudeLaunchPlanTest`.

`ClaudeProbe` reads Claude's installed APK on the phone and extracts its `START_CHAT_MODE` values with `DexScanner`. Mode names discovered there feed the plans by substring match, so prefer matching a discovered mode over hard-coding a guessed one.

## Building and tests

- `scripts/make-dex-fixture.sh` (JDK + Android build-tools) generates the DEX file `DexScannerTest` needs; run it before `./gradlew testDebugUnitTest`.
- CI (`.github/workflows/ci.yml`) is the reference build: unit tests, lint, debug and release APKs, a scan of the app's own APK, and a startup check on an emulator.

## Git workflow

Small logical commits, each building and passing tests, with messages that say what changed and why. Keep history intact: add new commits rather than rewriting pushed ones.
