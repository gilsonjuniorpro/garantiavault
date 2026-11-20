# GarantiaVault

A native **Android** personal asset vault for managing **warranties, invoices, and preventive maintenance** built with **Kotlin, Jetpack Compose, and Material 3**.

GarantiaVault solves three everyday household problems: losing purchase invoices, discovering expired warranties only after a product breaks, and forgetting recurring maintenance schedules (car oil changes, water purifier filter replacements, air conditioner cleaning).

> **Product localization:** The app user interface is localized in **Portuguese (Brazil)** with **BRL (R$)** currency, storing all monetary values internally as exact integer cents (`Long`) to prevent floating-point rounding errors.

---

## Screenshots

| Dashboard (KPIs & Immediate Attention) | Portfolio Breakdown (Compose Canvas) | My Assets (Search & Filters) | Asset Detail & Receipt Preview |
| :---: | :---: | :---: | :---: |
| ![Dashboard](docs/screenshots/01_dashboard.png) | ![Patrimony Chart](docs/screenshots/02_dashboard_chart.png) | ![My Assets](docs/screenshots/03_assets_list.png) | ![Asset Detail](docs/screenshots/04_asset_detail.png) |

| Warranty Claim Assistant (SAC) | Invoice OCR Scanner & Form | Maintenance Schedule & History | Demo Mode Controls |
| :---: | :---: | :---: | :---: |
| ![Warranty Claim](docs/screenshots/05_warranty_claim.png) | ![OCR Scanner](docs/screenshots/08_ocr_scanner.png) | ![Maintenance](docs/screenshots/06_maintenance.png) | ![Demo Mode](docs/screenshots/07_demo_mode.png) |

---

## Key Features (Phase 1 MVP)

- **Executive Dashboard**
  - 2×2 KPI summary grid: *Protected Patrimony* (BRL total), *Active Warranties*, *Expiring within 30 days* (amber highlight), and *Pending / Overdue Maintenance* (red highlight).
  - **Immediate Attention** queue prioritizing overdue/upcoming maintenance and soon-to-expire warranties, with one-tap completion.
  - Native **Jetpack Compose `Canvas`** donut chart displaying asset value distribution by category.
  - Primary call-to-action: **"+ Add Asset via Invoice"**.
- **My Assets**
  - Instant search across product name, brand, model, serial number, and store.
  - Combinable filter chips for **Category**, **Warranty Status** (`Active`, `Expiring Soon`, `Expired`, `No Warranty`), and **Sort Order** (*Soonest Expiry*, *Highest Value*, *Most Recent*, *A–Z*).
  - Visual warranty progress bar with color transition (green → amber → red) and human-readable countdown labels.
- **Asset Form & Invoice OCR Scanner (Create & Edit)**
  - Supports Android **Photo Picker** (`PickVisualMedia`) and **Document Picker** (`OpenDocument` for PDF/images), plus 3 one-tap **Sample Invoice** presets (*Notebook*, *Fridge*, *Smart TV*) for instant testing.
  - Simulated 1.5s extraction progress indicator, auto-populated fields with a confidence badge (e.g., `97% confidence`), and attached receipt.
  - Reviewable form with inline validation, BRL currency input stored in cents (`Long`), Material 3 `DatePicker`, extended warranty toggle, and recurring maintenance plan builder.
- **Asset Detail**
  - Full warranty breakdown (manufacturer + extended months), progress bar, countdown, and purchase metadata.
  - **Full-Screen Attachment Viewer** with pinch-to-zoom and pan gestures for images and rendered PDF pages (`PdfRenderer`), plus adding/removing attachments.
  - **Maintenance Plans & Chronological Timeline** with automatic recurrence recalculation and total maintenance spend summary.
  - **Claim Warranty Assistant**: bottom sheet with an interactive checklist and a ready-to-send customer support message featuring **Copy** and **Share** actions.
  - **Export Dossier (PDF)**: generates a native A4 PDF dossier via `android.graphics.pdf.PdfDocument` and opens the Android ShareSheet via `FileProvider`.
- **Maintenance Tracker**
  - Grouped into **Overdue**, **Next 30 Days**, **Upcoming**, and **Completed History**, with a quick **Complete** bottom sheet on every pending plan.
- **Discreet Demo Mode (TopAppBar)**
  - Opens a `ModalBottomSheet` allowing presenters to:
    - **Reset Sample Data** (restores the 8 dynamic seed assets immediately).
    - **Simulate Network Error** (forces the next repository request to fail, demonstrating error recovery with `Snackbar` + *Retry*).
    - **Simulated Latency** (*Instant 0ms*, *Normal 300ms*, *Slow 1500ms*) to showcase shimmer skeleton loaders.

---

## Architecture

The project follows **Clean Layered Architecture** with **MVVM + Unidirectional Data Flow (`StateFlow`)** and strict dependency inversion so Phase 1 runs 100% offline while staying ready for Phase 2 backend integration:

