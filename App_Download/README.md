📱 My Savings Challenge — GitHub থেকে APK বানানোর আপডেট গাইড
====================================================================

আপনি **GitHub-এ Push** করার পর যদি **Actions** ট্যাবে Fail আসে, তাহলে `.github/workflows/build-apk.yml` ফাইলে নিচের কোডটি থাকা নিশ্চিত করুন:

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
      - name: Prepare Android 37 SDK & Keystore
        run: |
          yes | sdkmanager --licenses > /dev/null 2>&1 || true
          sdkmanager "platform-tools" "platforms;android-37.0" || sdkmanager "platform-tools" "platforms;android-37" || true
          yes | sdkmanager --licenses > /dev/null 2>&1 || true
          if [ -n "${ANDROID_HOME:-}" ] && [ -d "$ANDROID_HOME/platforms" ]; then
            if [ -d "$ANDROID_HOME/platforms/android-37.0" ] && [ ! -e "$ANDROID_HOME/platforms/android-37" ]; then
              ln -s android-37.0 "$ANDROID_HOME/platforms/android-37"
            elif [ -d "$ANDROID_HOME/platforms/android-37" ] && [ ! -e "$ANDROID_HOME/platforms/android-37.0" ]; then
              ln -s android-37 "$ANDROID_HOME/platforms/android-37.0"
            fi
          fi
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
        shell: bash
        run: |
          set -o pipefail
          gradle assembleDebug --no-daemon --stacktrace -Dorg.gradle.jvmargs="-Xmx3g -Dfile.encoding=UTF-8" 2>&1 | tee build.log || {
            ERR=$(grep -E "FAILURE:|What went wrong:|Execution failed|Could not|Exception:|error:" build.log | head -n 8 | tr '\n' ' ')
            echo "::error title=Gradle Build Error::${ERR:-Build failed. Open Build Debug APK step log for details.}"
            exit 1
          }
      - uses: actions/upload-artifact@v6
        with:
          name: MySavingsChallenge-APK
          path: app/build/outputs/apk/debug/app-debug.apk
          retention-days: 30
```

এরপর **Actions** ট্যাবে গিয়ে সবুজ ✅ চিহ্ন এলে **Artifacts → MySavingsChallenge-APK** থেকে APK ডাউনলোড করুন।
আর যদি আবারও কোনো লাল ❌ আসে, তবে **Annotations** বক্সেই এখন আসল এররের কারণ লেখা দেখাবে—ওই লেখাটি কপি করে আমাকে দিলেই এক সেকেন্ডে ঠিক করে দেব!
