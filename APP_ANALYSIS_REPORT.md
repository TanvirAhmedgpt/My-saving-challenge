# My Savings Challenge — App Analysis & Architecture Report

**Developer:** মোহাম্মদ তানভীর আহমেদ (Mohammad Tanvir Ahmed)  
**Verified Admin Account:** `mimibd01862414612@gmail.com`  
**Firebase Project:** `gen-lang-client-0345807662`  
**Firestore Database:** `ai-studio-android-mysaving-548ed910-0e7d-4ebe-838b-634fd198c2ad`

---

## 1. Core Features Implemented
- **Daily Savings Assistant & 365-Day Challenge**: Interactive 1–365 box tracker (`৳66,795` max), smart daily suggestions, streak tracking, charts, badges, CSV export, JSON backup/restore, and 12-hour AM/PM reminders.
- **Role-Aware AI Companion (`AUTO` Smart Mode Default)**:
  - **Verified Developer (`mimibd01862414612@gmail.com`)**: Personal AI friend **"আমার সঞ্চয় বন্ধু"** calling him **"স্যার"**.
  - **All Regular Users**: AI Mentor **"মোহাম্মদ তানভীর আহমেদ"** with his verified avatar and transparent *"ডেভেলপার AI মেন্টর • Auto"* badge, guiding users in first person as the developer.
- **Live Developer Congratulations (ONLY for Regular Users)**:
  - Automatic animated celebration popup + local notification whenever a regular user saves money, completes a 365-day box, or hits a milestone (৳500, ৳1,000, ৳5,000, ৳10,000, 25%/50%/75%/100%).
  - **Share Achievement** button (`Intent.ACTION_SEND`) without leaking private balances.
  - **Real-Time Admin-Sent Live Congratulations**: Developer can tap **"লাইভ অভিনন্দন পাঠান"** on any user card in the Developer Dashboard to deliver an instant personalized congratulation popup + notification via Firestore.
- **Daily Income/Expense Tracker & Reports**: Income/expense logging, custom categories, monthly budgets & alerts, daily/monthly/yearly reports, PDF export, and AI financial analysis.
- **AI Savings Withdrawal Advisor**: 4-stage modal with zero-permission Bengali voice input (`RecognizerIntent`), real Gemini structured classification, and explicit confirmation screen.
- **Proactive Daily AI Companion**: Morning check-in, gentle unopened follow-ups (max 3/day, auto-stop on `onResume`), and weekly/monthly reviews.
- **Developer & Support Hub (`DeveloperAndSupportScreen`)**:
  - Exclusive home for **মোহাম্মদ তানভীর আহমেদ**'s profile photo, verified badge, and emotional Bengali donation message.
  - 1-tap Copy buttons for **bKash (`01690150770`)** and **Nagad (`01690150770`)**.
  - Direct **WhatsApp** (`https://wa.me/8801690150770`), **Facebook** (`https://www.facebook.com/share/1Ecf2F3oD1/`), and **Share App Invite** buttons.
  - **Developer Broadcast Card** (`appBroadcast/latest`) so the developer can push daily tips/greetings to all signed-in users.
  - **Live Multi-User Analytics Dashboard** (strictly restricted to verified admin): KPI totals (users, opens, net savings, top method), search & method filters, user avatars, device model + Android OS, approximate location, open count, selected method, saved/withdrawn/net/target, streak, and last seen timestamp.

---

## 2. Gaps Identified & Fixed During Audit
1. **Hardcoded Developer Photo on Regular User Surfaces** → Fixed! `tanvir_avatar.jpg` removed from `TanvirTopHeader`, `OnboardingScreen`, and `SettingsScreen` user profile card; replaced with `UserAvatarImage` supporting each user's own photo (`PickVisualMedia` Base64 JPEG or Google `photoUrl` via Coil) or gradient initials.
2. **Offline-First Compatibility With Cloud Sync** → Fixed! Google Sign-In enhances cloud analytics/sync/developer dashboard without locking out offline local Room DB users.
3. **Spoofing Protection for Developer Congratulations & Broadcast** → Fixed! Firestore rules strictly lock `developerCongratsId`, `developerCongratsMessage`, `developerCongratsAt`, and `/appBroadcast/*` writes to `isAdmin()` (`mimibd01862414612@gmail.com` with `email_verified == true` or `/admins/{uid}`).
4. **Bengali Name Consistency** → Verified zero `তানভির` typos; normalized to **`মোহাম্মদ তানভীর আহমেদ`**.
5. **Fallback Voice Consistency** → Fixed developer mentor persona fallbacks across auto-greeting, chat, and deposit reactions so regular users never receive developer-only `"স্যার"` prompts.

---

## 3. Extra Features Added Proactively
- **Live Developer-to-User Congratulation Sender** (1-tap Bengali presets + custom message directly from each user card).
- **Live Developer Broadcast Announcement Banner** on regular users' dashboard.
- **Milestone Share Card** inside the congratulation popup to help share achievements organically.
- **App Invite Share Button** inside the Developer & Support Hub.
- **Transparent Zero-Permission User Photo Picker** (`PickVisualMedia`) resized to 160×160 JPEG (`<= 100KB`).
- **Transparent District Location Picker** + optional user-consented `ACCESS_COARSE_LOCATION` auto-detect button.

---

## 4. Security & Google Play Policy Compliance
- No `signInAnonymously()` or `signInWithEmailAndPassword()` anywhere in codebase; uses **Jetpack Credential Manager** Google Sign-In.
- No broad storage/media permissions (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`).
- No silent background GPS tracking.
- Always uses named Firestore database (`R.string.firestore_database_id`), never parameterless `Firebase.firestore`.
- All interactive elements preserve `48.dp+` touch targets and meaningful `contentDescription` / `testTag` attributes.