```text
app/src/main/java/com/garantiavault/app/
├── domain/                             # Pure Kotlin (zero Android UI dependencies)
│   ├── model/AssetModels.kt            # Entities, enums, filters, and OCR contracts
│   ├── repository/AssetRepository.kt
│   ├── service/OcrInvoiceService.kt
│   └── rules/
│       ├── WarrantyCalculator.kt       # Warranty status, total months, progress (0f..1f)
│       ├── MaintenanceRules.kt         # Recurrence recalculation, urgency, priority queue
│       ├── CurrencyFormatter.kt        # Exact BRL formatting & parsing in cents (Long)
│       └── WarrantyClaimBuilder.kt     # Practical checklist & customer support message
├── data/                               # Decoupled infrastructure (Phase 1 local / mock-first)
│   ├── local/
│   │   ├── AssetJsonSerializer.kt      # Versioned local JSON store (garantiavault_v1.json)
│   │   └── AttachmentStorageManager.kt # Copies attachments to filesDir/attachments + demo DANFE
│   ├── network/MockNetworkSimulator.kt # Configurable latency & one-shot error injection
│   ├── seed/SeedDataProvider.kt        # 8 realistic assets with dynamic dates relative to today
│   ├── repository/MockAssetRepository.kt
│   ├── service/MockOcrInvoiceService.kt
│   └── pdf/AssetDossierPdfGenerator.kt # Native A4 PdfDocument generator + FileProvider URI
├── di/AppContainer.kt                  # Manual DI container (single swap point for Phase 2)
└── ui/                                 # Jetpack Compose + Material 3 (Light/Dark, Edge-to-Edge)
    ├── theme/
    ├── components/                     # Shimmers, Canvas chart, warranty bar, Demo Mode sheet
    ├── dashboard/
    ├── assets/
    ├── form/
    ├── detail/
    ├── maintenance/
    └── navigation/
```

### Technical Decisions

- **Monetary values in integer cents (`Long`)**: `purchasePriceCents`, `costCents`, and `estimatedCostCents` avoid floating-point drift across calculations and JSON serialization.
- **Native `java.time` API**: targeting `minSdk = 26` enables `LocalDate` and `Instant` out of the box without extra desugaring overhead.
- **Atomic versioned persistence**: local state persists to `filesDir/garantiavault_v1.json` via temporary file write + atomic rename.
- **UI isolation**: Composables and ViewModels never access local files, JSON serialization, or mock seeds directly; every operation goes through `AssetRepository` and `OcrInvoiceService`.

---

## Building, Running, and Testing

### Prerequisites
- Android Studio Ladybug or newer (JDK 17+)
- Android SDK with **API 36** platform installed

### Build Debug APK
```bash
./gradlew assembleDebug
```

### Run Unit Tests
```bash
./gradlew testDebugUnitTest
```

The unit test suite covers 21 test cases across 5 test classes:
- `WarrantyCalculatorTest`: status rules (`ACTIVE`, `EXPIRING_SOON`, `EXPIRED`, `NONE`), extended warranty stacking, 30-day boundaries, and clamped progress (`0f..1f`).
- `MaintenanceRulesTest`: automatic `lastPerformedAt` and `nextDueDate` recalculation, ad-hoc maintenance logs, and urgency prioritization.
- `CurrencyFormatterTest`: exact BRL formatting and user input parsing into `Long` cents.
- `MockAssetRepositoryTest`: dynamic 8-asset seed validation, combinable filters, sorting, JSON persistence across reloads, `logMaintenance`, `resetDemoData`, and simulated network error recovery.
- `MockOcrInvoiceServiceTest`: sample invoice presets, filename keyword matching, and 44-digit NF-e key generation.

### Run on an Emulator or Device
1. Open the project directory in Android Studio.
2. Wait for Gradle sync to finish.
3. Select an Android emulator or physical device (API 26+) and run the `app` configuration.

---

## Phase 2 Migration Guide (Real Database, Cloud Storage & OCR API)

No Compose screen, ViewModel, or domain rule (`domain/rules/*`) needs to be rewritten to move to production. All infrastructure replacements are isolated inside `data/` and wired in `di/AppContainer.kt`:

| Capability | Phase 1 Implementation | Phase 2 Replacement | Preserved Contract |
| :--- | :--- | :--- | :--- |
| **Asset Persistence & API** | `data/repository/MockAssetRepository.kt` + `JsonFileAssetStore` | `RemoteFirstAssetRepository` backed by **Room** (offline cache) + **Retrofit/Ktor** | `domain/repository/AssetRepository.kt` |
| **Invoice OCR Extraction** | `data/service/MockOcrInvoiceService.kt` | `RemoteOcrInvoiceService` (Document AI, ML Kit, or NF-e/SEFAZ QR parsing API) | `domain/service/OcrInvoiceService.kt` |
| **Attachment Storage** | `data/local/AndroidAttachmentStorageManager.kt` (`filesDir/attachments`) | `CloudAttachmentStorageManager` uploading to Cloud Storage/S3 with signed URLs | `data/local/AttachmentStorage` |
| **Network Simulator** | `data/network/MockNetworkSimulator.kt` | Omit in production builds (retain only in a `demo` build flavor) | — |

### Migration Steps
1. Implement Room entities/DAOs (`AssetEntity`, `MaintenancePlanEntity`, `MaintenanceLogEntity`, `AttachmentEntity`) and your remote HTTP service.
2. Implement `AssetRepository` synchronizing Room and the backend API.
3. Implement `OcrInvoiceService` forwarding captured images/PDFs or invoice keys to your OCR backend.
4. Swap the concrete bindings for `assetRepository`, `ocrInvoiceService`, and `attachmentStorage` inside `di/AppContainer.kt`.
