📱 My Savings Challenge — GitHub থেকে APK বানানোর আপডেট গাইড
====================================================================

আপনি **GitHub-এ Push** করার পর যদি **Actions** ট্যাবে Fail আসে (বা workflow না দেখা যায়), তাহলে:
১. GitHub-এ আপনার রিপোজিটরি খুলে **Actions** ট্যাবে যান।
২. `.github/workflows/build-apk.yml` ফাইলটিতে ক্লিক করে Edit (পেনসিল আইকন) করুন (অথবা **New workflow → set up a workflow yourself**) এবং নিচের কোডটি হুবহু বসিয়ে **Commit changes** দিন:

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
      - name: Prepare SDK & Keystore
        run: |
          yes | sdkmanager --licenses >/dev/null 2>&1 || true
          if [ ! -f debug.keystore ]; then
            if [ -f debug.keystore.base64 ]; then
              base64 -d debug.keystore.base64 > debug.keystore
            else
              keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
            fi
          fi
      - uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '9.3.1'
      - name: Build Debug APK
        run: gradle assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx3g -Dfile.encoding=UTF-8"
      - uses: actions/upload-artifact@v4
        with:
          name: MySavingsChallenge-APK
          path: app/build/outputs/apk/debug/app-debug.apk
```

৩. যদি তারপরেও কোনো লাল ❌ আসে, তাহলে ওই লাল ধাপটিতে ক্লিক করে শেষের এরর লাইনটি কপি করে আমাকে দিলে এক সেকেন্ডে ঠিক করে দেব!
