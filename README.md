# UdaraKu — Universiti Malaya Air Quality & Hazard Companion

**WIA2007 Mobile Application Development (Sem. 1, 2026/2027)**  
**SDG Alignment:** **SDG 13 — Climate Action** (Targets **13.1**: strengthen resilience to climate-related hazards, **13.3**: improve education, awareness, and early warning).

UdaraKu helps Universiti Malaya (UM) students and staff monitor live air quality around campus, report localized haze/smoke/dust/exhaust hazards, verify community reports, receive threshold-based AQI alerts tailored to respiratory sensitivity, and ask an English/Bahasa Melayu AI Air-Health Assistant for practical guidance.

> **Current Status:** Project **skeleton only**. No feature logic has been implemented yet. Each team member builds inside their own isolated package, layout prefix, and string resource file using the shared contracts in `core/`.

---

## Project Architecture

```text
app/src/main/
├── java/com/example/udaraku/
│   ├── UdaraKuApplication.java          # Initializes ServiceLocator defaults
│   ├── MainActivity.java                # Shared BottomNavigationView + Toolbar shell
│   ├── core/
│   │   ├── constants/AppConstants.java  # UM coordinates, API URLs, Firestore/Prefs keys
│   │   ├── model/                       # Shared enums & Firestore POJOs
│   │   │   ├── AirQualityReading.java
│   │   │   ├── AlertLogItem.java
│   │   │   ├── AqiCategory.java
│   │   │   ├── HazardCategory.java
│   │   │   ├── HazardReport.java
│   │   │   ├── HazardSeverity.java
│   │   │   ├── HourlyForecastPoint.java
│   │   │   ├── SensitivityLevel.java
│   │   │   ├── UmZone.java
│   │   │   └── UserProfile.java
│   │   ├── data/
│   │   │   ├── DataCallback.java        # Async callback interface
│   │   │   ├── AuthProfileProvider.java # Contract owned by feature/auth
│   │   │   ├── AirQualityProvider.java  # Contract owned by feature/dashboard
│   │   │   ├── HazardReportProvider.java# Contract owned by feature/feed
│   │   │   ├── ServiceLocator.java      # Dependency registry (stubs by default)
│   │   │   └── stub/StubCoreDataProvider.java
│   │   └── ui/FeatureNavigator.java     # Cross-slice navigation helper
│   └── feature/
│       ├── auth/AuthProfileFragment.java
│       ├── dashboard/DashboardFragment.java
│       ├── report/ReportHazardFragment.java
│       ├── feed/HazardFeedFragment.java
│       ├── alerts/AlertsFragment.java
│       └── ai/AiChatFragment.java
└── res/
    ├── layout/                          # activity_main.xml + fragment_*.xml
    ├── menu/                            # bottom_nav_menu.xml, top_app_bar_menu.xml
    ├── drawable/                        # ic_nav_*.xml, ic_arrow_back.xml
    └── values/                          # colors.xml, themes.xml, strings.xml, strings_*.xml
```

---

## The 6 Feature Slices

| Feature Slice | Git Branch | Java Package | Layout Prefix | Strings File | Primary Data Source | `ServiceLocator` Contract |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| Auth, Health Profile & Saved Zones | `feature/auth` | `feature.auth` | `fragment_auth_*` | `strings_auth.xml` | Firebase Auth + Firestore (`users`) | **Provides** `AuthProfileProvider` |
| Live Air Quality Dashboard & Forecast | `feature/dashboard` | `feature.dashboard` | `fragment_dashboard*` | `strings_dashboard.xml` | Open-Meteo REST API + SharedPreferences | **Provides** `AirQualityProvider` |
| Hazard Reporting & My Reports | `feature/report` | `feature.report` | `fragment_report_*` | `strings_report.xml` | Firestore (`hazard_reports`, Base64 thumbnail) | Consumes `AuthProfileProvider` |
| Live Hazard Feed & Verification | `feature/feed` | `feature.feed` | `fragment_hazard_*` | `strings_feed.xml` | Firestore (`hazard_reports` listener) | **Provides** `HazardReportProvider` |
| Smart Alerts, Activity Planner & Trends | `feature/alerts` | `feature.alerts` | `fragment_alerts*` | `strings_alerts.xml` | NotificationManager + SharedPreferences + Firestore | Consumes all 3 providers |
| AI Air-Health Chat & Summarizer | `feature/ai-chat` | `feature.ai` | `fragment_ai_*` | `strings_ai.xml` | Gemini REST API | Consumes all 3 providers |

---

## Merge-Conflict Prevention Rules

1. **Stay in your slice.** Only edit files inside your own `feature/<slice>/` package, your own `layout/fragment_<slice>*.xml`, and your own `values/strings_<slice>.xml`.
2. **Do not edit another member's package or `strings_*.xml`.**
3. **Coordinate shared edits** to `app/build.gradle.kts`, `gradle/libs.versions.toml`, `AndroidManifest.xml`, `MainActivity.java`, `colors.xml`, `themes.xml`, and `core/` with the group leader via Pull Request.
4. **Use `ServiceLocator` contracts** so every slice compiles and runs against `StubCoreDataProvider` even before other slices finish.
5. **Prefix new resource IDs/names** with your slice name (e.g., `alerts_btn_save`, `ic_alerts_bell`) to avoid resource collisions.

---

## Environment Setup

### 1. Build & Test
```bash
./gradlew assembleDebug testDebugUnitTest
```

### 2. Firebase Setup (when ready to wire Auth & Firestore)
1. Create a Firebase project and register Android package `com.example.udaraku`.
2. Download `google-services.json` and place it in `app/google-services.json` (do **not** commit credentials if the repo is public).
3. Uncomment `// id("com.google.gms.google-services")` in `app/build.gradle.kts` and add the Firebase BoM / Auth / Firestore dependencies to `gradle/libs.versions.toml`.

### 3. Gemini API Key (for `feature/ai-chat`)
1. Add your key to the root `local.properties` (already gitignored):
   ```properties
   GEMINI_API_KEY=your_api_key_here
   ```
2. Access it in Java via `BuildConfig.GEMINI_API_KEY`. Never hardcode API keys in source files.

---

## Tech Stack
- **Language:** Java 11
- **UI:** XML + ViewBinding + Material 3 (`Theme.Material3.DayNight.NoActionBar`)
- **Min / Target SDK:** `minSdk = 24`, `targetSdk = 37`
- **Build System:** Gradle 9.6.0 / AGP 9.4.0

---

## Academic Integrity
See [`AI_USAGE_LOG.md`](AI_USAGE_LOG.md) to record all Generative AI usage as required under WIA2007 Level 2 AI Usage Policy.
