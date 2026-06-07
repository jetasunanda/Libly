# Libly

Libly is a native mobile ebook manager built with **Kotlin Multiplatform**, **Jetpack Compose for Android**, and a SwiftUI iOS skeleton. The app is designed to be offline-first, minimal, lightweight, and comfortable for reading PDF/EPUB ebooks.

## Current Status

### Available on Android

- Native Android app with Jetpack Compose.
- Kotlin Multiplatform shared module.
- Local database with SQLDelight.
- PDF/EPUB import flow.
- Offline file validation before saving.
- Scan progress dialog during import.
- Required scan result confirmation dialog after successful scan.
- Risk explanation for unsafe files.
- Risky files can be deleted or kept in quarantine.
- Quarantined files are not opened automatically.
- Local ebook library.
- Public `Documents/Libly/ebooks` storage strategy for imported books.
- Public folder recovery after reinstall when files are still available.
- PDF reader with Android `PdfRenderer`.
- Default vertical scroll reading mode.
- Optional page-by-page reading mode with Previous/Next buttons.
- Pinch zoom support for PDF pages.
- Annotation mode toggle to prevent accidental highlights.
- Area highlight on PDF pages only when annotation mode is enabled.
- Optional notes for highlights.
- Automatic last-page saving while reading.
- Restore last read page when reopening a book.
- Persisted dark mode setting.
- Persisted default reading mode setting.
- Charcoal & Soft Blue theme.
- Gradle wrapper.
- Shared unit tests.
- Android build and lint verification.

### Not final yet

- EPUB reader is not fully enabled yet because the current phase is PDF-first.
- PDF highlight is currently area-based, not exact text-selection like Mendeley.
- Online malware scan has the consent flow but still needs a real scan provider.
- iOS is currently a SwiftUI/KMP skeleton and requires macOS/Xcode project setup.

## Project Structure

```text
Libly/
  androidApp/
    src/main/java/com/libly/app/
      AndroidEbookImportGateway.kt
      LiblyPreferences.kt
      MainActivity.kt
      PdfRenderController.kt
      ui/theme/
    src/main/res/

  shared/
    src/commonMain/kotlin/com/libly/app/
      annotation/
      backup/
      core/
      database/
      importing/
      reader/
      repository/
      security/
      storage/
    src/commonMain/sqldelight/com/libly/app/database/
    src/commonTest/kotlin/com/libly/app/

  iosApp/
    iosApp/
      ContentView.swift
      LiblyIosApp.swift
      DesignSystem/
      Features/

  gradle/
  gradlew
  gradlew.bat
  settings.gradle.kts
  build.gradle.kts
```

## Requirements

### Android development

- Android Studio.
- JDK 17 or newer.
- Android SDK.
- Android emulator or physical Android device.
- Windows, macOS, or Linux.

On Windows, Android Studio usually provides JDK at:

```text
C:\Program Files\Android\Android Studio\jbr
```

Android SDK is usually located at:

```text
%LOCALAPPDATA%\Android\Sdk
```

### iOS development

Running iOS requires:

- macOS.
- Xcode.
- iOS Simulator.
- Xcode project/workspace setup.
- KMP `Shared` framework integration.

The iOS app cannot be run from Windows.

## Android Environment Setup on Windows

Open a terminal in the project root:

```powershell
cd C:\ProjectApps\Libly
```

PowerShell setup:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
```

CMD setup:

```bat
cd /d C:\ProjectApps\Libly
set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
set "PATH=%JAVA_HOME%\bin;%PATH%"
```

## Run the Android App

### Option 1: Run from Android Studio

1. Open Android Studio.
2. Choose **Open**.
3. Select the project folder:

   ```text
   C:\ProjectApps\Libly
   ```

4. Wait for Gradle sync to finish.
5. Open **Device Manager**.
6. Start an emulator or connect a physical Android phone.
7. Select the `androidApp` run configuration.
8. Click **Run**.

### Option 2: Run from terminal

Make sure an emulator is running or a phone is connected.

Check connected devices:

```powershell
adb devices
```

Install the debug build:

```powershell
.\gradlew.bat :androidApp:installDebug
```

If successful, the app will be installed as **Libly**.

## Run on a Physical Android Phone via USB

1. Enable **Developer Options** on the phone.
2. Enable **USB Debugging**.
3. Connect the phone with a USB cable.
4. Accept the **Allow USB debugging** prompt on the phone.
5. Check device status:

```powershell
adb devices
```

Expected output:

```text
<device-id>    device
```

Then install:

```powershell
.\gradlew.bat :androidApp:installDebug
```

If the status is `unauthorized`, unplug and reconnect the USB cable, then accept the debugging prompt again.

## Build the Android App

### Build debug APK

```powershell
.\gradlew.bat :androidApp:assembleDebug
```

Debug APK output:

```text
androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

### Build release APK

```powershell
.\gradlew.bat :androidApp:assembleRelease
```

Release notes:

- Production release requires signing configuration.
- This project does not include a production keystore yet.

### Clean build

```powershell
.\gradlew.bat clean
.\gradlew.bat :androidApp:assembleDebug
```

## Test and Verification

### Run shared unit tests

```powershell
.\gradlew.bat :shared:testDebugUnitTest
```

Shared tests cover:

- PDF/EPUB file validation.
- Import policy.
- Quarantine policy.
- Reading position policy.
- Highlight policy.
- Backup codec.

### Run Android unit tests

```powershell
.\gradlew.bat :androidApp:testDebugUnitTest
```

### Run shared checks

```powershell
.\gradlew.bat :shared:check
```

### Run Android app checks

```powershell
.\gradlew.bat :androidApp:check
```

### Run Android lint

```powershell
.\gradlew.bat :androidApp:lintDebug
```

