# 🎓 CampusBuzz — Campus Event Management App

A native **Android** application for managing and discovering college events, featuring role-based access control (Student / Organizer), real-time event listings, RSVP with QR pass generation, and a clean service-layer architecture backed by local persistent storage.

---

## 🚀 Features

- **Role-Based Access Control**: Student vs. Organizer with separate dashboards and permissions
- **Event Discovery**: Students browse all upcoming events with category-color-coded cards
- **Event Creation**: Organizers create events with title, description, venue, category, date/time, capacity, and poster image
- **RSVP System**: Students RSVP to events; capacity enforcement prevents overbooking
- **QR Pass Generation**: On successful RSVP, a unique QR code pass is generated (ZXing)
- **Event Deletion**: Organizers long-press their events to delete them with confirmation
- **Offline-Ready Storage**: All data persisted locally via `LocalStore` (SharedPreferences + JSON)
- **Splash Router**: `MainActivity` evaluates auth state and routes to the correct dashboard instantly
- **Material Design 3**: Consistent theming with `MaterialButton`, `TextInputLayout`, `Snackbar`, `CardView`, and `ExtendedFloatingActionButton`

---

## 📁 Project Structure

```
campuss_buzz_android/
├── app/
│   ├── build.gradle              # App-level dependencies & SDK config
│   └── src/main/
│       ├── AndroidManifest.xml   # Activities, permissions declaration
│       ├── java/com/campusbuzz/app/
│       │   ├── CampusBuzzApp.java           # Application class (global context)
│       │   ├── MainActivity.java            # Splash / Router activity
│       │   ├── model/
│       │   │   ├── UserModel.java           # User data class (uid, email, role, ...)
│       │   │   └── EventModel.java          # Event data class (title, date, capacity, ...)
│       │   ├── service/
│       │   │   ├── AuthService.java         # Sign-up, sign-in, sign-out, error mapping
│       │   │   ├── EventService.java        # CRUD + RSVP + live-listener pattern
│       │   │   └── LocalStore.java          # Persistence layer (SharedPreferences / JSON)
│       │   ├── ui/
│       │   │   ├── auth/
│       │   │   │   ├── LoginActivity.java   # Email/password login screen
│       │   │   │   └── SignupActivity.java  # Registration with role selection
│       │   │   ├── student/
│       │   │   │   └── StudentHomeActivity.java         # Student event feed
│       │   │   ├── organizer/
│       │   │   │   ├── OrganizerDashboardActivity.java  # Organizer event list
│       │   │   │   ├── CreateEventActivity.java         # New-event form
│       │   │   │   └── OrganizerItemTouchListener.java  # Long-press delete gesture
│       │   │   ├── events/
│       │   │   │   └── EventDetailActivity.java         # Full event details + RSVP
│       │   │   └── adapter/
│       │   │       └── EventAdapter.java   # RecyclerView adapter for event cards
│       │   └── util/
│       │       └── CategoryColors.java     # Maps category names → theme colors
│       └── res/
│           ├── layout/           # XML layouts for each Activity
│           ├── drawable/         # Vector icons, background shapes, app logo
│           └── values/           # Colors, strings, themes, dimensions
├── firestore.rules               # Firestore security rules (for cloud migration)
├── build.gradle                  # Root-level Gradle config
├── settings.gradle               # Module includes
└── gradle.properties             # Gradle daemon / JVM settings
```

---

## 🏗️ Architecture Design

### Layered Service Architecture

CampusBuzz follows a clean **layered architecture** that separates UI concerns from business logic and persistence:

```
┌──────────────────────────────────┐
│        UI Layer (Activities)     │  ← Only handles views + user interaction
├──────────────────────────────────┤
│       Service Layer              │  ← All business rules live here
│  AuthService  │  EventService    │
├──────────────────────────────────┤
│      Persistence Layer           │  ← Single source of truth
│          LocalStore.java         │
├──────────────────────────────────┤
│      Data Models                 │
│  UserModel    │  EventModel      │
└──────────────────────────────────┘
```

### Why This Architecture?

