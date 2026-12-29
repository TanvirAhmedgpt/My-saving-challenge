📱 My Savings Challenge — GitHub থেকে APK বানানোর সহজ গাইড
==============================================================

ধাপ ১: AI Studio থেকে GitHub-এ Push করার পর আপনার GitHub ওয়েবসাইটে রিপোজিটরিটি খুলুন।
ধাপ ২: উপরের **Actions** ট্যাবে ক্লিক করুন।
- যদি সেখানে **"Build My Savings Challenge APK"** দেখতে পান, তাহলে সেটিতে ক্লিক করুন → ৩ মিনিট পর **Artifacts → MySavingsChallenge-APK** থেকে সরাসরি APK ডাউনলোড করুন।
- আর যদি **Actions** ট্যাবে কিছুই না থাকে (কারণ AI Studio অনেক সময় নিরাপত্তা নীতিতে `.github` ফোল্ডার Push করে না), তাহলে **Actions → set up a workflow yourself** (বা **New workflow**) ক্লিক করে নিচের পুরো অংশটুকু পেস্ট করে **Commit changes** দিন:

```yaml
name: Build My Savings Challenge APK

on:
  push:
  workflow_dispatch:

jobs:
  build-apk:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
      - uses: android-actions/setup-android@v3
      - name: Build Debug APK
        run: |
          if [ ! -f debug.keystore ] && [ -f debug.keystore.base64 ]; then
            base64 -d debug.keystore.base64 > debug.keystore
          fi
          chmod +x gradlew
          ./gradlew assembleDebug --no-daemon
      - uses: actions/upload-artifact@v4
        with:
          name: MySavingsChallenge-APK
          path: app/build/outputs/apk/debug/app-debug.apk
```

ধাপ ৩: Commit করার পর **Actions** ট্যাবে যান → বিল্ড সবুজ (✅) হলে নিচে **Artifacts** থেকে **`MySavingsChallenge-APK`** ডাউনলোড করে আনজিপ করলেই আসল `.apk` পাবেন!
