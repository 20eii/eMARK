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

## Autonomous task execution
- Treat concise requests such as "audit, fix, and build" as authorization to inspect the existing project, identify relevant build issues, make narrowly scoped fixes, and validate the result. Do not ask the owner to repeat routine steps already covered by the task.
- First inspect the current `rebuild` state, open pull requests, Gradle configuration, and the existing Android CI workflow. Preserve existing files and project structure; never recreate or replace the Android Gradle project.
- Make changes on a focused branch and open/update a pull request targeting `rebuild`. Do not merge before validation.
- Validate the pull-request head with the repository's Android CI checks. Fix ordinary, task-scoped failures on the same branch, then rerun the checks.
- After all required checks pass, rely on the repository's configured Auto-merge policy if enabled. Do not manually merge, bypass protections, approve checks on behalf of the owner, or change repository settings.
- After the validated change reaches `rebuild`, confirm that the push-triggered Android CI run on `rebuild` completes and that the debug APK is uploaded as the `eMARK-rebuild-debug-apk` artifact.
- If GitHub Actions reports `action_required`, `Approve and run`, missing permissions, or another owner-only gate, stop at that gate and tell the owner exactly what approval/action is needed. Do not claim the workflow ran.
- Report the PR URL, workflow run URL, branch and commit tested, lint/test/assembleDebug results, artifact availability, and any blocker. Never claim success without checking the actual run and artifact.

## Validation
Run the repository's existing Gradle checks from the project root:
1. `./gradlew --no-daemon :app:lintDebug`
2. `./gradlew --no-daemon :app:testDebugUnitTest`
3. `./gradlew --no-daemon :app:assembleDebug`

The GitHub Actions workflow `.github/workflows/android-build.yml` runs these checks and uploads the debug APK. Do not claim a check passed unless its result is available.

## Google Maven and dependency failures
- If dependency resolution fails for Google Maven, inspect the exact failing artifact, repository URL, HTTP status, and log before changing configuration.
- Retry transient network, rate-limit, or server errors using the existing Gradle/CI retry and dependency-cache mechanisms where available.
- Keep Google's official Maven repository configured for AndroidX/Google artifacts. Do not substitute an untrusted mirror, remove dependencies, pin unrelated versions, or change the Android Gradle/Gradle toolchain merely to hide a network failure.
- Make only the smallest compatible GitHub Actions or Gradle adjustment needed, explain why it is safe, and rerun the full validation sequence.
- If the failure is caused by credentials, organization policy, or an owner-controlled GitHub Actions approval, report the blocker instead of attempting to bypass it.

## Pull requests and safety
- Open a pull request to `rebuild` for every code or build-configuration change.
- Keep the PR description concise: goal, implementation summary, validation performed, and risks.
- Do not manually merge pull requests. Repository Auto-merge may merge only after required checks pass.
- If a check fails, diagnose and fix it on the same feature branch; never weaken the workflow or required checks to get a green result.
- Ask for human direction before destructive changes, dependency/framework migrations, permission/security changes, data deletion, or changes to repository governance.
- Do not claim the repository is fully autonomous: report blockers, missing credentials, unavailable tools, and decisions that require the owner.
