<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" alt="Avenido Dental Clinic Logo" width="96" height="96" />

# Avenido Dental Clinic Management System

**Modern Native Android Clinical Operations, FDI Dental Odontogram & Interactive 3D Arch Viewer**

[![Platform](https://img.shields.io/badge/Platform-Android%20(API%2024%E2%80%9337)-0F2942?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-0D9488?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-0F2942?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20Storage-0D9488?style=for-the-badge&logo=firebase&logoColor=white)](https://firebase.google.com/)
[![Three.js](https://img.shields.io/badge/3D%20Viewer-Three.js%200.149%20(Offline)-0F2942?style=for-the-badge&logo=threedotjs&logoColor=white)](https://threejs.org/)
[![Version](https://img.shields.io/badge/Version-1.2%20(Build%203)-475569?style=for-the-badge)](#)

*Built for dental clinic administrators, dentists, staff, and receptionists to manage patient records, clinical charting, treatments, billing, payments, reporting, and role-based operations from a single native Android application.*

---

[Overview](#project-overview--objectives) • [Features](#complete-list-of-implemented-features) • [Dental Chart](#dental-chart--fdi-odontogram) • [Architecture](#system-architecture) • [Firebase](#firebase-integration--configuration) • [Setup](#installation--setup-guide) • [Security](#security--data-protection) • [Testing](#testing-instructions--verified-results)

</div>

---

## Table of Contents

1. [Project Overview & Objectives](#project-overview--objectives)
2. [Complete List of Implemented Features](#complete-list-of-implemented-features)
3. [Dashboard & System Modules](#dashboard--system-modules)
4. [Patient Management](#patient-management)
5. [Appointment Management](#appointment-management)
6. [Dental Chart / FDI Odontogram](#dental-chart--fdi-odontogram)
7. [2D & 3D Dental Chart](#2d--3d-dental-chart)
8. [Permanent, Primary & Mixed Dentition](#permanent-primary--mixed-dentition)
9. [Treatment Records](#treatment-records)
10. [Billing, Invoices & Payments](#billing-invoices--payments)
11. [Authentication & User Roles](#authentication--user-roles)
12. [Email & SMS Notifications](#email--sms-notifications)
13. [Technology Stack](#technology-stack)
14. [System Architecture](#system-architecture)
15. [Project Directory Structure](#project-directory-structure)
16. [Firebase Integration & Configuration](#firebase-integration--configuration)
17. [Installation & Setup Guide](#installation--setup-guide)
18. [How to Run the Application](#how-to-run-the-application)
19. [Security & Data Protection](#security--data-protection)
20. [Testing Instructions & Verified Results](#testing-instructions--verified-results)
21. [Known Limitations](#known-limitations)
22. [Future Improvements](#future-improvements)
23. [Credits & License](#credits--license)

---

## Project Overview & Objectives

**Avenido Dental Clinic Management System** (`com.example.avenidodentalclinic`) is a native Android application developed in **Kotlin** and **Jetpack Compose (Material 3)** with **Firebase** as its real-time cloud backend.

### Core Objectives
* **Centralize Clinical & Administrative Operations:** Bring patient profiles, medical histories, clinical attachments, dental charting, treatments, invoicing, and payment ledgers into one cohesive mobile workflow.
* **Deliver Clinical-Grade Dental Charting:** Upgrade traditional tooth charting into an **ISO 3950 FDI 5-surface 2D odontogram** synchronized with a genuine **offline Three.js WebGL 3D dental arch viewer**, while maintaining 100% backward compatibility with legacy Universal `1–32` Firestore records.
* **Enforce Role-Based Access & Financial Integrity:** Protect clinic records using explicit role permissions (`ADMIN`, `DENTIST`, `STAFF`, `RECEPTIONIST`), atomic Firestore billing transactions, and an append-only payment ledger.
* **Provide a Clean Healthcare UX:** Support light and dark Material 3 themes, responsive portrait layouts, edge-to-edge dialogs, and real-time reactive updates via Kotlin `StateFlow`.

---

## Complete List of Implemented Features

The table below distinguishes between **currently implemented** capabilities and **planned** modules based on the actual codebase.

| Module | Status | Summary |
|---|---|---|
| **Role-Aware Dashboards** | Implemented | Separate Admin (`DashboardScreen`) and Staff (`StaffDashboardScreen`) operational dashboards with live KPIs and quick actions |
| **Patient Management** | Implemented | Full patient CRUD, search, demographics, medical history chips, allergies, emergency contacts, clinical file uploads, and profile tabs |
| **2D FDI Dental Odontogram** | Implemented | Native Compose Canvas 5-surface FDI charting, Permanent/Mixed/Primary modes, multi-select, clinical legend, and legacy Universal `1–32` compatibility |
| **3D Dental Arch Viewer** | Implemented | Bundled offline Three.js WebGL interactive 3D viewer synchronized with 2D FDI findings, camera presets, and direct `Chart in 2D` handoff |
| **Treatment Catalog & Records** | Implemented | Standardized clinic treatment catalog + per-patient treatment records linked to automatic invoice creation and patient balance updates |
| **Billing, Invoices & Payments** | Implemented | Invoice creation, partial/full payment recording via atomic Firestore transactions, payment status tracking, and append-only payment history |
| **Financial & Operational Reports** | Implemented | Real-time revenue, collections, outstanding balances, and clinic summary analytics (`ReportsScreen`) |
| **Authentication & Staff RBAC** | Implemented | Firebase Auth login/registration, blocked public `ADMIN` self-registration, Admin staff management, account deactivation, and activity audit logs |
| **In-App Notifications** | Implemented | Real-time Firestore notification feed with unread bottom-bar badge, mark-read/mark-all-read, delete, and patient profile deep links |
| **Email Notifications** | Implemented (Cloud Functions) | Welcome and payment receipt email support via `EmailRepositoryImpl` and Firebase Cloud Functions (`sendWelcomeEmail`, `sendPaymentEmail`) |
| **Manual Device SMS** | Implemented | Direct `smsto:` Android intent on Patient Profile to text patients using the device's native messaging app |
| **Automated SMS API (Semaphore)** | Removed | Previously implemented via Semaphore API and `sendSms` Cloud Function; fully removed to remain compatible with the Firebase Spark plan |
| **Appointment Management** | Planned | Not yet implemented as an Android UI/repository module; future-safe `appointments` collection rule is prepared in `firestore.rules` |

---

## Dashboard & System Modules

The application uses a 5-tab Material 3 bottom navigation bar (`Home`, `Patients`, `Treatments`, `Alerts`, `Settings`) rendered for authenticated active clinic accounts:

* **Admin Dashboard (`DashboardScreen`):** Displays real-time clinic KPIs (total patients, total revenue, outstanding receivables, recent activity) with quick shortcuts to Billing, Reports, Staff Management, and Patient Registration.
* **Staff Dashboard (`StaffDashboardScreen`):** Streamlined operational view tailored to `DENTIST`, `STAFF`, and `RECEPTIONIST` workflows.
* **Reports (`ReportsScreen`):** Aggregates invoice totals, collected payments, pending balances, and operational counts from Firestore in real time.
* **Settings (`SettingsScreen`):** Manages clinic profile branding (Admin-only edit), persistent Light/Dark mode (`DataStore`), Email notification toggle, app version metadata, and sign-out confirmation.
* **Staff Management (`StaffManagementScreen`):** Admin-only interface to view clinic accounts, adjust non-admin staff roles, deactivate/reactivate accounts, and review immutable activity logs (`activity_logs`).

---

## Patient Management

Implemented across `PatientListScreen`, `AddPatientScreen`, `PatientProfileScreen`, `PatientViewModel`, and `PatientProfileViewModel`:

* **Patient Directory:** Alphabetically sorted real-time list from Firestore with instant search and quick patient registration.
* **Comprehensive Intake & Editing (`AddPatientScreen`):**
  * Required demographics: full name, date of birth (with automatic age calculation), gender, contact number, and address.
  * Clinical background: selectable medical history chips (`Diabetes`, `Hypertension`, `Asthma`, `Heart Disease`, `Allergy`, `Pregnant`, `None`), allergy details, current medications, dental history, emergency contact, email, and clinical notes.
  * Double-submit protection (`Resource.Loading` guard) on add, update, and delete operations.
* **Patient Profile (`PatientProfileScreen`):**
  * Quick contact actions: call patient, native SMS (`smsto:`), and email.
  * Tabbed clinical workspace: **Overview**, **Dental Chart (2D & 3D)**, **Treatments**, **Billing / Payments**, and **Files** (upload/view/delete clinical images and PDFs up to 10 MB via Firebase Storage).
  * Financial safety: only active `ADMIN` users can delete patients, and Firestore rules prevent deleting patients who still have an outstanding balance.

---

## Appointment Management

> **Implementation Status: Planned (Not Yet Implemented)**

* There is currently **no** Appointment Scheduling UI, ViewModel, or Repository in `app/src/main/`.
* A reusable `ComingSoonScreen` route exists in the navigation graph, and a future-safe `match /appointments/{appointmentId}` rule is already defined in `firestore.rules` (allowing active clinic users to read/create/update and `ADMIN`/`DENTIST`/`RECEPTIONIST` to delete) so an Appointments module can be added cleanly in a future release without restructuring security rules.

---

## Dental Chart / FDI Odontogram

Implemented natively with Jetpack Compose Canvas in `DentalChartScreen.kt`, `OdontogramCanvas.kt`, `DentalChart.kt`, and `DentalChartMapper.kt`:

* **ISO 3950 FDI Numbering:** Organized into **Patient's Right** (Upper `18–11` / `55–51`, Lower `48–41` / `85–81`) and **Patient's Left** (Upper `21–28` / `61–65`, Lower `31–38` / `71–75`).
* **Interactive 5-Surface Diagram:** Each tooth renders clickable **Occlusal/Incisal (`O`)**, **Buccal/Labial (`B`)**, **Lingual/Palatal (`L`)**, **Mesial (`M`)**, and **Distal (`D`)** zones stored independently in Firestore.
* **Clinical Workflows:**
  * **Clinical Legend Bottom Sheet:** Visual reference explaining every tooth status, finding symbol, and surface condition color.
  * **Multi-Select (`Select Several`):** Apply clinical findings or statuses across multiple teeth in a single batch merge operation.
  * **Mark Uncharted Sound:** One-tap action to mark all remaining uncharted teeth in the active dentition mode as `Present (Sound)`.
  * **Per-Tooth Notes & Chart Summaries:** Individual clinical notes per FDI tooth alongside real-time counts of Sound, Findings, and Uncharted teeth.

### Supported Clinical Notation

| Category | Codes & Labels |
|---|---|
| **Tooth Statuses** | `Uncharted`, `✓` Present (Sound), `M` Missing: Caries, `MO` Missing: Other Cause, `Im` Impacted, `Un` Unerupted, `Rf` Root Fragment, `Imp` Implant, `P` Bridge Pontic, `Rm` Removable Denture |
| **Tooth Findings** | `JC` Crown, `Ab` Bridge Abutment, `RCT` Root Canal Treated, `V` Veneer, `Fx` Fractured |
| **Surface Conditions** | `Co` Composite, `C` Caries, `Am` Amalgam, `S` Sealant, `TF` Temp Filling, plus `Clear` (Eraser) |

---

## 2D & 3D Dental Chart

### 2D Clinical Odontogram (Jetpack Compose Canvas)
* Fast, native, touch-friendly 5-surface vector diagrams designed for chairside Android phone input.
* Live synchronization with Firestore (`dentalCharts/{patientId}`) using `SetOptions.mergeFields(...)` so legacy Universal `1–32` `teeth` arrays are **never overwritten or deleted**.

### Interactive 3D Dental Arch Viewer (Offline Three.js WebGL)
Implemented in `DentalChart3dDialog.kt`, `DentalChart3dSerializer.kt`, and `app/src/main/assets/dental3d/` (`index.html`, `dental3d.js`, `three.min.js` v0.149.0):

* **100% Offline Bundled Assets:** Loads locally from `file:///android_asset/dental3d/index.html` with zero external CDN requests.
* **Interactive Camera Controls:** Touch drag + on-screen **Turn** (orbit) / **Move** (pan) / **Zoom (`+` / `-`)** pad, **Reset Camera**, and one-tap **Front**, **Upper Arch**, and **Lower Arch** presets.
* **Portrait Framing & Studio Rendering:** Dynamic aspect-aware camera distance keeps complete upper and lower arches centered without cropping posterior molars on portrait phones, rendered with ACES Filmic tone mapping and high-contrast enamel/gingiva shading inside an edge-to-edge fullscreen dialog.
* **Bi-Directional 3D ↔ 2D Sync:** Every 3D tooth reflects current FDI findings and badges (`C`, `Co`, `JC`, `RCT`, `Imp`, `M`, etc.). Tapping a tooth in 3D opens an inspection banner with a **`Chart in 2D`** action that closes the 3D dialog, switches the 2D view to the matching side, and opens the Phase 2 tooth editor directly; saving in 2D updates the 3D scene immediately upon reopening.
* **Graceful Fallback:** Clean WebView lifecycle cleanup (`onPause`, `stopLoading`, `removeJavascriptInterface`, `destroy`) and a **`3D Viewer Unavailable`** fallback card if WebGL fails to initialize.

---

## Permanent, Primary & Mixed Dentition

| Mode | 2D Odontogram | 3D Arch Viewer | FDI Tooth Range |
|---|---|---|---|
| **Permanent** | Supported (32 teeth) | Supported (32 teeth) | `11–18`, `21–28`, `31–38`, `41–48` |
| **Primary** | Supported (20 teeth) | Supported (20 teeth) | `51–55`, `61–65`, `71–75`, `81–85` |
| **Mixed** | Supported (52 teeth: Permanent + Primary rows) | Toggles between Permanent & Primary arches | `11–48` + `51–85` |

* Switching dentition modes **never deletes or overwrites** existing charted records—all FDI tooth entries persist independently in the `fdiTeeth` map in Firestore.
* Existing legacy Universal `1–32` records are mapped read-only to FDI equivalents on load via `DentalChartMapper` without mutating the original legacy `teeth` field.

---

## Treatment Records

Implemented across `TreatmentListScreen`, `AddTreatmentScreen`, `AddTreatmentRecordScreen`, `TreatmentRepositoryImpl`, and `TreatmentRecordRepositoryImpl`:

* **Clinic Treatment Catalog:** Maintain standardized procedures with categories, descriptions, and default pricing (`ADMIN` and `DENTIST` can create/update; only `ADMIN` can delete).
* **Patient Treatment Records:** Record performed treatments with date, tooth reference, cost, notes, and status (`treatmentRecords`).
* **Automatic Billing Integration:** Creating a treatment record automatically links an invoice and updates the patient's balance cleanly.
* **Financial Audit Protection:** Treatment records with recorded payments (`amountPaid > 0`) are protected from deletion in both application logic and Firestore rules.

---

## Billing, Invoices & Payments

Implemented across `BillingScreen`, `AddInvoiceScreen`, `RecordPaymentDialog`, `BillingViewModel`, and `BillingRepositoryImpl`:

* **Invoice Management:** Create itemized invoices tied to a patient and treatment with live status badges (`Unpaid`, `Partial`, `Paid`).
* **Atomic Payment Recording:** Recording a payment executes inside a **Firestore transaction** that:
  1. Validates payment amount (`> 0` and not exceeding remaining balance).
  2. Appends an immutable record to the `payments` ledger.
  3. Recalculates invoice `amountPaid`, `balance`, and payment status.
  4. Synchronizes linked treatment record payment totals and the patient's `outstandingBalance`.
* **Duplicate Prevention & Auditability:** Loading-state guards block accidental double submissions, in-app `Payment Received` notifications are generated, and staff actions are logged to `activity_logs`.

---

## Authentication & User Roles

Implemented via `AuthRepositoryImpl`, `AuthViewModel`, `LoginScreen`, `RegisterScreen`, `RolePermissions`, and `firestore.rules`:

* **Active Account Enforcement:** Sign-in and live session observation verify that `users/{uid}.isActive == true`. If an Admin deactivates an account, the app immediately redirects the user to `LoginScreen`.
* **Privilege Escalation Prevention:** Public self-registration (`RegisterScreen` & `firestore.rules`) strictly disallows registering as `ADMIN`.

### Role-Based Access Control (RBAC) Matrix

| Capability | `ADMIN` | `DENTIST` | `STAFF` | `RECEPTIONIST` |
|---|:---:|:---:|:---:|:---:|
| Self-Register Publicly | Blocked | Allowed | Allowed | Allowed |
| Manage Staff Accounts & Audit Logs | Yes | No | No | No |
| Edit Clinic Profile | Yes | No | No | No |
| Create / Update Patients | Yes | Yes | Yes | Yes |
| Delete Patients (Zero Balance Only) | Yes | No | No | No |
| Edit 2D/3D Dental Chart | Yes | Yes | Yes | View Only |
| Manage Treatment Catalog | Create/Edit/Delete | Create/Edit | View Only | View Only |
| Create / Edit Treatment Records | Yes | Yes | Yes | View Only |
| Delete Unpaid Treatment Records | Yes | Yes | No | No |
| Create Invoices & Record Payments | Yes | Yes | Yes | Yes |
| View Financial & Clinic Reports | Yes | Yes | Yes | Yes |

---

## Email & SMS Notifications

### In-App Notifications (Implemented)
* Stored in Firestore (`notifications`) and streamed in real time to `NotificationsScreen` with a live unread badge on the **Alerts** navigation tab.
* Automatically triggered on new patient registration, recorded payments, and treatment updates.

### Email Notifications (Implemented — Requires Cloud Functions Deployment)
* `EmailRepositoryImpl` invokes two authenticated HTTPS Callable Cloud Functions in `functions/index.js`:
  * `sendWelcomeEmail` — triggered via `SendWelcomeNotificationUseCase` when registering a patient with an email address (when **Email Notifications** is enabled in Settings).
  * `sendPaymentEmail` — triggered from `BillingViewModel` and `PatientProfileViewModel` after recording a payment.
* Both functions verify an active clinic user via `requireActiveClinicUser(context)` and send mail via **Nodemailer** using server-side Firebase Functions email configuration (`functions.config().email`).
* *Note:* Deploying Firebase Cloud Functions requires upgrading the Firebase project to the **Blaze** plan and configuring SMTP credentials on the server.

### SMS Notifications (Current State)
* **Automated Semaphore SMS API:** **Removed.** All Semaphore client code, `sendSms` Cloud Function, `SmsRepository`, `SmsUtils`, `axios`, `retrofit`, `okhttp`, and API key references were removed so the clinic can operate cleanly on the **Firebase Spark (free)** plan with zero third-party SMS costs or secrets.
* **Manual Native SMS:** **Implemented & Preserved.** Tapping the message button on a patient's profile (`PatientProfileScreen`) opens the Android device's built-in SMS app via `Intent.ACTION_SENDTO` (`smsto:<phone>`).

---

## Technology Stack

| Layer | Technologies |
|---|---|
| **Language & Runtime** | ![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-0F2942?style=flat-square&logo=kotlin&logoColor=white) ![Coroutines](https://img.shields.io/badge/Coroutines%20%26%20Flow-1.11.0-0D9488?style=flat-square) ![Java](https://img.shields.io/badge/JVM%20Target-11-475569?style=flat-square) |
| **UI & Design System** | ![Jetpack Compose](https://img.shields.io/badge/Compose%20BOM-2026.02.01-0F2942?style=flat-square&logo=jetpackcompose&logoColor=white) ![Material 3](https://img.shields.io/badge/Material%203-Light%20%26%20Dark-0D9488?style=flat-square) ![Navigation](https://img.shields.io/badge/Navigation%20Compose-2.9.8-475569?style=flat-square) ![Coil](https://img.shields.io/badge/Coil-2.7.0-0F2942?style=flat-square) |
| **Dependency Injection** | ![Hilt](https://img.shields.io/badge/Dagger%20Hilt-2.60.1-0F2942?style=flat-square) ![KSP](https://img.shields.io/badge/KSP-2.2.10--2.0.2-0D9488?style=flat-square) |
| **Local Storage** | ![DataStore](https://img.shields.io/badge/Preferences%20DataStore-1.1.1-0F2942?style=flat-square) |
| **3D Graphics Engine** | ![Three.js](https://img.shields.io/badge/Three.js-0.149.0%20(Offline%20UMD)-0D9488?style=flat-square&logo=threedotjs&logoColor=white) ![WebGL](https://img.shields.io/badge/Android%20WebView-WebGL-475569?style=flat-square) |
| **Backend & Cloud** | ![Firebase](https://img.shields.io/badge/Firebase%20BOM-34.16.0-0F2942?style=flat-square&logo=firebase&logoColor=white) Auth • Cloud Firestore • Cloud Storage • Cloud Functions (Node.js 18, Nodemailer) |
| **Build & Testing** | ![AGP](https://img.shields.io/badge/AGP-9.3.1-0F2942?style=flat-square&logo=gradle&logoColor=white) ![JUnit](https://img.shields.io/badge/JUnit-4.13.2-0D9488?style=flat-square) ![Compose Test](https://img.shields.io/badge/Compose%20UI%20Test-AndroidX-475569?style=flat-square) |

---

## System Architecture

The application follows a **Clean MVVM + Repository** architecture with unidirectional state flow (`StateFlow`) and Hilt dependency injection.

```mermaid
flowchart TD
    subgraph UI["Presentation Layer (Jetpack Compose + Material 3)"]
        Screens["Screens: Auth, Dashboards, Patients,\n2D FDI Odontogram, Treatments, Billing,\nReports, Notifications, Staff, Settings"]
        WebView3D["DentalChart3dDialog\n(Android WebView + Offline Three.js WebGL)"]
        VMs["Hilt ViewModels\n(StateFlow & Coroutines)"]
    end

    subgraph Domain["Domain Layer"]
        Models["Models & RBAC\n(Patient, DentalChart, Invoice,\nPayment, RolePermissions)"]
        UseCases["Use Cases & Mappers\n(SendWelcomeNotificationUseCase,\nDentalChartMapper, DentalChart3dSerializer)"]
        RepoIfaces["Repository Interfaces"]
    end

    subgraph Data["Data Layer"]
        RepoImpls["Repository Implementations\n(Firestore, Auth, Storage, Functions)"]
        Prefs["UserPreferencesRepositoryImpl\n(Jetpack DataStore)"]
        Assets["Offline Bundled Assets\n(assets/dental3d/*.js, index.html)"]
    end

    subgraph Cloud["Firebase Backend"]
        Auth["Firebase Auth"]
        FS["Cloud Firestore\n(Transactions & Real-Time Listeners)"]
        Storage["Firebase Storage\n(patient_files/)"]
        CF["Cloud Functions (Optional)\n(sendWelcomeEmail, sendPaymentEmail)"]
    end

    Screens --> VMs
    Screens <--> WebView3D
    WebView3D --> Assets
    VMs --> UseCases
    VMs --> RepoIfaces
    UseCases --> RepoIfaces
    UseCases --> Models
    RepoIfaces -.-> RepoImpls
    RepoIfaces -.-> Prefs
    RepoImpls --> Auth
    RepoImpls --> FS
    RepoImpls --> Storage
    RepoImpls --> CF
```

### 2D ↔ 3D Dental Chart Data Flow

```mermaid
sequenceDiagram
    participant User as Clinician
    participant UI2D as DentalChartScreen (2D Canvas)
    participant Dialog3D as DentalChart3dDialog (WebView)
    participant ThreeJS as dental3d.js (Three.js)
    participant VM as PatientProfileViewModel
    participant FS as Cloud Firestore

    User->>UI2D: Tap "3D" button
    UI2D->>Dialog3D: Open fullscreen dialog with current DentalChart
    Dialog3D->>ThreeJS: Load file:///android_asset/dental3d/index.html
    ThreeJS-->>Dialog3D: AndroidDental3d.onViewerReady()
    Dialog3D->>ThreeJS: window.updateDentalChart(serializedFdiJson)
    User->>ThreeJS: Tap 3D tooth (e.g., FDI 36)
    ThreeJS-->>Dialog3D: AndroidDental3d.onToothSelected(36)
    User->>Dialog3D: Tap "Chart in 2D"
    Dialog3D->>UI2D: Dismiss 3D & open 2D Tooth 36 5-surface editor
    User->>UI2D: Save updated finding (e.g., JC Crown)
    UI2D->>VM: saveDentalChart(fdiMap, dentitionMode)
    VM->>FS: SetOptions.mergeFields("fdiTeeth", "dentitionMode", ...)
    Note over FS: Legacy Universal 1-32 "teeth" field remains untouched
```

---

## Project Directory Structure

```text
AvenidoDentalClinic/
├── app/
│   ├── build.gradle.kts                  # Android app config (minSdk 24, targetSdk 37, Compose, Hilt, Firebase)
│   └── src/
│       ├── main/
│       │   ├── assets/dental3d/          # Bundled offline Three.js 3D viewer (index.html, dental3d.js, three.min.js)
│       │   └── java/com/example/avenidodentalclinic/
│       │       ├── data/repository/      # Firebase Auth, Firestore, Storage, Functions & DataStore implementations
│       │       ├── di/                   # Hilt DI modules (AppModule, RepositoryModule)
│       │       ├── domain/
│       │       │   ├── model/            # Patient, DentalChart, Invoice, Payment, Treatment, User, RolePermissions
│       │       │   ├── repository/       # Repository contracts
│       │       │   └── usecase/          # SendWelcomeNotificationUseCase
│       │       ├── ui/
│       │       │   ├── auth/             # LoginScreen, RegisterScreen, AuthViewModel
│       │       │   ├── billing/          # BillingScreen, AddInvoiceScreen, RecordPaymentDialog, BillingViewModel
│       │       │   ├── components/       # Shared UI components (ComingSoonScreen)
│       │       │   ├── dashboard/        # DashboardScreen (Admin), StaffDashboardScreen, DashboardViewModel
│       │       │   ├── notifications/    # NotificationsScreen, NotificationsViewModel
│       │       │   ├── patient/          # PatientList, AddPatient, PatientProfile, 2D Odontogram, 3D Viewer
│       │       │   ├── reports/          # ReportsScreen, ReportsViewModel
│       │       │   ├── settings/         # SettingsScreen, SettingsViewModel
│       │       │   ├── staff/            # StaffManagementScreen, StaffViewModel
│       │       │   ├── theme/            # Sky Blue Material 3 Light/Dark theme & ThemeViewModel
│       │       │   ├── treatment/        # TreatmentListScreen, AddTreatmentScreen, TreatmentViewModel
│       │       │   ├── MainApp.kt        # Root NavHost, auth session guard & bottom navigation bar
│       │       │   └── Screen.kt         # Typed navigation routes
│       │       └── util/                 # DentalChartMapper, DentalChart3dSerializer, ValidationUtils, Resource
│       ├── test/                         # Local JVM unit tests (26 tests across 5 suites)
│       └── androidTest/                  # Instrumentation tests (WebView 3D integration & sync suite)
├── functions/
│   ├── index.js                          # Optional HTTPS Callable email functions (sendPaymentEmail, sendWelcomeEmail)
│   └── package.json                      # Cloud Functions manifest (Node.js 18, firebase-admin, firebase-functions, nodemailer)
├── gradle/libs.versions.toml             # Centralized Gradle version catalog
├── firebase.json                         # Firebase CLI targets (functions, firestore.rules, storage.rules)
├── .firebaserc                           # Default Firebase CLI project alias
├── firestore.rules                       # Role-based Cloud Firestore security rules (local, review before deploy)
└── storage.rules                         # Role-based Firebase Storage security rules (local, review before deploy)
```

---

## Firebase Integration & Configuration

### Firestore Collections

| Collection | Purpose | Access Summary (`firestore.rules`) |
|---|---|---|
| `users/{uid}` | Staff accounts, roles (`ADMIN`, `DENTIST`, `STAFF`, `RECEPTIONIST`), `isActive` flag | Self read or active Admin; public `ADMIN` creation blocked; deletes disabled |
| `clinic/profile` | Clinic name, address, contact branding | Public read for login branding; write restricted to active Admin |
| `patients/{patientId}` | Patient demographics, medical history, `outstandingBalance` | Active clinic users read/write; Admin delete only when balance `<= 0` |
| `dentalCharts/{patientId}` | FDI `fdiTeeth` map, `dentitionMode`, plus preserved legacy `teeth` array | Active users read; `ADMIN`/`DENTIST`/`STAFF` write; Admin delete |
| `treatments/{treatmentId}` | Clinic service & pricing catalog | Active users read; `ADMIN`/`DENTIST` write (`standardPrice >= 0`); Admin delete |
| `treatmentRecords/{recordId}` | Patient procedure history & cost tracking | Active users read; `ADMIN`/`DENTIST`/`STAFF` write; paid records non-deletable |
| `invoices/{invoiceId}` | Patient invoices, totals, paid amounts, remaining balances | Active users read/write; invoices with payments (`amountPaid > 0`) non-deletable |
| `payments/{paymentId}` | Append-only financial payment ledger | Active users read & create (`paymentAmount > 0`); update & delete disabled |
| `patientFiles/{fileId}` | Metadata for clinical X-rays, images, and PDFs | Active users read/create; `ADMIN`/`DENTIST`/`STAFF` update/delete |
| `notifications/{notificationId}` | Real-time clinic alert feed | Active clinic users read/create/update/delete |
| `activity_logs/{logId}` | Immutable staff action audit log | Active Admin read only; active user append only (`userId == auth.uid`); update/delete disabled |
| `appointments/{appointmentId}` | Future-safe rule for planned appointment scheduling | Active users read/create/update; `ADMIN`/`DENTIST`/`RECEPTIONIST` delete |

### Firebase Storage Paths (`storage.rules`)
* `patient_files/{patientId}/{fileName}` — Active clinic users may read and upload images (`image/*`) or PDFs (`application/pdf`) under **10 MB**; deletions restricted to `ADMIN`, `DENTIST`, and `STAFF`. All other paths are denied by default.

### Security & Configuration Files
* Place your project's `google-services.json` inside `app/` (never commit private server credentials or service account keys to public repositories).
* `firestore.rules`, `storage.rules`, `firebase.json`, and `.firebaserc` are prepared locally in the repository root and should be reviewed carefully before deploying with Firebase CLI.

---

## Installation & Setup Guide

### Prerequisites
* **Android Studio** (Meerkat / Narwhal or newer supporting AGP `9.3.1` and Kotlin `2.2.10`)
* **JDK 17+** (Gradle toolchain compiles Kotlin/Java with JVM target `11`)
* **Android SDK** with API `37` (`compileSdk = 37`, `minSdk = 24`)
* A **Firebase Project** with Authentication (Email/Password), Cloud Firestore, and Firebase Storage enabled

### Setup Steps

1. **Clone the repository**
   ```bash
   git clone <your-repository-url>
   cd AvenidoDentalClinic
   ```

2. **Configure Android SDK path**
   Open the project in Android Studio to generate `local.properties` automatically, or create `local.properties` at the project root:
   ```properties
   sdk.dir=/path/to/your/Android/sdk
   ```

3. **Add Firebase Android configuration**
   Download your `google-services.json` from the Firebase Console (for application ID `com.example.avenidodentalclinic`) and place it at:
   ```text
   app/google-services.json
   ```

4. **Sync Gradle & verify build**
   ```bash
   ./gradlew assembleDebug --no-daemon
   ```

5. *(Optional — Only if deploying rules or email Cloud Functions)*
   Install the [Firebase CLI](https://firebase.google.com/docs/cli) and verify your target project before deploying:
   ```bash
   firebase login
   firebase use --add   # Confirm your target Firebase project ID
   ```
   > **Note:** Deploying `firestore.rules` and `storage.rules` works on the **Spark** plan. Deploying Cloud Functions (`functions/`) requires the **Blaze** plan plus SMTP credentials configured via Firebase Functions config.

---

## How to Run the Application

### From Android Studio
1. Open the `AvenidoDentalClinic` directory in Android Studio and wait for Gradle Sync to complete.
2. Select an Android Emulator (API 24+, GPU hardware acceleration enabled for WebGL 3D) or a USB-connected physical Android device.
3. Click **Run (`app`)**.

### From the Command Line
```bash
# Build and install the debug APK onto a connected emulator or device
./gradlew installDebug --no-daemon

# Launch the main activity via ADB
adb shell am start -n com.example.avenidodentalclinic/.MainActivity
```

### Initial Account Bootstrap
* Public registration in the app (`RegisterScreen`) intentionally allows creating `RECEPTIONIST`, `STAFF`, or `DENTIST` accounts only.
* To grant `ADMIN` privileges to the clinic owner's account, create the user via Firebase Authentication / app registration and set `role: "ADMIN"` and `isActive: true` on their `users/{uid}` document in the Firebase Console.

---

## Security & Data Protection

* **No Client-Side API Secrets:** All third-party SMS API keys and unused HTTP client libraries (`retrofit`, `okhttp`, `axios`) have been removed from the Android APK and Cloud Functions.
* **Privilege Escalation Defenses:** Both `RolePermissions.kt` and `firestore.rules` block self-registration or client-side promotion to `ADMIN`.
* **Session Deactivation Enforcement:** Deactivated staff (`isActive == false`) are immediately signed out/redirected on session state updates and blocked server-side by `firestore.rules`.
* **Immutable Financial & Audit History:** `payments` and `activity_logs` are append-only (`allow update, delete: if false`), and invoices/treatment records with `amountPaid > 0` cannot be deleted.
* **Non-Destructive Dental Chart Evolution:** FDI updates use `SetOptions.mergeFields(...)` so historical Universal `1–32` `teeth` records remain intact for backward compatibility.

---

## Testing Instructions & Verified Results

### Run Local JVM Unit Tests & Debug Build
```bash
./gradlew assembleDebug testDebugUnitTest --no-daemon
```

### Run Android Instrumentation Tests (Requires Connected Emulator or Device)
```bash
./gradlew installDebug installDebugAndroidTest --no-daemon
adb shell am instrument -w \
  -e class com.example.avenidodentalclinic.DentalChart3dIntegrationTest \
  com.example.avenidodentalclinic.test/androidx.test.runner.AndroidJUnitRunner
```

### Latest Verified Test Results

| Test Suite | Scope | Verified Result |
|---|---|---|
| `DentalChartMapperTest` | Universal `1–32` ↔ FDI mapping, legacy preservation, Permanent/Mixed/Primary lists | **9 / 9 PASSED** |
| `ValidationUtilsTest` | Input validation, currency formatting, email/phone checks | **7 / 7 PASSED** |
| `RolePermissionsTest` | RBAC checks for `ADMIN`, `DENTIST`, `STAFF`, `RECEPTIONIST`, and deactivated users | **6 / 6 PASSED** |
| `DentalChart3dSerializerTest` | FDI-to-3D JSON payload serialization, clinical colors, badge priorities | **3 / 3 PASSED** |
| `ExampleUnitTest` | Baseline JVM test harness check | **1 / 1 PASSED** |
| `DentalChart3dIntegrationTest` | Offline Three.js WebView load, WebGL render, portrait posterior bounds (`18`, `28`, `36`, `48`), camera presets/controls, Permanent/Primary switch, 3D→2D handoff, 2D→3D sync, WebGL fallback (`Pixel_7a(AVD)`, Android 17 / API 37) | **2 / 2 PASSED** |

* **Debug Build (`./gradlew assembleDebug testDebugUnitTest --no-daemon`):** **BUILD SUCCESSFUL** (`26 / 26` JVM unit tests passing, `0` failures, `0` skipped).

---

## Known Limitations

1. **Appointment Management Not Yet Implemented:** Scheduling UI, calendar views, and appointment reminders are planned for a future release (only the Firestore rule placeholder exists today).
2. **Physical Hardware 3D Smoke Test Pending:** The `DentalChart3dIntegrationTest` WebGL suite was verified on `Pixel_7a(AVD)` (Android 17 emulator); physical touchscreen pinch-to-zoom ergonomics and real mobile GPU (Adreno/Mali) performance should still be tested on a physical Android phone.
3. **Procedural 3D Dental Geometry:** The offline Three.js viewer uses procedurally generated tooth crowns and arches for interactive clinical visualization rather than scanned anatomical STL/GLB meshes and should not be treated as a clinically certified anatomical model without review by a licensed dentist.
4. **Straight-On Posterior Label Density:** In straight-on `Front` 3D view, far-posterior molar labels (`16–18`, `26–28`, `36–38`, `46–48`) sit close together along the arch curvature; switching to `Upper Arch`, `Lower Arch`, or orbiting slightly separates them cleanly.
5. **Email Cloud Functions Require Blaze Plan:** `sendWelcomeEmail` and `sendPaymentEmail` in `functions/index.js` require deploying Cloud Functions (Firebase Blaze plan) and setting SMTP credentials before live emails are delivered.
6. **Security Rules Not Auto-Deployed:** Local `firestore.rules` and `storage.rules` must be reviewed and explicitly deployed by the project owner before taking effect in production.

---

## Future Improvements

* **Appointment Scheduling Module:** Calendar views, dentist slot allocation, appointment status workflows, and check-in queues.
* **PDF Export & Printing:** Exportable patient invoices, official receipts, clinical treatment summaries, and odontogram snapshots.
* **Enhanced 3D Label De-Confliction & Mixed Mode:** Smart posterior label collision avoidance in `Front` view and optional anatomical GLB mesh support.
* **Offline-First Caching Polish:** Explicit offline sync indicators and conflict resolution UX for low-connectivity clinics.
* **CI/CD Pipeline:** Automated GitHub Actions workflow running `./gradlew testDebugUnitTest` and lint checks on every pull request.

---

## Credits & License

### Credits
* Developed for **Avenido Dental Clinic** using Android Jetpack Compose, Material 3, Firebase, and Three.js (`v0.149.0`).

### License
* **No `LICENSE` file is currently included in this repository.** Unless a license is explicitly added by the repository owner, all rights remain reserved to the project owner.

---

<div align="center">

<sub>Avenido Dental Clinic Management System • Built with Kotlin, Jetpack Compose, Firebase & Offline Three.js</sub>

</div>
