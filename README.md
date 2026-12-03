# Fillo

**Set it. Spend it. Watch it fill.**

<img src="app/Fillo%20logo@1x.png" alt="Fillo logo" width="200">

Fillo is a simple Android app for tracking a monthly budget. Set how much you can spend each month, log every purchase, and watch your budget fill up like a glass of water.

## Features

- **Monthly budget:** set a spending limit and see how much is left, or how far over you are.
- **Animated fill gauge:** a wave rises as you spend and changes color when you get close to the limit.
- **Daily allowance:** see how much you can spend per day for the rest of the month.
- **Quick logging:** add an amount, category, date and optional note, with a live preview of your remaining balance.
- **Categories:** Food, Transport, Fun, Shopping, Bills, Health and Other, with a breakdown of where your money goes.
- **Easy editing:** tap an expense to edit it, or swipe to delete it (with undo).
- **Month history:** browse previous months.
- **Budget alerts:** get a warning when you are close to your limit, reach it, or exceed it. The default warning point is ₪20 remaining, and you can change it.
- **Local storage:** no account is needed and the app does not request internet access. Data is stored on the device and may be included in Android's system backup.

Amounts are shown in Israeli shekels (₪).

## Tech Stack

- Java
- Android Views with XML layouts
- Material Components
- SharedPreferences with JSON for storage
- Gradle (Kotlin DSL) with a version catalog
- JUnit for unit tests

| Setting | Value |
|---|---|
| Minimum SDK | 24 (Android 7.0) |
| Target / Compile SDK | 37 |
| Android Gradle Plugin | 9.4.1 |
| Gradle | 9.6.0 |
| Gradle daemon JVM | 25 |

## Getting Started

### Prerequisites

- Android SDK (API 37)
- A JDK to run Gradle (the project's daemon toolchain is Java 25)
- An Android device or emulator running Android 7.0 or later

### Build

Clone the repository:

```bash
git clone https://github.com/USERNAME/Fillo.git
cd Fillo
```

Set the `ANDROID_HOME` environment variable, or create a `local.properties` file with the path to your SDK:

```properties
sdk.dir=C\:\\Users\\YOUR_NAME\\AppData\\Local\\Android\\Sdk
```

Build a debug APK:

```bash
# Windows
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

To install it on a connected device:

```bash
.\gradlew.bat installDebug
```

On macOS / Linux use `./gradlew installDebug`.

### Run Tests

```bash
.\gradlew.bat test
```

On macOS / Linux use `./gradlew test`.

## Project Structure

```
app/src/main/java/com/example/fillo/
├── MainActivity.java        # Home screen: balance, stats, categories, expenses
├── SetupActivity.java       # First-run setup and budget settings
├── BudgetAlerts.java        # Alert levels and notifications
├── data/
│   ├── BudgetRepository.java  # Saves settings and expenses
│   ├── Expense.java
│   ├── Category.java
│   ├── Money.java             # Parsing and formatting amounts
│   └── MonthKey.java          # Month calculations
└── ui/
    ├── ExpenseAdapter.java    # Expense list
    ├── ExpenseSheet.java      # Add / edit bottom sheet
    └── WaveFillView.java      # Animated fill gauge
```

## Permissions

| Permission | Why |
|---|---|
| `POST_NOTIFICATIONS` | Budget alerts on Android 13 and later |
