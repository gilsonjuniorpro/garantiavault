# GarantiaVault

A native **Android** personal asset vault for managing **warranties, invoices, insurance policies, preventive maintenance, and financial TCO analytics** built with **Kotlin, Jetpack Compose, and Material 3**.

GarantiaVault solves everyday household asset management problems: losing purchase invoices, discovering expired warranties or insurance policies too late, and forgetting recurring maintenance schedules (car oil changes, water purifier filter replacements, air conditioner cleaning).

> **Product localization:** The app user interface is localized in **Portuguese (Brazil)** with **BRL (R$)** currency, storing all monetary values internally as exact integer cents (`Long`) to prevent floating-point rounding errors.

---

## Screenshots

| Dashboard (Light) | Dashboard (Dark Theme) | Portfolio Breakdown (Canvas) | My Assets (Search & Filters) |
| :---: | :---: | :---: | :---: |
| ![Dashboard](docs/screenshots/01_dashboard.png) | ![Dark Mode](docs/screenshots/11_dark_mode.png) | ![Patrimony Chart](docs/screenshots/02_dashboard_chart.png) | ![My Assets](docs/screenshots/03_assets_list.png) |

| Asset Detail & Receipt Preview | Detail: Insurance, Tags & Resale | Warranty Claim Assistant | Invoice OCR Scanner & Form |
| :---: | :---: | :---: | :---: |
| ![Asset Detail](docs/screenshots/04_asset_detail.png) | ![Insurance & Tags](docs/screenshots/14_detail_insurance.png) | ![Warranty Claim](docs/screenshots/05_warranty_claim.png) | ![OCR Scanner](docs/screenshots/08_ocr_scanner.png) |

| Vault Health Score (Canvas) | Vault Calendar Agenda | Financial Insights & TCO | Maintenance Schedule & History |
| :---: | :---: | :---: | :---: |
| ![Vault Health](docs/screenshots/12_vault_health.png) | ![Calendar Agenda](docs/screenshots/13_calendar.png) | ![Insights & TCO](docs/screenshots/09_insights.png) | ![Maintenance](docs/screenshots/06_maintenance.png) |

| Settings, Backup & Simulator | Demo Mode Controls |
| :---: | :---: |
| ![Settings](docs/screenshots/10_settings.png) | ![Demo Mode](docs/screenshots/07_demo_mode.png) |

---

## Key Features

- **Executive Dashboard**
  - 2×2 KPI summary grid: *Protected Patrimony* (BRL total), *Active Warranties*, *Expiring within 30 days* (amber highlight), and *Pending / Overdue Maintenance* (red highlight).
  - **Immediate Attention** queue prioritizing overdue/upcoming maintenance and soon-to-expire warranties, with one-tap completion.
  - Native **Jetpack Compose `Canvas`** donut chart displaying asset value distribution by category.
  - Interactive **Financial Insights & TCO** and **Vault Health Score** cards, pull-to-refresh support, and primary **"+ Add Asset via Invoice"** CTA.
- **My Assets**
  - Instant search across product name, brand, model, serial number, store, room location, custom tags, and insurance carrier.
  - Combinable filter chips for **Category**, **Warranty Status** (`Active`, `Expiring Soon`, `Expired`, `No Warranty`), and **Sort Order** (*Soonest Expiry*, *Highest Value*, *Most Recent*, *A–Z*), with **Pinned Assets** anchored at the top.
  - Supports **Compact Card Density**, pull-to-refresh, and color-graded warranty progress bars (green → amber → red).
- **Asset Form & Invoice OCR Scanner (Create & Edit)**
  - Supports Android **Photo Picker** (`PickVisualMedia`) and **Document Picker** (`OpenDocument` for PDF/images), plus 3 one-tap **Sample Invoice** presets (*Notebook*, *Fridge*, *Smart TV*).
  - Simulated 1.5s extraction progress indicator, auto-populated fields with a confidence badge (`97% confidence`), live **44-digit Brazilian NF-e access key validation** (state UF, emission month/year, formatted CNPJ), room location chips, custom tags, optional **Insurance Policy** fields, Material 3 `DatePicker`, extended warranty toggle, and recurring maintenance plan builder.
- **Asset Detail**
  - Full warranty breakdown, progress bar, countdown, room location badge, custom tag pills, **Insurance Policy** renewal card, **Estimated Current Value (Depreciation)** card, **one-tap copy** for serial number and NF-e key, **Pin/Unpin**, **Duplicate Asset**, and **Quick Plain-Text Share**.
  - **Full-Screen Attachment Viewer** with pinch-to-zoom and pan gestures for images and rendered PDF pages (`PdfRenderer`).
  - **Maintenance Plans & Chronological Timeline** with automatic recurrence recalculation, ability to remove plans or logs, and total spend badge.
  - **Claim Warranty Assistant**: bottom sheet with an interactive checklist and a ready-to-send customer support message featuring **Copy** and **Share** actions.
  - **Multi-Page PDF Dossier Export**: generates a native A4 PDF via `android.graphics.pdf.PdfDocument` including TCO, estimated value, formatted NF-e key, and automatic Page 2 continuation for long histories, shared via `FileProvider`.
