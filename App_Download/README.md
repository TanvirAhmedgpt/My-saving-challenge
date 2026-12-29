📱 My Savings Challenge — GitHub থেকে APK বানানোর আপডেট গাইড
====================================================================

আপনি **GitHub-এ Push** করার পর যদি **Actions** ট্যাবে Fail আসে (বা পুরোনো `main.yml` চলে), তাহলে:
১. GitHub-এ আপনার রিপোজিটরি খুলে `.github/workflows/` ফোল্ডারে যান। যদি পুরোনো `main.yml` থাকে তবে সেটি মুছে দিন (অথবা নিচের কোড দিয়ে আপডেট করুন) এবং `build-apk.yml` ফাইলে নিচের কোডটি হুবহু বসিয়ে **Commit changes** দিন:

```yaml
name: Build My Savings Challenge APK

on:
  push:
  workflow_dispatch:

jobs:
  build-apk:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v5
      - uses: actions/setup-java@v5
        with:
          distribution: temurin
          java-version: '21'
      - uses: android-actions/setup-android@v4
      - name: Accept SDK Licenses & Prepare Keystore
        run: |
          yes | sdkmanager --licenses > /dev/null 2>&1 || true
          sdkmanager "platform-tools" "platforms;android-37" || true
          if [ ! -f debug.keystore ]; then
            if [ -f debug.keystore.base64 ]; then
              base64 -d debug.keystore.base64 > debug.keystore || rm -f debug.keystore
            fi
            if [ ! -s debug.keystore ]; then
              keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
            fi
          fi
      - uses: gradle/actions/setup-gradle@v5
        with:
          gradle-version: '9.3.1'
      - name: Build Debug APK
        run: gradle assembleDebug --no-daemon -Dorg.gradle.jvmargs="-Xmx3g -Dfile.encoding=UTF-8"
      - uses: actions/upload-artifact@v6
        with:
          name: MySavingsChallenge-APK
          path: app/build/outputs/apk/debug/app-debug.apk
          retention-days: 30
```

২. এরপর **Actions** ট্যাবে গিয়ে সবুজ ✅ চিহ্ন এলে **Artifacts → MySavingsChallenge-APK** থেকে APK ডাউনলোড করুন।
৩. আর যদি আবারও কোনো লাল ❌ আসে, তবে **Node.js 20 warning বক্সটি নয়**, বরং যে ধাপটিতে **লাল ❌** চিহ্ন আছে (যেমন `Build Debug APK`) সেটিতে ক্লিক করে ভেতরের শেষের লাল এরর লাইনটি কপি করে দিন।
