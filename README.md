# OptOutNow 🛡️

**Automatically remove your information from 600+ data broker sites.**

A free, zero-ad Android app built with Jetpack Compose, Firebase, and WorkManager.

---

## Architecture Overview

```
OptOutNow/
├── app/                          ← Android app (Kotlin + Compose)
│   └── src/main/
│       ├── java/com/optoutnow/
│       │   ├── MainActivity.kt
│       │   ├── OptOutNowApp.kt
│       │   ├── data/
│       │   │   ├── model/        ← Data classes + Room entities
│       │   │   └── repository/   ← Room DB, DAOs, DataStore
│       │   ├── di/               ← Hilt dependency injection
│       │   ├── ui/
│       │   │   ├── screens/      ← All Compose screens + ViewModels
│       │   │   └── theme/        ← Material You theme
│       │   └── util/             ← WorkManager, BootReceiver
│       ├── assets/
│       │   └── brokers.json      ← 646 broker records
│       └── res/
├── functions/                    ← Firebase Cloud Functions (TypeScript)
│   ├── src/index.ts              ← processOptOuts + scheduled refresh
│   └── brokers.json              ← Same broker list for server use
├── firebase.json
└── firestore.rules
```

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| UI | Jetpack Compose + Material 3 (Material You) |
| DI | Hilt |
| Local DB | Room |
| Preferences | DataStore |
| Background | WorkManager |
| Backend | Firebase Cloud Functions (TypeScript) |
| Audit log | Firestore |
| Email | Nodemailer (Gmail) |

---

## Setup Guide

### Step 1 — Prerequisites

- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17
- Node.js 20+
- Firebase CLI: `npm install -g firebase-tools`
- A Google account

---

### Step 2 — Create Firebase Project

1. Go to https://console.firebase.google.com
2. Click **Add project** → name it `OptOutNow`
3. Disable Google Analytics (optional for this app)
4. In the project, click **Add app** → choose **Android**
5. Package name: `com.optoutnow`
6. Download `google-services.json`
7. Place `google-services.json` in `app/` directory

Enable these Firebase services in the console:
- **Cloud Functions** (requires Blaze pay-as-you-go plan — typical usage will cost ~$0)
- **Firestore** (for opt-out audit logs)
- **Authentication** → Enable Anonymous auth (optional, for future user management)

---

### Step 3 — Set Up Email for Opt-Out Submissions

The Cloud Function sends opt-out emails on behalf of users. You need a Gmail account:

1. Create a Gmail account dedicated to this (e.g., `optoutnow.optout@gmail.com`)
2. Enable 2FA on the account
3. Generate an **App Password**: Google Account → Security → App Passwords
4. Set Firebase environment variables:

```bash
firebase functions:config:set email.user="optoutnow.optout@gmail.com"
firebase functions:config:set email.pass="YOUR_16_CHAR_APP_PASSWORD"
```

---

### Step 4 — Deploy Firebase Functions

```bash
cd functions
npm install
cd ..
firebase login
firebase use --add   # select your project
firebase deploy --only functions,firestore
```

---

### Step 5 — Open in Android Studio

1. Open Android Studio
2. File → Open → select the `OptOutNow/` folder
3. Wait for Gradle sync to complete
4. Ensure `app/google-services.json` is in place
5. Run on emulator or device (API 26+)

---

### Step 6 — Rename the App (if not using "OptOutNow")

Find and replace the following across the project:
- `OptOutNow` → Your app name
- `com.optoutnow` → Your package name (e.g., `com.yourname.appname`)
- Update `app_name` in `res/values/strings.xml`
- Update applicationId in `app/build.gradle.kts`

---

### Step 7 — Prepare for Google Play

**Required before submission:**

1. **App signing key**
   ```bash
   keytool -genkey -v -keystore optoutnow.jks -keyalg RSA -keysize 2048 -validity 10000 -alias optoutnow
   ```
   Add to `app/build.gradle.kts` under `signingConfigs`.

2. **Build release APK / AAB**
   - Build → Generate Signed Bundle/APK → Android App Bundle
   - Use the keystore from above

3. **Privacy Policy** (required by Google Play)
   - Create a privacy policy explaining what data you collect and why
   - Host it at a URL (GitHub Pages works fine)
   - Update the URL in `SettingsScreen.kt`

4. **App icon**
   - Replace mipmap icons in `res/mipmap-*/` with your actual icon
   - Use Android Studio's Image Asset Studio: right-click `res` → New → Image Asset

5. **Google Play Console**
   - Sign up at https://play.google.com/console ($25 one-time fee)
   - Create app → Upload AAB → Fill in store listing
   - Set content rating (this app: Everyone)
   - Submit for review (typically 1-3 days)

---

## Broker Processing Logic

Your 646 brokers are categorized into 4 tiers:

| Tier | Count | Method |
|------|-------|--------|
| `url_and_email` | 372 | Try URL first, then email |
| `email_only` | 217 | Send opt-out email |
| `url_only` | 45 | Submit to opt-out URL |
| `manual` | 12 | Flagged for user attention |

The Cloud Function processes them in batches of 50 in parallel to stay within the 9-minute timeout.

---

## Do Not Call Registry

The app links users to https://www.donotcall.gov/ directly. Per FTC guidelines, users must register themselves — the app cannot do this automatically on their behalf. The app deep-links to the registration page and tracks whether the user has registered.

---

## 90-Day Refresh

WorkManager schedules a periodic job every 90 days that:
1. Re-runs the Firebase Function with the stored user profile
2. Updates local opt-out status records
3. Re-attempts any previously failed submissions

This is the "zero maintenance" feature — set it up once and it keeps running.

---

## Privacy & Security Notes

- User name and phone are stored only in Android DataStore (encrypted shared preferences)
- Phone numbers are never logged raw — only a one-way hash is stored in Firestore for audit purposes
- All network traffic uses HTTPS (enforced via `network_security_config.xml`)
- The app has no analytics, no ads, and no third-party SDKs beyond Firebase

---

## Known Limitations

- Some data broker opt-out pages use CAPTCHAs or require photo ID — these 12 "manual" entries are flagged in the app
- Email opt-outs depend on brokers honoring CCPA/state privacy law requests (they're legally required to, but response times vary)
- URL-based opt-outs submit a GET request which may not always trigger the full opt-out — many brokers require a form POST or email confirmation

---

## Cost Estimate (Firebase Blaze)

For 1,000 users running 646 opt-outs each:
- Cloud Functions invocations: ~1,000/month → **free** (2M free/month)
- Outbound emails via Gmail SMTP: **free**
- Firestore writes: ~1,000/month → **free** (20K free/day)
- **Estimated monthly cost: $0–2**

---

## License

MIT License. Free to use, modify, and distribute.
