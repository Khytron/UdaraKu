# AI Usage Log — UdaraKu (WIA2007 Group Project)

Per the **WIA2007 Academic Integrity & AI Usage Policy (Level 2 — limited usage)**, this log transparently records how Generative AI tools were used during development. Every team member must log their prompts, what was generated, and how the output was reviewed, tested, and modified.

| Date | Team Member | AI Tool | Prompt / Query Summary | How Output Was Used, Tested & Modified |
| :--- | :--- | :--- | :--- | :--- |
| 2026-12-27 | Group Leader (Alerts) | Antigravity (Gemini) | "Create a clean project skeleton for UdaraKu with 6 isolated feature slices for WIA2007 without implementing any feature logic." | Generated the shared `core/` contracts/models, `ServiceLocator` stub provider, Material 3 navigation shell, 6 placeholder fragments/layouts, unit tests, and `README.md`. Verified via `./gradlew assembleDebug testDebugUnitTest`. Team will review and customize each slice independently on separate Git branches. |
| 2026-12-27 | Group Leader (Alerts) | Antigravity (Gemini) | "Implement the Air Quality Alerts feature slice (`feature/alerts`)." | Built `AlertThresholdEvaluator`, `SafeActivityPlannerEngine`, `ZoneTrendAggregator`, `AlertsPreferencesRepository`, `AqiNotificationHelper`, `AlertLogAdapter`, `ZoneTrendAdapter`, `AlertsFragment`, `ActivityPlannerTrendsFragment`, and 3 JUnit test suites on branch `feature/alerts` without touching shared `core/` or other slices. Verified with `./gradlew assembleDebug testDebugUnitTest --no-daemon`. |
2026-12-29 | Group Member (Feature) | Claude | "Help me improvise the submit and edit report feature in UdaraKu." | Added the generated code to `feature/report`, ran it on the emulator, checked that submitting and editing reports worked, then committed and pushed it through a pull request. |
| | | | | |
