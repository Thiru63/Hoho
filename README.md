# Tenant Manager

Tenant Manager is an Android application for tenants living in PG, hostel, or shared-home properties managed by HoHo. It provides a tenant-side dashboard for rent and utility dues, maintenance complaints, move-out notice requests, onboarding applications, and profile management.

The app uses Kotlin and Jetpack Compose for the UI and Firebase Authentication and Cloud Firestore for identity and real-time data.

## Project Description

HoHo Tenant centralizes everyday tenant activities in one resident portal:

- Helps tenants track and record rent and utility dues.
- Gives tenants a clear channel to report and follow maintenance issues.
- Streamlines tenancy onboarding and move-out notice requests.
- Keeps profile, property, room, complaint, payment, and notice information in real time.
- Gives each signed-in tenant access to their own profile and records.

The primary objective is to replace scattered calls and manual messages with a simple, consistent, mobile-first experience for tenants and property or hostel managers.

## Features

- Google sign-in with Firebase Authentication
- Tenant profile and property details
- Rent, electricity, water, maintenance, mess, and other dues
- Payment status, payment method, transaction reference, and receipt generation
- Maintenance complaints with categories, priorities, follow-ups, and ticket status
- Notice-period requests with planned move-out dates and checkout checklists
- Onboarding applications for room selection, ID details, emergency contacts, and house rules
- Real-time Firestore updates and tenant-specific data isolation
- Responsive Compose UI for phones and larger screens

## Key Features

| Area | Available functionality |
| --- | --- |
| Dashboard | Property summary, rent overview, due counts, recent complaints, notices, and onboarding status |
| Dues | Add, filter, update, pay, and track dues with payment receipts |
| Complaints | Raise categorized complaints, set priority, track status, and add follow-ups |
| Notice Period | Submit a move-out notice, track checkout, complete the clearance checklist, or withdraw |
| Onboarding | Submit and manage a room application with personal, ID, emergency, meal, and house-rule details |
| Profile | View and update tenant, room, rent, deposit, and move-in information |

## Live Demo and Screenshots

- **Live web demo:** Not applicable. This repository is a native Android application.
- **Android APK:** No publicly released APK is currently included in this repository.
- **Screenshots:** Add app captures to `docs/screenshots/` and reference them here after signing in to a Firebase-configured build.

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- AndroidX Lifecycle and ViewModel
- Kotlin Coroutines and Flow
- Firebase Authentication
- Cloud Firestore
- Android Credential Manager
- Google Sign-In
- Gradle Kotlin DSL
- JUnit, Espresso, and Robolectric

## Project Requirements

- Android Studio with SDK 36
- Android SDK 24 or newer on the device or emulator
- JDK 17 or compatible JDK supported by Android Studio
- A Firebase project with Authentication and Cloud Firestore enabled
- A registered Android app in Firebase

## Firebase Setup

1. Create or open a Firebase project.
2. Register the Android application with the package name:

   ```text
   com.aistudio.hohotenant.xqvrmk
   ```

3. Download `google-services.json` and place it in `app/google-services.json`.
4. Enable **Authentication > Sign-in method > Google**.
5. Add the Android app SHA-1 fingerprint in Firebase Project Settings.
6. Enable the same Cloud Firestore database configured in `app/src/main/res/values/firebase_applet_config.xml`.
7. Review and deploy `firestore.rules` for the intended tenant access policy.

Google sign-in reads `default_web_client_id` generated from the Firebase configuration, so `google-services.json` is required for authentication to work.

## Build and Run

1. Clone the repository.

   ```bash
   git clone https://github.com/Thiru63/Hoho.git
   cd Hoho
   ```

2. Add `app/google-services.json`.
3. Open the project in Android Studio.
4. Allow Gradle to sync the project.
5. Select an emulator or Android device running API 24 or newer.
6. Run the `app` configuration.

To build from Android Studio's Gradle integration:

```bash
./gradlew assembleDebug
```

If a Gradle wrapper is not available in the local checkout, open the project in Android Studio and generate or sync the wrapper before using command-line Gradle.

The debug APK is generated under:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Firestore Data

The app stores tenant data in tenant-specific user documents and subcollections:

```text
users/{userId}
users/{userId}/dues/{dueId}
users/{userId}/complaints/{complaintId}
users/{userId}/notice_requests/{noticeId}
users/{userId}/onboarding_applications/{applicationId}
```

The repository and entity structure is documented in `firebase-blueprint.json`.

## Project Structure

```text
app/src/main/java/com/example/
├── auth/                 Google and Firebase authentication
├── data/                 Models, repository, and Firestore error handling
├── ui/
│   ├── screens/          Dashboard and feature screens
│   ├── theme/            Compose theme and styling
│   └── TenantViewModel.kt
└── MainActivity.kt       App entry point and navigation
```

## Testing

Run unit tests:

```bash
./gradlew test
```

Run instrumentation tests on a connected device or emulator:

```bash
./gradlew connectedAndroidTest
```
