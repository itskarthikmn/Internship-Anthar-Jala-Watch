# Anthar-Jala Watch 🌍💧
### Community Groundwater Monitoring System

Anthar-Jala Watch is an Android app where people share the depth and yield of their borewells. Before paying to drill, anyone can check how deep their neighbours had to go. The shared data also shows which areas are under water stress.

---

## 📱 Features

- 🔎 **Check Before You Drill:** average depth, depth range and yield of the wells within 2, 5, 10 or 25 km of you.
- 💧 **Add a borewell:** checked entries, with GPS or typed coordinates.
- 📶 **Works without signal:** saved wells stay readable, and new ones upload the next time the app is open with internet.
- 📍 **Water Map:** every well, coloured by depth, with filters.
- 🔥 **Heat Map:** weighted by depth, so deeper wells look hotter.
- 📊 **Analytics:** totals, village comparison and export to a spreadsheet (CSV).
- 🔔 **Water Alerts:** wells deeper than 300 ft, deepest first.
- 📘 **Recharge Guide:** simple ways to refill groundwater.

### Water status

| Borewell depth | Status |
| --- | --- |
| Below 200 ft | 🟢 Safe |
| 200–300 ft | 🟡 Moderate |
| Above 300 ft | 🔴 Critical |

This is a simple guide based only on depth. Entries come from the community and are not checked, so get a groundwater survey before drilling.

---

## 🏗 Tech stack

Kotlin, Jetpack Compose (Material 3), Firebase Realtime Database, Google Maps SDK, Android Maps Utils and Play Services Location.

```
app/src/main/java/com/example/antharjala/
├── MainActivity.kt               Navigation
└── ui/theme/screens/
    ├── BorewellLogic.kt          Status, form checks, nearby search, CSV (unit tested)
    ├── BorewellRepository.kt     Firebase reads and writes
    ├── LocationHelper.kt         Permission and GPS
    ├── CommonUi.kt               Shared layout and cards
    └── *Screen.kt                One file per screen
database.rules.json               Firebase security rules
```

---

## ▶️ Run the app

You need Android Studio and a Google Maps API key.

1. Clone the project and open it in Android Studio.
2. Add your key to `local.properties` in the project folder. Git ignores this file.
   ```
   MAPS_API_KEY=your_key_here
   ```
3. Press **Run**.

In the [Google Cloud Console](https://console.cloud.google.com/apis/credentials), restrict the key to **Android apps** (package `com.example.antharjala` plus the SHA-1 of each signing key) and to **Maps SDK for Android**.

### Your own Firebase project

1. Create a project in the [Firebase Console](https://console.firebase.google.com/) on the free Spark plan and enable **Realtime Database**.
2. Replace `app/google-services.json`, and the database address in `BorewellRepository.kt`.
3. Paste `database.rules.json` into **Realtime Database → Rules** and publish. Anyone can read wells and add new ones. Nobody can change or delete them through the app.

### Tests

```
./gradlew testDebugUnitTest
```

To try the app without touching live data, start a local database, load the rules into it, and install a build that uses it:

```
npx firebase-tools@14 emulators:start --only database --project demo-antharjala
curl -X PUT -H "Authorization: Bearer owner" --data-binary @database.rules.json "http://127.0.0.1:9000/.settings/rules.json?ns=anthar-jala-watch-7c616-default-rtdb"
./gradlew installDebug -PuseFirebaseEmulator=true
```

---

## 🚀 Release for free

### 1. Create a signing key (once)

In Android Studio choose **Build → Generate Signed App Bundle or APK → APK → Create new**. Then add `keystore.properties` to the project folder. Git ignores this file too.

```
storeFile=release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Back up the key file and passwords. Without them you cannot update the app on people's phones. Add this key's SHA-1 to your Maps key restrictions, or the maps will be blank.

### 2. Build

Raise `versionCode` in `app/build.gradle.kts` for every release, then:

```
./gradlew assembleRelease
```

The app is at `app/build/outputs/apk/release/app-release.apk`.

### 3. Share it

- **GitHub Releases:** attach the APK to a release and share the link.
- **Firebase App Distribution:** invite testers by email.

Google Play charges a one-time registration fee.
