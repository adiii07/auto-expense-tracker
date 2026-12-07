# Expense Tracker

An offline-first Android expense tracker built with **Kotlin and Jetpack Compose** that automatically tracks and categorizes personal expenses and income by parsing Indian bank, UPI, card, and subscription SMS alerts in real time.

## Screenshots

### Dashboard
![Expense Tracker Dashboard](screenshots/dashboard.jpg)

### Categories & Budget Management
![Categories and Budget Management](screenshots/categories.jpg)

## Features

### Automatic Transaction Tracking
- Automatically detects incoming bank transaction SMS alerts in the background.
- Scans up to 300 recent SMS messages to import historical transactions.
- Preserves original SMS timestamps for accurate transaction records.
- Supports multiple Indian banks and different SMS formats.
- Extracts transaction amounts, merchant names, payment methods, bank names, and masked account numbers.

### Smart Categorization
- Automatically categorizes transactions using merchant names and payment-method heuristics.
- Comes with 10 predefined expense and income categories.
- Supports custom categories, icons, colors, and monthly budgets.
- Learns merchant-to-category mappings from user corrections.
- Retroactively updates previous transactions when a new merchant rule is created.
- Sends notifications for transactions that cannot be automatically categorized.

### Bank SMS Filtering
- Supports configurable filtering for 13 major Indian banks.
- Includes sender ID and SMS body matching.
- Allows users to add custom bank sender IDs and keywords.
- Filtering can be enabled or disabled through the app.

### Dashboard & Analytics
- Monthly expense, income, and net balance overview.
- Category-wise spending breakdown.
- Monthly budget tracking and progress.
- Recent transaction activity.
- Alerts for uncategorized transactions.

### Transaction Management
- Searchable transaction history.
- Filters by transaction type, payment method, and category.
- Manual transaction entry.
- Edit and delete existing transactions.
- Option to save category corrections as permanent merchant rules.

### Testing & Simulation
- Built-in SMS parser simulator with sample bank and merchant messages.
- Supports testing different transaction formats without requiring actual bank SMS messages.

## Tech Stack

| Component | Technology |
|---|---|
| Language | Kotlin |
| UI Framework | Jetpack Compose |
| Design System | Material Design 3 |
| Architecture | MVVM + Repository Pattern |
| Database | Room (SQLite) |
| Local Preferences | SharedPreferences |
| Asynchronous Operations | Kotlin Coroutines & Flow |
| State Management | StateFlow |
| Testing | JUnit 4, Robolectric |

## Architecture

The application follows an MVVM architecture with a Repository layer.

### Transaction Processing Flow

1. **SMS Ingestion:** Incoming messages are captured using an Android BroadcastReceiver. Historical messages can also be imported through inbox scanning.
2. **Bank Filtering:** Messages are checked against configured bank sender IDs and custom keywords.
3. **SMS Parsing:** A regex-based parser extracts transaction details, including amount, merchant, transaction type, payment method, and bank information.
4. **Categorization:** Merchant mappings and predefined heuristics determine the appropriate category.
5. **Persistence:** Transactions are stored locally using Room Database.
6. **Feedback Loop:** User corrections can be saved as merchant rules, improving categorization for future and existing transactions.

## Privacy & Offline Support

- **100% on-device processing:** All SMS parsing, categorization, and rule learning happen locally.
- **No external servers:** Financial SMS data is never transmitted to external servers.
- **Offline-first:** Core functionality works without an internet connection.
- **Local storage:** Transactions, categories, and merchant mappings are stored in a Room database.

## Permissions

| Permission | Purpose |
|---|---|
| `RECEIVE_SMS` | Detect incoming transaction SMS alerts. |
| `READ_SMS` | Import historical transactions from the SMS inbox. |
| `POST_NOTIFICATIONS` | Notify users about uncategorized transactions (Android 13+). |

SMS permissions are optional for manual transaction entry and testing through the built-in SMS simulator.

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt
├── data/
│   ├── AppDatabase.kt
│   ├── BankFilterManager.kt
│   ├── Category.kt
│   ├── ExpenseDao.kt
│   ├── ExpenseRepository.kt
│   ├── ExpenseTransaction.kt
│   └── MerchantCategoryMapping.kt
├── parser/
│   └── SmsParser.kt
├── receiver/
│   ├── SmsReceiver.kt
│   └── UncategorizedNotificationManager.kt
├── viewmodel/
│   └── ExpenseViewModel.kt
└── ui/
    ├── components/
    ├── dialogs/
    ├── screens/
    └── theme/
```

## Android Requirements

- Minimum SDK: 24 (Android 7.0)
- Target SDK: 36
- Compile SDK: 36
- Built with Kotlin and Android Studio
