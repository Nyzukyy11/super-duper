# LendTrack Android (Kotlin + Jetpack Compose)

This is a Kotlin Android version of your LendTrack design, implemented in **Jetpack Compose** with working navigation and sample data.

## Implemented Screens

- Login
- Dashboard
- Loans (In Progress / Paid / Due filters)
- Accounts list (Active / Inactive + search)
- Account detail
- Create account
- Admin

## Upgrades Added (Missing/Extended Pages)

- Payment Entry page
- Reports page
- Notifications page
- Settings page

## How It Works

### 1. Entry and Auth Flow
- `MainActivity` launches `LendTrackApp()`.
- App starts on `LoginScreen`.
- Once login fields are filled and Login is tapped, it opens the main app scaffold.

### 2. Main Navigation
- Bottom navigation has 4 tabs:
  - Dashboard
  - Loans
  - Accounts
  - Admin
- Navigation is handled by `NavHost` in:
  - `app/src/main/java/com/lendtrack/app/MainActivity.kt`

### 3. Data Model (Current Version)
- Uses in-memory sample data (`remember` + `mutableStateListOf`) for:
  - `Loan`
  - `Account`
- Any action (like creating account or adding payment) updates state immediately in UI.

### 4. Feature Behavior
- **Loans:** filter by status, view cards.
- **Accounts:** filter, search, open details, add account.
- **Payment Entry:** adds a new loan/payment-style record.
- **Reports:** aggregates amounts per status.
- **Notifications/Settings:** toggles for operational preferences.

## Run the Application

## Option A: Android Studio (recommended)
1. Open Android Studio.
2. `File > Open` and select:
   - `E:\Codes\Codex\lendtrack-android`
3. Let Gradle sync.
4. Run on emulator or connected Android device.

## Option B: Command Line (from this folder)
```bash
cd E:\Codes\Codex\lendtrack-android
gradle :app:assembleDebug
```

Generated APK (if build succeeds):
- `app/build/outputs/apk/debug/app-debug.apk`

## Notes
- If Gradle sync asks for Android SDK, install SDK Platform 35 from SDK Manager.
- This version is UI-first and local-state based. For production, next step is adding:
  - Room database (offline persistence)
  - ViewModel + Repository layers
  - Authentication backend
  - Input validation and form error handling
