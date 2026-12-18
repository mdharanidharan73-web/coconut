# Madesh Tender Coconut – Bill Maker

![Madesh Tender Coconut Banner](app/src/main/res/drawable/img_coconut_banner.jpg)

A commercial, offline-first Android billing application built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **Room Database** for **MADESH TENDER COCONUT – COCONUT CATERING SERVICES** (India, ₹ INR).

---

## Features

- **Dashboard**: Live KPI cards for Total Orders, Today's Orders, Total Sales (₹), Pending Payments (₹), Paid Invoices count, Recent Orders, and a prominent **Create New Bill** button.
- **Create & Edit Invoices**:
  - Auto-generated sequential invoice numbers (`MTC-YYYY-XXXX`)
  - Invoice & Event date pickers
  - Customer name, phone, delivery location, and saved customer picker
  - Automatic instant billing formulas:
    - `Coconut Amount = Quantity × Rate`
    - `Grand Total = Coconut Amount + Transport + Additional Charges`
    - `Balance Due = Grand Total − Advance Payment`
  - **Editable & Toggleable Important Note** pre-loaded with the complimentary coconut cutting & venue waste disposal notice.
- **A4 PDF Invoice Generator & Preview**:
  - Generates clean A4 PDF invoices (`595 × 842` vector layout) with business branding, itemized table, Indian Rupee totals, UPI details, Important Note, and thank-you message.
  - Built-in zoomable PDF page preview, **Download PDF** (Downloads folder / SAF), **Open Externally**, **Share PDF**, and **Print Invoice**.
- **WhatsApp Integration**:
  - One-tap **Share Invoice & Summary on WhatsApp** attaching the generated PDF via `FileProvider` along with a formatted WhatsApp bill summary (customer name, coconut quantity, grand total, advance paid, and balance due).
- **Order History**:
  - Search by customer name, invoice number, event, or phone
  - Filter by payment status (`Paid`, `Partial`, `Unpaid`) and date (`Today`, `This Month`, `Custom Date`)
- **Customer Management**:
  - Auto-synced customer directory with order count, total billed, pending balance, one-tap phone call, and **New Bill** shortcut.
- **Payment Tracking**:
  - Pending Bills queue, chronological Payment Ledger (UPI / Cash / Bank Transfer / Cheque), and Settled Bills view.
- **Business Settings & Offline Backup/Restore**:
  - Configure business name, tagline, phone, address, UPI ID, GST/Reg No, default rate/transport, invoice numbering, and default notes.
  - Export and restore complete JSON backups (`customers`, `invoices`, `payment_records`, `business_settings`) using Android Storage Access Framework (no broad storage permissions needed).

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material Design 3 (Navy Blue, White & Coconut Green theme)
- **Navigation**: Jetpack Navigation Compose
- **Local Persistence**: Room Database (`madesh_coconut_billing.db`) with KSP
- **PDF & Printing**: Android `PdfDocument`, `PdfRenderer`, `PrintManager`, `FileProvider`
- **Testing**: JUnit 4 + Robolectric + Coroutines Test

---

## Building Locally (Android Studio / Gradle)

1. Open this repository in **Android Studio** (Ladybug or newer) with JDK 17/21.
2. Let Gradle sync dependencies.
3. Run unit & Robolectric tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
4. Build an installable Debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   The APK is generated at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Automated APK Builds (GitHub Actions)

The workflow in `.github/workflows/android-build.yml` runs automatically on:
- Every push to `main`
- Version tags matching `v*` (e.g., `v1.0.0`)
- Manual trigger (**Actions → Android CI & APK Build → Run workflow**)

Each run executes unit tests, builds the installable APK, and uploads it under **Actions → Artifacts** (`madesh-coconut-bill-maker-debug-apk`). Pushing a tag like `v1.0.0` automatically publishes a **GitHub Release** with the downloadable APK attached.

---

## Installing the APK on an Android Phone

1. Download `app-debug.apk` from **GitHub Actions Artifacts** (extract the `.zip` if downloaded from Actions) or directly from **GitHub Releases**.
2. Transfer or open the `.apk` file on your Android phone.
3. If prompted, tap **Settings → Allow from this source** (Install unknown apps) for your browser/file manager.
4. Tap **Install**, then open **Madesh Bill Maker** from your home screen.

---

## Secure Release Signing Setup (Optional Production Release)

Never commit `.jks` keystores or passwords to Git. To enable signed Release APKs in GitHub Actions:

1. Generate a release keystore locally:
   ```bash
   keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Base64-encode your keystore:
   ```bash
   base64 -w 0 my-upload-key.jks
   ```
3. Add these **Repository Secrets** in GitHub (**Settings → Secrets and variables → Actions**):
   - `SIGNING_KEYSTORE_BASE64`: Base64 string of `my-upload-key.jks`
   - `STORE_PASSWORD`: Keystore password
   - `KEY_PASSWORD`: Key password
