📱 My Savings Challenge — APK ডাউনলোড গাইড
==========================================

কেন AI Studio-র সোর্স ZIP ডাউনলোড করলে .apk ফাইল দেখা যায় না?
-------------------------------------------------------------
Google AI Studio-র "Download / Export as ZIP" শুধুমাত্র সোর্স কোড এক্সপোর্ট করে — প্ল্যাটফর্ম নিজেই বড় বাইনারি `.apk` ফাইল ZIP থেকে অটোমেটিক ফিল্টার করে বাদ দিয়ে দেয় (যদিও এই সার্ভারের `App_Download/MySavingsChallenge-latest.apk` ও `.build-outputs/app-debug.apk`-এ ফাইলটি তৈরি আছে)।

ফোনে/পিসিতে আসল .apk পাওয়ার ৩টি বাস্তব উপায়:
-------------------------------------------
১. **AI Studio মেনু থেকে (সবচেয়ে সহজ):**
   AI Studio-র উপরে ডানদিকে **Settings (⚙️)** আইকনে চাপ দিন → **Generate APK / AAB** থেকে সরাসরি APK ডাউনলোড করুন।

২. **GitHub অটো বিল্ড (Android Studio ছাড়াই):**
   কোডের ভেতর `.github/workflows/build-apk.yml` যুক্ত করে দেওয়া হয়েছে।
   AI Studio থেকে প্রজেক্টটি **GitHub-এ Push** করলে GitHub নিজেই ৩ মিনিটে অ্যাপটি বিল্ড করে **Actions → Artifacts → MySavingsChallenge-APK** নামে সরাসরি ডাউনলোড লিংক দেবে।

৩. **ZIP আনজিপ করে নিজের পিসিতে:**
   আনজিপ করা ফোল্ডারে টার্মিনাল খুলে নিচের কমান্ড দিন:
   ./gradlew assembleDebug
   তখন APK তৈরি হবে: `app/build/outputs/apk/debug/app-debug.apk`