| Concern | Decision | Reason |
|---|---|---|
| **No ViewModel/LiveData** | Activities hold service references directly | Keeps complexity minimal for a single-module app without Hilt/DI |
| **LocalStore singleton** | Shared instance across services | Single source of truth; no sync conflicts between `AuthService` and `EventService` |
| **Callback interface** | `AuthService.Callback<T>` generic | Unified async contract without RxJava or Coroutines |
| **Live listener pattern** | `EventService.Registration` + static listener lists | Push-style updates when any service mutates events; mirrors a real-time database feel |
| **Firestore rules shipped** | `firestore.rules` at project root | Drop-in when migrating to Firebase without rewriting security logic |

---

## 🗄️ Data Models

### UserModel

```java
{
  uid:         String,    // Unique user ID (UUID)
  email:       String,    // Unique, used for login
  displayName: String,    // Full name shown in UI
  photoUrl:    String,    // Optional profile picture URL
  role:        String,    // "student" | "organizer"
  createdAt:   Date       // Account creation timestamp
}
```

**Helper methods:**
- `isOrganizer()` — `role.equals("organizer")`
- `isStudent()` — `role.equals("student")`
- `getFirstName()` — splits `displayName` for personalized greetings

### EventModel

```java
{
  id:            String,  // UUID generated on creation
  title:         String,
  description:   String,
  posterUrl:     String,  // Local URI or remote URL
  category:      String,  // Tech | Music | Sports | Art | Food | Academic | Social | Other
  venue:         String,
  date:          Date,    // Event date + time
  capacity:      int,     // 0 = unlimited
  rsvpCount:     int,     // Live attendee count
  organizerId:   String,  // Reference to UserModel.uid
  organizerName: String
}
```

**Helper methods:**
- `isUpcoming()` — `date.after(new Date())`
- `isFull()` — `capacity > 0 && rsvpCount >= capacity`
- `toMap()` — Serializes to `Map<String, Object>` for persistence

---

## 🔐 Role-Based Access Control

### Role Permissions Matrix

| Action | Student | Organizer |
|--------|:-------:|:---------:|
| View all events | ✅ | ✅ |
| RSVP to events  | ✅ | ❌ |
| Generate QR pass | ✅ | ❌ |
| Create events   | ❌ | ✅ |
| Delete own events | ❌ | ✅ |
| View RSVP list  | ❌ | ✅ |

### How It's Enforced

1. **Signup**: Users select their role (`student` / `organizer`) during registration — stored in `UserModel.role`.
2. **Routing** (`MainActivity`): On launch, `authService.getCurrentUser()` fetches the persisted user; `isOrganizer()` / `isStudent()` determines which Activity to open.
3. **Activity-level guards**: `EventDetailActivity` checks `currentUser.isStudent()` to show/hide the RSVP bottom bar. Organizer UI shows delete gesture; student UI does not.
4. **Service-level enforcement**: `EventService.createEvent()` and `deleteEvent()` are only reachable from `OrganizerDashboardActivity` and `CreateEventActivity`, which are only navigated to from the organizer flow.

### Firestore Security Rules (Cloud-Ready)

The included `firestore.rules` file mirrors this RBAC in the cloud:

```
/users/{userId}     — read/write: own document only
/events/{eventId}   — read: any authenticated user
                    — create: organizer role only
                    — update/delete: organizer who owns the event
/events/{id}/rsvps  — read: event owner OR own RSVP doc
                    — create/delete: own RSVP doc only
```

---

## 🔄 Data Flow

### User Authentication

```
User taps "Login"
   ↓
LoginActivity validates input
   ↓
AuthService.signInWithEmail(email, password, callback)
   ↓
LocalStore.signIn() — validates credentials against persisted store
   ↓
Callback.onResult(UserModel) / onError(message)
   ↓
MainActivity routes to StudentHomeActivity or OrganizerDashboardActivity
```

### Event RSVP Flow

```
Student taps "RSVP Now"
   ↓
EventDetailActivity.toggleRsvp()
   ↓
EventService.rsvp(eventId, userId, name, email, callback)
   ↓
LocalStore.rsvp() — checks capacity, appends RSVP record
   ↓
EventService.publishChanges() — notifies all registered EventListCallbacks
   ↓
UI refreshes attendee count + button state
   ↓
EventDetailActivity.showQrDialog() — encodes QR and displays AlertDialog
```