Lint report:

```text
androidApp/build/reports/lint-results-debug.html
```

### Recommended verification after code changes

```powershell
.\gradlew.bat :shared:testDebugUnitTest
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :androidApp:lintDebug
```

## How to Use the App

### 1. Open Libly

Install and open **Libly** on an emulator or physical Android device.

### 2. Import an ebook

1. Open the **Library** tab.
2. Tap **Import**.
3. Select a PDF or EPUB file.
4. The app copies the file, validates it, and runs the scan flow.
5. A **Scan ebook** progress dialog appears.
6. After the scan finishes, a **Scan complete** dialog appears.
7. Tap **OK** to confirm the scan result.

### 3. Safe file behavior

If the file is safe:

- The file is saved to the library.
- A scan result dialog is shown.
- The PDF opens automatically.
- The scan status is visible on the book card.

### 4. Risky file behavior

If the file is risky:

- The app shows a **Risky file detected** dialog.
- The dialog explains why the file is risky.
- You can choose:
  - **Keep quarantined**: save the file but keep it quarantined.
  - **Delete**: remove the file and do not save it.

Quarantined files:

- Stay visible in the library.
- Are not opened automatically.
- Show their risk summary.
- Can be deleted from the library.

### 5. Choose reading mode

The app supports two PDF reading modes:

- **Scroll**: vertical scrolling, default mode.
- **Page**: page-by-page reading with Previous/Next buttons.

You can switch reading mode inside the PDF reader or from **Settings**.

### 6. Zoom PDF pages

Use a two-finger pinch gesture to zoom in or zoom out.

You can also tap **Reset zoom** to return to the default zoom level.

### 7. Read without accidental highlights

Highlighting is disabled by default while reading.

To create highlights:

1. Tap **Annotate**.
2. The button changes to **Annotating**.
3. Drag an area on the PDF page.
4. Add an optional note.
5. Tap **Save**.

To continue reading comfortably, tap **Annotating** again to turn annotation mode off.

### 8. Last page restore

The app automatically saves the current page while reading.

When you reopen the PDF, Libly restores the last page you were reading.

### 9. Delete a book

1. Go back to **Library**.
2. Find the book.
3. Tap **Delete**.

Deleting a book removes:

- The database record.
- Reading position.
- Highlights.
- Local ebook file.

### 10. Dark mode

1. Open **Settings**.
2. Enable **Dark mode**.

The setting is saved and restored the next time the app starts.

## Public Storage and Reinstall Behavior

Imported books are saved under a public app folder:

```text
Documents/Libly/ebooks/{bookId}/original.pdf
Documents/Libly/ebooks/{bookId}/original.epub
```

This strategy allows ebook files to remain available after uninstall/reinstall as long as the public folder is not deleted by the user or the device.

On app startup, Libly scans the public folder and recovers available books into the local database.

Important notes:

- Android storage behavior can vary by device and OS version.
- If the public folder is deleted, the app cannot recover those books.
- Metadata such as highlights and reading positions are still stored in the local database and may be lost on uninstall unless a backup feature is added later.

## File Scan Behavior

The offline validation checks:

- File extension.
- MIME type.
- File signature/header.
- File size.
- Basic EPUB ZIP structure.
- Suspicious EPUB entries.
- Empty files.
- Format mismatches.

Risk levels:

```text
SAFE      Passed initial safety validation
LOW       Low risk
MEDIUM    Medium risk
HIGH      High risk
CRITICAL  Unsafe or invalid
UNKNOWN   Unknown or recovered file
```

## Troubleshooting

### `No connected devices!`

Gradle built the app, but there is no active emulator or connected phone.

Check devices:

```powershell
adb devices
```

If no device appears:

- Start an emulator from Android Studio Device Manager, or
- Connect a phone with USB debugging enabled.

Then run:

```powershell
.\gradlew.bat :androidApp:installDebug
```

### `The filename, directory name, or volume label syntax is incorrect`

This usually happens when a PowerShell command is run in CMD, or when the path syntax is incorrect.

PowerShell:

```powershell
cd C:\ProjectApps\Libly
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :androidApp:installDebug
```

CMD:

```bat
cd /d C:\ProjectApps\Libly
set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
gradlew.bat :androidApp:installDebug
```

### `JAVA_HOME is not set`

Set `JAVA_HOME`:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
```

Check Java:

```powershell
java -version
```

### Android SDK not found

Set `ANDROID_HOME`:

```powershell
$env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
```

Check the path:

```powershell
Test-Path $env:ANDROID_HOME
```

If the result is `False`, install Android SDK from Android Studio.

### PDF cannot be opened

Possible causes:

- Corrupted PDF.
- Password-protected PDF.
- File extension is `.pdf`, but the file is not a real PDF.
- The file could not be copied to app storage.

Try importing another valid PDF.

### Highlight is not exactly like Mendeley yet

The current implementation uses area highlights over rendered PDF pages.

Exact text-level selection requires a PDF library with text extraction and annotation coordinate mapping.

Possible next options:

- Integrate MuPDF open-source and review AGPL license implications.
- Build custom text extraction and selection mapping.
- Use a commercial PDF SDK if full Mendeley-like annotation is required.

## Important Commands

```powershell
.\gradlew.bat :androidApp:installDebug
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :shared:testDebugUnitTest
.\gradlew.bat :androidApp:lintDebug
.\gradlew.bat :androidApp:check
```

## Roadmap

1. Full text-level PDF highlighting.
2. EPUB reader support.
3. Real online malware scan provider.
4. Backup and restore for highlights, notes, and reading positions.
5. Better public storage recovery for all Android versions.
6. iOS Xcode project setup.
7. Android instrumentation tests.
