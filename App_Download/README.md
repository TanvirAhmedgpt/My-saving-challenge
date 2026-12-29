📱 My Savings Challenge — GitHub থেকে APK বানানোর আপডেট গাইড
====================================================================

১. AI Studio থেকে **Push to GitHub** দিন—কোড এখন `google-services.json` ছাড়াই গিটহাবে নির্বিঘ্নে APK বিল্ড হবে!
২. গিটহাবে **Actions** ট্যাবে সবুজ ✅ চিহ্ন এলে **Artifacts → MySavingsChallenge-APK** থেকে APK ডাউনলোড করে ইনস্টল করুন।
৩. ইনস্টল করে অ্যাপ খুললেই প্রথমে **নোটিফিকেশন Allow** পারমিশন চাইবে।
৪. **গুরুত্বপূর্ণ (Google লগইন ও ক্লাউড ডাটাবেজ চালু রাখতে):**
   AI Studio নিরাপত্তার কারণে `app/google-services.json` ফাইলটি গিটহাবে Push না-ও করতে পারে। তাই GitHub থেকে বানানো APK-তে **Google Sign-In + Firebase ডাটাবেজ + AI** পুরোপুরি চালু রাখতে চাইলে:
   - AI Studio-র ফাইল তালিকা থেকে `app/google-services.json` ফাইলটি ডাউনলোড করে আপনার GitHub রিপোজিটরির `app/` ফোল্ডারে আপলোড করুন **অথবা**
   - GitHub Repo → **Settings → Secrets and variables → Actions → New repository secret** এ `GOOGLE_SERVICES_JSON` নামে ওই ফাইলের কনটেন্ট সেভ করে **Actions** আবার রান করুন।