- **Vault Health Score & Readiness**
  - Native Compose `Canvas` radial score gauge (0–100) evaluating attached receipts, maintenance compliance, invoice keys, and serial number coverage, with one-tap navigation to assets needing attention.
- **Vault Calendar Agenda**
  - Unified chronological monthly timeline merging warranty expirations, insurance policy renewals, and recurring maintenance due dates with event-type filter chips.
- **Financial Insights & TCO**
  - Total Cost of Ownership (acquisition + maintenance), warranty coverage gauge, native Compose `Canvas` **12-Month Maintenance Cost Forecast** bar chart, expiration horizons (30d / 90d / 6m / 6m+), top maintenance spend ranking, and **Top Retailers** spending breakdown.
- **Maintenance Tracker**
  - Estimated 30-day vs. historical maintenance cost summary header, instant search, urgency filter chips (`All`, `Overdue`, `30 days`, `Upcoming`, `History`), pull-to-refresh, and one-tap **Complete** sheet.
- **Settings, Backup, Portability & CDC Simulator**
  - Live **Theme Mode** switcher (*System*, *Light*, *Dark*), compact card toggle, configurable warranty alert lead window (15/30/60 days), **JSON Backup & Restore**, **UTF-8 CSV Spreadsheet Export**, and interactive **Warranty Simulator (CDC 90-day legal baseline)**.
- **Discreet Demo Mode (TopAppBar)**
  - `ModalBottomSheet` to **Reset Sample Data**, toggle **Simulate Network Error** (one-shot failure with `Snackbar` + *Retry*), and switch **Simulated Latency** (`0ms`, `300ms`, `1500ms`).

---

## Architecture

The project follows **Clean Layered Architecture** with **MVVM + Unidirectional Data Flow (`StateFlow`)**, accessibility semantics (`heading()` and merged TalkBack cards), and strict dependency inversion ready for Phase 2 backend integration:

```text
app/src/main/java/com/garantiavault/app/
├── domain/                             # Pure Kotlin (zero Android UI dependencies)
│   ├── model/
│   │   ├── AssetModels.kt              # Entities, InsurancePolicy, filters, OCR contracts
│   │   └── UserPreferences.kt          # ThemeMode and user alert/density preferences
│   ├── repository/
│   │   ├── AssetRepository.kt
│   │   └── PreferencesRepository.kt
│   ├── service/OcrInvoiceService.kt
│   └── rules/
│       ├── WarrantyCalculator.kt       # Warranty status, total months, progress (0f..1f)
│       ├── MaintenanceRules.kt         # Recurrence recalculation, urgency, priority queue
│       ├── CurrencyFormatter.kt        # Exact BRL formatting & parsing in cents (Long)
│       ├── WarrantyClaimBuilder.kt     # Practical checklist & customer support message
│       ├── AssetCsvExporter.kt         # RFC 4180 UTF-8 BOM CSV spreadsheet exporter
│       ├── PatrimonyAnalytics.kt       # TCO, coverage ratio, average ticket, top spend
│       ├── MaintenanceForecast.kt      # 12-month projected recurring maintenance costs
│       ├── WarrantyTimelineBuilder.kt  # Warranty expiration horizons (30d/90d/6m/6m+)
│       ├── DepreciationEstimator.kt    # Category declining-balance resale estimator
│       ├── NfeKeyValidator.kt          # 44-digit NF-e parser, UF/CNPJ & mod-11 helper
│       ├── WarrantyReminderEvaluator.kt# Configurable lead-time alert evaluator
│       ├── InsuranceCoverageEvaluator.kt# Insurance policy renewal status & insured total
│       ├── VaultHealthScorer.kt        # 0–100 documentation & maintenance readiness score
│       ├── VaultCalendarBuilder.kt     # Monthly chronological warranty/insurance/maintenance agenda
│       └── StoreSpendAnalytics.kt      # Retailer spend and average warranty ranking
├── data/                               # Decoupled infrastructure (local / mock-first)
│   ├── local/
│   │   ├── AssetJsonSerializer.kt      # Versioned JSON codec + atomic file store
│   │   ├── VaultBackupService.kt       # Full vault JSON backup export/import
│   │   ├── SharedPreferencesRepository.kt
│   │   └── AttachmentStorageManager.kt # Copies attachments to filesDir/attachments + DANFE
│   ├── notification/ReminderChannelManager.kt
│   ├── network/MockNetworkSimulator.kt # Configurable latency & one-shot error injection
│   ├── seed/SeedDataProvider.kt        # 8 realistic assets with dynamic dates
│   ├── repository/MockAssetRepository.kt
│   ├── service/MockOcrInvoiceService.kt
│   └── pdf/AssetDossierPdfGenerator.kt # Native multi-page A4 PdfDocument + FileProvider
├── di/AppContainer.kt                  # Manual DI container (single swap point for Phase 2)
└── ui/                                 # Jetpack Compose + Material 3 (Light/Dark, Edge-to-Edge)
    ├── theme/
    ├── components/                     # Shimmers, Canvas charts/gauges, Simulator, Demo Mode
    ├── dashboard/
    ├── assets/
    ├── form/
    ├── detail/
    ├── maintenance/
    ├── insights/
    ├── health/
    ├── calendar/
    ├── settings/
    └── navigation/
```