### Live Event Updates (Observer Pattern)

```
EventService holds static lists of EventListCallback / OrganizerEventsListener
   ↓
Any mutation (create / delete / rsvp / updatePosterUrl) calls publishChanges()
   ↓
publishChanges() iterates all listeners and pushes fresh data
   ↓
RecyclerView adapter updates via adapter.setEvents(events)
```

---

## 📱 Screens & Activities

| Activity | Role | Description |
|---|---|---|
| `MainActivity` | Both | Splash / auth router; no visible UI |
| `LoginActivity` | Both | Email + password sign-in form |
| `SignupActivity` | Both | Registration with name, email, password, role toggle |
| `StudentHomeActivity` | Student | Full event list with search/filter; tap to view details |
| `OrganizerDashboardActivity` | Organizer | Organizer's own events list; FAB to create; long-press to delete |
| `CreateEventActivity` | Organizer | Form: title, description, venue, category, date/time picker, capacity, poster picker |
| `EventDetailActivity` | Both | Full event details; RSVP button for students; RSVP list for organizers |

---

## 🛠️ Tech Stack & Libraries

| Library | Version | Purpose |
|---|---|---|
| `androidx.appcompat` | 1.6.1 | AppCompat base activities |
| `com.google.android.material` | 1.11.0 | Material Design 3 components |
| `androidx.constraintlayout` | 2.1.4 | Flexible XML layouts |
| `androidx.recyclerview` | 1.3.1 | Event list rendering |
| `androidx.cardview` | 1.0.0 | Event cards |
| `androidx.swiperefreshlayout` | 1.1.0 | Pull-to-refresh gesture |
| `androidx.multidex` | 2.0.1 | DEX limit handling |
| `com.github.bumptech.glide` | 4.16.0 | Async image loading & caching |
| `com.journeyapps:zxing-android-embedded` | 4.3.0 | QR code generation |
| `de.hdodenhof:circleimageview` | 3.1.0 | Circular profile images |
| `com.android.tools:desugar_jdk_libs` | 2.0.4 | Java 8+ API desugaring (minSdk 23) |

**Build Config:**
- `compileSdk` / `targetSdk`: **34** (Android 14)
- `minSdk`: **23** (Android 6.0 Marshmallow)
- `versionCode`: 1 / `versionName`: 1.0.0
- Language: **Java** (source/target Java 8)
- Build feature: **ViewBinding** enabled

---

## ⚙️ Permissions

| Permission | Reason |
|---|---|
| `INTERNET` | Future network requests / Firebase integration |
| `READ_EXTERNAL_STORAGE` (maxSdk 32) | Gallery access on Android ≤ 12 |
| `READ_MEDIA_IMAGES` | Gallery access on Android 13+ |
| `CAMERA` | Future camera-based poster capture |

---

## 🚀 Setup & Running

### Prerequisites

- **Android Studio Hedgehog** (2023.1.1) or newer
- **JDK 17** (bundled with Android Studio)
- **Android SDK** with API 34 platform installed
- An **Android emulator** (API 23+) or a physical device with USB debugging enabled

### Steps

```bash
# 1. Clone the repository
git clone https://github.com/your-username/campusbuzz-android.git
cd campusbuzz-android

# 2. Open in Android Studio
#    File → Open → select the campuss_buzz_android/ directory

# 3. Sync Gradle
#    Android Studio will prompt to sync; click "Sync Now"
#    Or: ./gradlew build

# 4. Run on emulator or device
#    Click the ▶ Run button (Shift+F10)
#    Or via CLI:
./gradlew installDebug
adb shell am start -n com.campusbuzz.app/.MainActivity
```

> **Note**: No API keys or `.env` files are required for the local build. All data is stored locally via `LocalStore`.

### First-Run Experience

1. App launches → `MainActivity` checks for a persisted session
2. No session found → redirects to **Login**
3. Tap **"Create an account"** on Login screen → **Signup**
4. Fill in name, email, password, and select role (**Student** or **Organizer**)
5. Tap **Create Account** → routed to the appropriate dashboard

---

## 🏃 Demo Accounts (First-Run Seed)

