<div align="center">
  <img src="assets/plain-spend-app-icon.svg" alt="Plain Spend icon" height="64" />
  <h1>plain-spend</h1>
  <p>Offline-first Android app for expense tracking, savings buckets, and monthly breakdowns — the third app in the Plain Suite.</p>
  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-4A7C64?style=flat-square" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square" alt="Kotlin 2.0.21" />
    <img src="https://img.shields.io/badge/Offline-No%20Internet%20Permission-242725?style=flat-square" alt="Offline Only" />
    <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-84B59F?style=flat-square" alt="MIT License" /></a>
  </p>
</div>

Plain Spend records daily expenses, monthly spending limits, and goal-based savings buckets locally on the device. It declares no `INTERNET` permission, keeps all records in Room (SQLite) and Preferences DataStore, and exports or imports full backups via Android's Storage Access Framework.

## Quick Start

### Prerequisites
- JDK 17
- Android SDK (`compileSdk = 35`, `minSdk = 26`) with `ANDROID_HOME` or `local.properties` configured, or Android Studio
- An Android device (API 26+) or emulator for installation

### Build & Install
```bash
# 1. Clone the repository
git clone https://github.com/htetoowai219/plain-spend.git
cd plain-spend

# 2. Run JVM unit tests
./gradlew testDebugUnitTest

# 3. Build the debug APK (or signed release APK if keystore.properties is configured)
./gradlew assembleDebug
# ./gradlew assembleRelease

# 4. Install onto a connected Android device or emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

You can also install the signed release APK (`plain-spend-v0.1.0.apk`) directly from the [v0.1.0 release](https://github.com/htetoowai219/plain-spend/releases/tag/v0.1.0).

## Key Features
- **Spend Feed & Monthly Budget:** Displays total spent for the active calendar month against an optional spending limit on a `2dp` progress bar that switches from Matcha (`#84B59F` / `#4A7C64`) to warning Amber (`#E5A93C` / `#D97706`) at 85% or higher. Expenses group under `Today`, `Yesterday`, and formatted date headers with `1dp` hairlines, and tap or long-press opens editing or deletion.
- **Quick Add Monospace Keypad:** Tapping `+` opens a flat modal sheet over a 90% dimmed backdrop with live tabular number formatting, six category filter pills (`Food`, `Transport`, `Coffee`, `Bills`, `Groceries`, `Misc`), an optional single-line note input, and a custom 3x4 `JetBrains Mono` keypad.
- **Goal-Based Savings Buckets:** Tracks total saved across custom goal buckets with `2dp` Matcha progress bars and `-` / `+` keypad sheets for withdrawals and deposits. Completed buckets (`current >= target`) highlight with a `1dp` Matcha card border and Matcha ratio text.
- **Monthly Overview:** Steps backward or forward by month via a `< MMM yyyy >` pill switcher, comparing `Total Spent` against net `Added to Savings` for that month alongside a highest-to-lowest `Category Breakdown` with `4dp` horizontal Matcha bars.
- **Settings & Data Portability:** Switches immediately between Mineral Gray Dark (default) and Milk & Matcha Light themes, changes the currency unit across all screens (`MMK` default, common presets, or custom codes), edits the monthly limit, and exports or imports `.csv` and `.json` backups via Android's Storage Access Framework.

## How It Works

Plain Spend separates UI screens from persistence through a single `SpendRepository` and `PreferencesRepository`. Every deposit or withdrawal on a savings bucket runs inside a Room `withTransaction` block that updates the bucket balance and inserts a `SavingsTransactionEntity` row with its signed delta and timestamp. When `Overview` switches to any past or current month, Room sums `deltaAmount` within that calendar month's epoch range (`[monthStart, nextMonthStart)`) to compute `Added to Savings` accurately without storing redundant monthly snapshots.

```text
Compose UI (Spend / Quick Add / Savings / Overview / Settings)
   │
   ├──> SpendRepository ──> Room SQLite (plain_spend.db)
   │       │                  ├── expenses (amount, category, note, timestamp)
   │       │                  ├── savings_buckets (name, currentAmount, targetAmount)
   │       │                  └── savings_transactions (bucketId FK, deltaAmount, timestamp)
   │       │
   │       └──> RecordsSerializer (.csv / .json) <──> Android SAF Document Pickers
   │
   └──> PreferencesRepository ──> Jetpack DataStore (theme, currencyUnit, monthlyLimit)
```