---

## Building, Running, and Testing

### Prerequisites
- Android Studio Ladybug or newer (JDK 17+)
- Android SDK with **API 36** platform installed

### Build Debug & Test APKs
```bash
./gradlew assembleDebug assembleDebugAndroidTest
```

### Run Unit Tests (JVM)
```bash
./gradlew testDebugUnitTest
```

The JVM unit test suite covers **53 automated test cases** across 22 test classes:
- **Domain rules**: `WarrantyCalculatorTest`, `MaintenanceRulesTest`, `CurrencyFormatterTest`, `WarrantyClaimBuilderTest`, `AssetCsvExporterTest`, `PatrimonyAnalyticsTest`, `MaintenanceForecastTest`, `WarrantyTimelineBuilderTest`, `DepreciationEstimatorTest`, `NfeKeyValidatorTest`, `WarrantyReminderEvaluatorTest`, `InsuranceCoverageEvaluatorTest`, `VaultHealthScorerTest`, `VaultCalendarBuilderTest`, `StoreSpendAnalyticsTest`, `AssetModelsEdgeCasesTest`.
- **Data layer**: `MockAssetRepositoryTest`, `MockOcrInvoiceServiceTest`, `VaultBackupServiceTest`.
- **ViewModel UDF state**: `DashboardViewModelTest`, `AssetsListViewModelTest`, `MaintenanceViewModelTest`.

### Run Instrumented Tests (Android Emulator / Device)
```bash
./gradlew connectedDebugAndroidTest
```

The Android instrumented test suite covers **14 end-to-end tests** across 11 test classes:
- **Android framework tests**:
  - `SharedPreferencesRepositoryInstrumentedTest`: real `SharedPreferences` persistence and lead-window clamping.
  - `AndroidAttachmentStorageInstrumentedTest`: `BitmapFactory` verification of generated DANFE PNGs (`900x1280`) and internal attachment imports.
  - `AssetDossierPdfGeneratorInstrumentedTest`: native `PdfDocument` + `FileProvider` + `PdfRenderer` 1-page and 2-page overflow verification.
- **Jetpack Compose UI tests**:
  - `DashboardAndNavigationUiTest`: Dashboard KPIs and navigation across all top-level and secondary screens.
  - `AssetsSearchAndFilterUiTest`: warranty status filtering, clear-filters flow, and room-location search.
  - `OcrAssetFormUiTest`: 1-tap OCR preset extraction, `97% confiança` badge assertion, and end-to-end asset creation.
  - `AssetDetailActionsUiTest`: pin toggle and interactive Warranty Claim bottom sheet.
  - `MaintenanceScreenUiTest`: urgency chip filtering and Quick Complete sheet.
  - `DemoModeUiTest`: simulated latency switching and sample data reset.
  - `SettingsAndThemeUiTest`: live Light/Dark theme switching, 60-day alert window, and CDC Warranty Simulator sheet.
  - `InsightsHealthCalendarUiTest`: Calendar Agenda insurance filtering and Insights screen verification.

---

## Phase 2 Migration Guide (Real Database, Cloud Storage & OCR API)

No Compose screen, ViewModel, or domain rule (`domain/rules/*`) needs to be rewritten to connect to production infrastructure. All replacements are isolated inside `data/` and wired in `di/AppContainer.kt`:

| Capability | Phase 1 Implementation | Phase 2 Replacement | Preserved Contract |
| :--- | :--- | :--- | :--- |
| **Asset Persistence & API** | `MockAssetRepository` + `JsonFileAssetStore` | `RemoteFirstAssetRepository` backed by **Room** + **Retrofit/Ktor** | `domain/repository/AssetRepository.kt` |
| **Invoice OCR Extraction** | `MockOcrInvoiceService` | `RemoteOcrInvoiceService` (Document AI, ML Kit, or SEFAZ NF-e API) | `domain/service/OcrInvoiceService.kt` |
| **Attachment Storage** | `AndroidAttachmentStorageManager` | `CloudAttachmentStorageManager` (Cloud Storage/S3 signed URLs) | `data/local/AttachmentStorage` |
| **Background Reminders** | `ReminderChannelManager` + `WarrantyReminderEvaluator` | Periodic `WorkManager` worker posting local notifications | `domain/rules/WarrantyReminderEvaluator.kt` |
| **Network Simulator** | `MockNetworkSimulator` | Omit in production builds (retain only in `demo` build flavor) | — |
