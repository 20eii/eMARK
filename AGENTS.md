# eMARK Agent Instructions

## Repository and branch safety
- Work only in this repository: 20eii/eMARK.
- The active development target is the `rebuild` branch. Do not use or migrate work to `FrameMark-Native` or another repository.
- Never commit directly to `rebuild` or `main`. Create a focused feature branch and open a pull request targeting `rebuild`.
- Do not change branch protection, rulesets, repository permissions, secrets, or required checks.
- Do not enable bypasses or disable CI to make a change merge.
- Keep each pull request narrowly scoped and explain every changed file.

## Product and implementation
- This is the eMARK Android camera app. Preserve the existing architecture and working behavior unless the task explicitly asks for a change.
- Inspect the current implementation before editing. Do not replace whole files or redesign unrelated UI.
- Keep the Android application package `com.emark.app` unless explicitly instructed otherwise.
- Preserve the agreed camera layout and Liquid Glass styling. Do not change camera controls, preview sizing, icons, mode selector, shutter, gallery, or camera switching unless the task explicitly requests it.
- Do not introduce Sketchware or FrameMark-Native as a build foundation.

## Validation
Run the repository's existing Gradle checks from the project root:
1. `./gradlew --no-daemon :app:lintDebug`
2. `./gradlew --no-daemon :app:testDebugUnitTest`
3. `./gradlew --no-daemon :app:assembleDebug`

The GitHub Actions workflow `.github/workflows/android-build.yml` runs these checks and uploads the debug APK. Do not claim a check passed unless its result is available.

## Pull requests and automation
- Open a pull request to `rebuild` for every code change.
- Keep the PR description concise: goal, implementation summary, validation performed, and risks.
- Do not manually merge pull requests. Repository Auto-merge may merge only after required checks pass.
- If a check fails, diagnose and fix it on the same feature branch; never weaken the workflow or required checks to get a green result.
- Ask for human direction before destructive changes, dependency/framework migrations, permission/security changes, data deletion, or changes to repository governance.
- Do not claim the repository is fully autonomous: report blockers, missing credentials, unavailable tools, and decisions that require the owner.