### Engineering Trade-Offs
- **Ledger-Backed Savings Deltas:** Storing individual `SavingsTransactionEntity` rows alongside `currentAmount` makes `Added to Savings` deterministic for any historical month while keeping `Savings` tab reads to a single table scan.
- **Zero-Dependency CSV/JSON Portability:** `RecordsSerializer` uses `org.json` from the Android SDK and a pure-Kotlin RFC-4180 CSV parser/writer instead of adding reflection-heavy serialization libraries, keeping the R8-minified release APK at ~1.7 MB.
- **Custom Flat Modals Over M3 Shadows:** `PlainModalSheet` and `PlainFlatDialog` render inside full-bleed `Dialog` containers with a `90%` `background`-colored scrim instead of `ModalBottomSheet` elevation overlays so surfaces stay strictly flat with `1dp` hairline borders.

## Design System

Plain Spend implements the **Plain Suite — Matcha Design System** across two polarities:
- **Mineral Gray Dark Mode (Default):** `#1C1E1D` background, `#242725` surface, `#161817` navigation bar, `#323634` hairline border, `#84B59F` Matcha primary, `#E5A93C` warning.
- **Milk & Matcha Light Mode:** `#F6F4EF` background, `#FDFCFA` surface, `#EFECE4` navigation bar, `#E2DDD3` hairline border, `#4A7C64` Matcha primary, `#D97706` warning.

Typography pairs `Inter` (`400`, `500`) with `JetBrains Mono` (`300`, `400`) using `tnum` tabular numerals for aligned columns, `6dp` / `12dp` / `16dp` corner radii, and custom `1.5dp` stroke `ImageVector` icons.

<details>
<summary>Tech Stack & Project Structure</summary>

### Stack
- **UI:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.10.01`), Navigation Compose `2.8.4`, Android 12+ `core-splashscreen` `1.0.1`
- **Persistence:** Room `2.6.1` (KSP `2.0.21-1.0.28`), Preferences DataStore `1.1.1`, Kotlinx Coroutines `1.9.0`
- **Testing:** JUnit `4.13.2`

### Structure
```text
app/src/main/java/com/plainsuite/plainspend/
├── data/
│   ├── local/
│   │   ├── dao/           # ExpenseDao, SavingsBucketDao, SavingsTransactionDao
│   │   ├── entity/        # ExpenseEntity, SavingsBucketEntity, SavingsTransactionEntity
│   │   └── PlainSpendDatabase.kt
│   ├── model/             # ExpenseCategory
│   ├── portability/       # RecordsSerializer (.csv / .json) & ExportFormat
│   ├── preferences/       # PreferencesRepository (DataStore)
│   └── repository/        # SpendRepository
├── ui/
│   ├── components/        # PlainIcons (1.5dp vectors), PlainComponents, MonthlyLimitDialog
│   ├── navigation/        # PlainNavHost & 3-tab bottom bar
│   ├── overview/          # OverviewScreen & OverviewViewModel
│   ├── savings/           # SavingsScreen & SavingsViewModel
│   ├── settings/          # SettingsScreen & SettingsViewModel
│   ├── spend/             # SpendScreen, SpendViewModel & QuickAddExpenseSheet
│   └── theme/             # Color.kt, Type.kt, Theme.kt (Matcha tokens)
├── util/                  # AmountFormatter, DateTimeFormatters
├── MainActivity.kt        # SplashScreen API + BootSplash overlay
└── PlainSpendApplication.kt
```

</details>

## Development & Testing
```bash
./gradlew testDebugUnitTest   # Run JVM unit tests (AmountFormatter, DateTimeFormatters, CSV serializer)
./gradlew assembleDebug       # Build app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease     # Build R8-minified signed APK (requires keystore.properties)
```

## License
MIT. See [LICENSE](LICENSE) for details.
