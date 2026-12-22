# Essential Freedom / KeyPilot engineering rules

- Read the affected Kotlin files and current project state before changing code.
- Preserve existing key remapping, AccessibilityService, Shizuku, Zello PTT ACTION_UP, torch, global actions, profiles, macros, import/export and legacy settings.
- Do not replace working modules wholesale when a focused patch is possible.
- Prefer platform Android APIs and existing Compose/Canvas code. Add a dependency only when its size, license, minSdk, Kotlin and Compose compatibility are verified.
- Every adjustable numeric setting must support both a slider and direct keyboard entry, with identical bounds and synchronized state.
- Keep all HUD appearance controls on one vertically scrollable settings screen. Do not hide core controls behind Advanced Mode or nested settings screens.
- Keep the HUD compact, icon-first, adaptive across all visual elements, and support the dotted E / particle-tail identity.
- Keep animation and glow choices user-configurable; avoid expensive continuous work when the overlay is hidden.
- Before reporting success, run static regression checks and `bash build-termux.sh`. Never claim an APK exists unless the build produced it and the exact file was checked.
- Back up every modified source file before applying a patch. On an unexpected source shape, stop without overwriting it.
- Avoid redundant clarification questions. Inspect the repository and make a safe, reversible implementation when requirements are sufficiently clear; ask only about details that materially change behavior or safety.