Since there is no backend seed script, create accounts manually in the app:

| Role | Suggested email | Password |
|------|----------------|----------|
| Organizer | `organizer@campus.com` | `pass1234` |
| Student | `student@campus.com` | `pass1234` |

> Multiple accounts can coexist on the same device. Sign out and sign in with a different account to switch roles.

---

## 📊 Event Categories & Colors

The `CategoryColors` utility maps category names to distinct theme colors:

| Category | Color |
|----------|-------|
| Tech | Indigo / Blue |
| Music | Purple |
| Sports | Green |
| Art | Orange |
| Food | Amber |
| Academic | Teal |
| Social | Pink |
| Other | Grey |

Each event card and detail screen renders a color gradient derived from the event's category when no poster image is provided.

---

## 🔧 Common Issues & Solutions

### Gradle sync fails
```
Cause: SDK not installed or Gradle version mismatch
Fix:   File → Settings → SDK Manager → Install Android 14 (API 34)
       Check build.gradle classpath version matches your Android Studio Gradle plugin
```

### `adb: command not found` (CLI runs)
```
Fix: Add Android SDK platform-tools to PATH
     Windows: set PATH=%PATH%;C:\Users\<you>\AppData\Local\Android\Sdk\platform-tools
```

### App crashes on launch (NullPointerException in LocalStore)
```
Cause: CampusBuzzApp context not initialized before services
Fix:   Ensure `android:name=".CampusBuzzApp"` is present in AndroidManifest.xml <application> tag
```

### Images not loading from gallery
```
Cause: Missing READ_MEDIA_IMAGES permission on Android 13+
Fix:   Permission is declared in AndroidManifest.xml; ensure device grants it at runtime
```

### Port 5037 already in use (ADB daemon)
```bash
adb kill-server
adb start-server
```

---

## 🗺️ Architecture Decision Records (ADRs)

### Why LocalStore instead of a live Firebase backend?

| | Local (Current) | Firebase (Target) |
|---|---|---|
| **Setup** | Zero config, no keys needed | Firebase project + `google-services.json` |
| **Data persistence** | SharedPreferences / JSON, device-local | Firestore, cloud-synced |
| **Realtime** | Simulated via listener pattern | Native `addSnapshotListener` |
| **Auth** | Custom credential store | Firebase Authentication SDK |
| **Offline** | Always offline | Firestore offline cache |

`firestore.rules` has been authored and included so the cloud migration is a drop-in — replace `LocalStore` calls in services with Firestore SDK calls.

### Why Native Android (Java) over Flutter?

- **Lower overhead** for a single-platform deployment
- **Material Design 3** available natively without third-party packages
- **ViewBinding** eliminates `findViewById` boilerplate with type safety
- **ZXing** QR integration is straightforward in native Java

### Why No ViewModel / LiveData?

- For a two-screen, two-role app this complexity is premature
- Services expose a lightweight `Registration` listener pattern that mimics LiveData's observe/remove lifecycle without jetpack dependency overhead
- Straightforward to migrate to ViewModel + StateFlow if the app grows

---

## 🔮 Future Improvements

- [ ] **Firebase Migration**: Swap `LocalStore` with Firestore + Firebase Auth
- [ ] **Google Sign-In**: `signInWithGoogle()` stub is already present in `AuthService`
- [ ] **Push Notifications**: FCM for event reminders and RSVP confirmations
- [ ] **Search & Filters**: Category chips and keyword search in `StudentHomeActivity`
- [ ] **Attendee List**: Organizers view registered attendees per event
- [ ] **QR Scanner**: Let organizers scan student QR passes at the venue
- [ ] **Profile Screen**: Edit display name and profile photo
- [ ] **Recurring Events**: Weekly / monthly event templates
- [ ] **Dark Mode**: System-level dark theme support
- [ ] **Testing**: Espresso UI tests + JUnit service-layer tests
- [ ] **Play Store**: ProGuard configuration and release signing

---

## 📄 License

This project is open source and available under the **MIT License**.

---

## 🙋 Support

For issues or questions, open a GitHub issue or review the inline code comments — each Activity, Service, and utility class is documented at the class and method level.
