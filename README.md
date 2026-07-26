<div align="center">

# 🎓 CampusBuzz

> Native Android app for managing and discovering college events — with role-based access, RSVP with QR pass generation, and a clean service-layer architecture.

![Android](https://img.shields.io/badge/Android-API_23+-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-8-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Material Design](https://img.shields.io/badge/Material_Design_3-757575?style=for-the-badge&logo=materialdesign&logoColor=white)
![Gradle](https://img.shields.io/badge/Gradle-8.x-02303A?style=for-the-badge&logo=gradle&logoColor=white)
![SDK](https://img.shields.io/badge/Target_SDK-34_(Android_14)-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)

</div>

---

## 🛠️ Tech Stack

| Category | Technology | Purpose |
|:---|:---|:---|
| **Platform** | Android (API 23–34) | Native mobile app targeting Android 6.0+ |
| **Language** | Java 8 | Core application logic with desugaring support |
| **UI Framework** | Material Design 3 | Modern components — CardView, TextInputLayout, Snackbar, FAB |
| **Image Loading** | Glide 4.16 | Async image loading with disk/memory caching |
| **QR Generation** | ZXing (Embedded) 4.3 | QR code generation for RSVP passes |
| **Storage** | SharedPreferences + JSON | Offline-first local persistence layer |
| **Build System** | Gradle (AGP 8.x) | Android build toolchain with ViewBinding |
| **Cloud-Ready** | Firestore Rules | Pre-authored security rules for Firebase migration |

---

## 📑 Table of Contents

- [Project Overview](#-project-overview)
- [Key Features](#-key-features)
- [Architecture](#-architecture)
- [Setup Guide](#-setup-guide)
- [Screens & Activities](#-screens--activities)
- [Role-Based Access Control](#-role-based-access-control)
- [Future Improvements](#-future-improvements)
- [License](#-license)

---

## 📖 Project Overview

College students often miss events because there's no centralized platform to discover what's happening on campus. Organizers rely on scattered WhatsApp groups and notice boards, making event promotion, attendance tracking, and pass generation manual and unreliable.

**CampusBuzz** solves this with a native Android app that gives students a single feed to discover and RSVP to events (with auto-generated QR passes), while organizers get a dashboard to create, manage, and track attendance — all backed by a clean service-layer architecture with offline-first local storage and pre-authored Firestore rules for seamless cloud migration.

---

## ✨ Key Features

- **Role-Based Access Control** — Separate Student and Organizer dashboards with enforced permission boundaries at UI and service layers.
- **Event Discovery Feed** — Students browse all upcoming events with category-color-coded cards, sorted with upcoming events first.
- **Event Creation** — Organizers create events with title, description, venue, category, date/time picker, capacity limit, and poster image.
- **RSVP with Capacity Enforcement** — Students RSVP to events; the system automatically prevents overbooking when capacity is reached.
- **QR Pass Generation** — On successful RSVP, a unique QR code pass is generated using ZXing and displayed in an AlertDialog.
- **Event Deletion** — Organizers long-press their events to soft-delete them with confirmation dialog.
- **Live Observer Pattern** — Push-style event updates across all active screens via a static listener pattern that mirrors real-time database behavior.
- **Offline-First Storage** — All data persisted locally via SharedPreferences + JSON serialization; zero network dependency.
- **Splash Router** — `MainActivity` evaluates auth state on launch and instantly routes to the correct role-based dashboard.
- **Material Design 3** — Consistent theming with MaterialButton, TextInputLayout, Snackbar, CardView, and ExtendedFloatingActionButton.
- **Seed Data** — First-run seed with 2 demo accounts and 4 sample events for instant exploration.
- **Firebase-Ready** — Pre-authored `firestore.rules` included for drop-in cloud migration.

---

## 🏗️ Architecture

### 7.1 System Architecture

CampusBuzz follows a **layered service architecture** that cleanly separates UI from business logic and persistence. Activities handle views and user interaction only. The service layer (`AuthService`, `EventService`) encapsulates all business rules. `LocalStore` acts as the single source of truth, persisting data as JSON in SharedPreferences.

```mermaid
graph TD
    subgraph "UI Layer"
        LOGIN["LoginActivity"]
        SIGNUP["SignupActivity"]
        STUDENT["StudentHomeActivity"]
        ORGANIZER["OrganizerDashboardActivity"]
        CREATE["CreateEventActivity"]
        DETAIL["EventDetailActivity"]
    end

    subgraph "Service Layer"
        AUTH["AuthService"]
        EVENT["EventService"]
    end

    subgraph "Persistence Layer"
        STORE["LocalStore<br/>SharedPreferences + JSON"]
    end

    subgraph "Data Models"
        USER["UserModel"]
        EVENTM["EventModel"]
    end

    LOGIN --> AUTH
    SIGNUP --> AUTH
    STUDENT --> EVENT
    ORGANIZER --> EVENT
    CREATE --> EVENT
    DETAIL --> EVENT
    DETAIL --> AUTH

    AUTH --> STORE
    EVENT --> STORE

    STORE --> USER
    STORE --> EVENTM
```

### 7.2 User Journey

```mermaid
flowchart TD
    A["App Launch"] --> B{"Session Exists?"}
    B -->|No| C["Login Screen"]
    B -->|Yes| D{"User Role?"}
    C --> E["Sign Up<br/>Select Role"]
    C --> F["Sign In"]
    E --> D
    F --> D
    D -->|Student| G["Student Home<br/>Event Feed"]
    D -->|Organizer| H["Organizer Dashboard<br/>My Events"]
    G --> I["Tap Event Card"]
    I --> J["Event Detail"]
    J --> K["RSVP Now"]
    K --> L["QR Pass Generated"]
    H --> M["Create Event (FAB)"]
    M --> N["Fill Form + Poster"]
    N --> H
    H --> O["Long-Press Event"]
    O --> P["Delete with Confirmation"]
```

### 7.3 Data Flow — RSVP Pipeline

```mermaid
flowchart TD
    A["Student taps RSVP Now"] --> B["EventDetailActivity.toggleRsvp()"]
    B --> C["EventService.rsvp()"]
    C --> D["LocalStore.rsvp()"]
    D --> E{"Capacity Check"}
    E -->|Full| F["Return false<br/>Show 'Event Full'"]
    E -->|Available| G["Append RSVP Record<br/>Increment rsvpCount"]
    G --> H["EventService.publishChanges()"]
    H --> I["Notify All Listeners"]
    I --> J["RecyclerView Updates"]
    G --> K["Show QR Dialog<br/>ZXing Encode"]
```

### 7.4 ER Diagram

```mermaid
erDiagram
    USER {
        string uid PK
        string email UK
        string displayName
        string photoUrl
        string role
        long createdAt
        string password
    }

    EVENT {
        string id PK
        string title
        string description
        string posterUrl
        string category
        string venue
        long date
        int capacity
        int rsvpCount
        string organizerId FK
        string organizerName
        boolean isActive
    }

    RSVP {
        string userId FK
        string userName
        string userEmail
        long rsvpAt
    }

    USER ||--o{ EVENT : "organizes"
    USER ||--o{ RSVP : "registers"
    EVENT ||--o{ RSVP : "has"
```

### 7.5 Component Interaction

```mermaid
graph LR
    subgraph Activities
        SA["StudentHomeActivity"]
        OA["OrganizerDashboardActivity"]
        EA["EventDetailActivity"]
        CA["CreateEventActivity"]
    end

    subgraph Services
        AS["AuthService"]
        ES["EventService"]
    end

    subgraph Persistence
        LS["LocalStore"]
    end

    subgraph Listeners
        ALL["ALL_EVENT_LISTENERS"]
        ORG["ORGANIZER_EVENT_LISTENERS"]
    end

    SA -->|listenAllEvents| ES
    OA -->|listenOrganizerEvents| ES
    EA -->|rsvp / cancelRsvp| ES
    CA -->|createEvent| ES

    ES -->|publishChanges| ALL
    ES -->|publishChanges| ORG

    ALL -->|onEvents| SA
    ORG -->|onEvents| OA

    ES --> LS
    AS --> LS
```

---

## ⚙️ Setup Guide

### 8.1 Prerequisites

| Software | Version | Required |
|:---|:---|:---|
| Android Studio | Hedgehog (2023.1.1)+ | ✅ |
| JDK | 17 (bundled with AS) | ✅ |
| Android SDK | API 34 platform | ✅ |
| Emulator / Device | API 23+ | ✅ |

### 8.2 Project Structure

```text
campuss_buzz_android/
├── app/
│   ├── build.gradle                        # Dependencies, SDK config, ViewBinding
│   └── src/main/
│       ├── AndroidManifest.xml             # Activities, permissions
│       ├── java/com/campusbuzz/app/
│       │   ├── CampusBuzzApp.java          # Application class (global context)
│       │   ├── MainActivity.java           # Splash / auth router
│       │   ├── model/
│       │   │   ├── UserModel.java          # User data class
│       │   │   └── EventModel.java         # Event data class
│       │   ├── service/
│       │   │   ├── AuthService.java        # Sign-up, sign-in, sign-out
│       │   │   ├── EventService.java       # CRUD + RSVP + live listeners
│       │   │   └── LocalStore.java         # SharedPreferences JSON persistence
│       │   ├── ui/
│       │   │   ├── auth/                   # Login + Signup screens
│       │   │   ├── student/                # Student event feed
│       │   │   ├── organizer/              # Dashboard + Create Event + Delete
│       │   │   ├── events/                 # Event detail + RSVP
│       │   │   └── adapter/                # RecyclerView event card adapter
│       │   └── util/
│       │       └── CategoryColors.java     # Category → color mapping
│       └── res/                            # Layouts, drawables, values
├── firestore.rules                         # Cloud security rules (Firebase-ready)
├── build.gradle                            # Root Gradle config
└── settings.gradle                         # Module includes
```

### 8.3 Environment Variables

> **No API keys or `.env` files required.** All data is stored locally via `LocalStore`. The app runs fully offline out of the box.

### 8.4 Installation Guide

```bash
# 1. Clone the repository
git clone https://github.com/your-username/campusbuzz-android.git
cd campusbuzz-android

# 2. Open in Android Studio
#    File → Open → select the project directory

# 3. Sync Gradle
#    Click "Sync Now" when prompted (or run):
./gradlew build

# 4. Run on emulator or device
#    Click ▶ Run (Shift+F10), or via CLI:
./gradlew installDebug
adb shell am start -n com.campusbuzz.app/.MainActivity
```

### 8.5 Five-Minute Quick Start

1. Clone the repo and open in Android Studio
2. Let Gradle sync (ensure API 34 SDK is installed)
3. Click ▶ Run on an emulator (API 23+) or physical device
4. App launches → redirects to **Login** screen
5. Tap **"Create an account"** → enter name, email, password, select **Student** or **Organizer**
6. Explore: Students see the event feed with 4 seed events; Organizers see their dashboard
7. RSVP to an event as a Student → get your QR pass 🎉

**Pre-seeded demo accounts:**

| Role | Email | Password |
|:---|:---|:---|
| Student | `student@campusbuzz.app` | `password123` |
| Organizer | `organizer@campusbuzz.app` | `password123` |

---

## 📱 Screens & Activities

| Activity | Role | Description |
|:---|:---|:---|
| `MainActivity` | Both | Splash / auth router — evaluates session and routes to correct dashboard |
| `LoginActivity` | Both | Email + password sign-in form with validation |
| `SignupActivity` | Both | Registration with name, email, password, and role toggle |
| `StudentHomeActivity` | Student | Full event feed with category-color-coded cards |
| `OrganizerDashboardActivity` | Organizer | Organizer's own events list with FAB to create, long-press to delete |
| `CreateEventActivity` | Organizer | Event form — title, description, venue, category, date/time, capacity, poster |
| `EventDetailActivity` | Both | Full event details; RSVP button for students, RSVP list for organizers |

---

## 🔐 Role-Based Access Control

### Permission Matrix

| Action | Student | Organizer |
|:---|:---:|:---:|
| View all events | ✅ | ✅ |
| RSVP to events | ✅ | ❌ |
| Generate QR pass | ✅ | ❌ |
| Create events | ❌ | ✅ |
| Delete own events | ❌ | ✅ |
| View RSVP list | ❌ | ✅ |

### Enforcement Layers

1. **Signup** — Role stored in `UserModel.role` (`"student"` / `"organizer"`)
2. **Router** — `MainActivity` checks `isOrganizer()` / `isStudent()` and launches the correct Activity
3. **Activity Guards** — `EventDetailActivity` shows/hides RSVP bar based on `currentUser.isStudent()`
4. **Service Guards** — `createEvent()` and `deleteEvent()` only reachable from organizer flow
5. **Firestore Rules** — Pre-authored cloud rules mirror the same RBAC for Firebase migration

### Event Categories

| Category | Theme Color |
|:---|:---|
| Tech | Indigo / Blue |
| Music | Purple |
| Sports | Green |
| Art | Orange |
| Food | Amber |
| Academic | Teal |
| Social | Pink |
| Other | Grey |

---

## 🚀 Future Improvements

- **Firebase Migration** — Swap `LocalStore` with Firestore + Firebase Authentication for cloud-synced data
- **Google Sign-In** — `signInWithGoogle()` stub is already present in `AuthService`
- **Push Notifications** — FCM for event reminders and RSVP confirmations
- **Search & Filters** — Category chips and keyword search in the student feed
- **Attendee List** — Organizers view full registered attendee list per event
- **QR Scanner** — Let organizers scan student QR passes at the venue for check-in
- **Profile Screen** — Edit display name, profile photo, and account settings
- **Recurring Events** — Weekly / monthly event templates for regular campus activities
- **Dark Mode** — System-level dark theme support via Material Design 3
- **Testing** — Espresso UI tests + JUnit service-layer unit tests
- **Play Store Release** — ProGuard configuration, release signing, and store listing

---

## 📄 License

This project is open source and available under the **MIT License**.

---

<div align="center">

**Built with ❤️ using Native Android, Java, Material Design 3, and ZXing**

</div>
