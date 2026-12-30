package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object DeveloperConstants {
  const val DEVELOPER_NAME_BN = "মোহাম্মদ তানভীর আহমেদ"
  const val DEVELOPER_NAME_EN = "Mohammad Tanvir Ahmed"
  const val DEVELOPER_ADMIN_EMAIL = "mimibd01862414612@gmail.com"
  const val FACEBOOK_URL = "https://www.facebook.com/share/1Ecf2F3oD1/"
  const val WHATSAPP_NUMBER = "01690150770"
  const val WHATSAPP_URL = "https://wa.me/8801690150770"
  const val DONATION_NUMBER = "01690150770"
  val APP_VERSION: String
    get() = com.example.BuildConfig.VERSION_NAME

  const val EMOTIONAL_MESSAGE_BN =
    "আসসালামু আলাইকুম প্রিয় ভাই ও বোনেরা!\n\n" +
      "আমি মোহাম্মদ তানভীর আহমেদ। প্রতিদিন একটু একটু করে সঞ্চয় করার স্বপ্নটা যেন সবার জন্য সহজ, সুন্দর ও আনন্দময় হয় — সেই ভাবনা থেকেই অনেক পরিশ্রম ও ভালোবাসা দিয়ে এই অ্যাপটি তৈরি করেছি।\n\n" +
      "এই অ্যাপটি ব্যবহার করে যদি আপনার সামান্যতমও উপকার হয়ে থাকে, তাহলে আপনার আন্তরিক দোয়া আমার সবচেয়ে বড় শক্তি। আর আপনি চাইলে নিচের বিকাশ/নগদ নম্বরে স্বেচ্ছায় সামান্য ডোনেশন করে আমার এই প্রচেষ্টাকে এগিয়ে নিতে সাহায্য করতে পারেন।\n\n" +
      "আপনার প্রতিটি সঞ্চয় সফল হোক, জীবন সুন্দর হোক — এই কামনাই করি। ❤️"

  const val EMOTIONAL_MESSAGE_EN =
    "Assalamu Alaikum! I'm Mohammad Tanvir Ahmed. I built this app with care and dedication to make daily saving simple, encouraging, and stress-free for everyone. If this app has helped you even a little, your prayers mean the world to me — and if you wish, a voluntary contribution via bKash/Nagad helps keep improving it with love. ❤️"

  val BANGLADESH_LOCATIONS =
    listOf(
      "Dhaka, Bangladesh",
      "Chattogram, Bangladesh",
      "Sylhet, Bangladesh",
      "Rajshahi, Bangladesh",
      "Khulna, Bangladesh",
      "Barishal, Bangladesh",
      "Rangpur, Bangladesh",
      "Mymensingh, Bangladesh",
      "Narayanganj, Bangladesh",
      "Gazipur, Bangladesh",
      "Cumilla, Bangladesh",
      "Cox's Bazar, Bangladesh",
      "Bogura, Bangladesh",
      "Jessore, Bangladesh",
      "Outside Bangladesh",
    )
}

@Keep
@IgnoreExtraProperties
data class UserAnalyticsDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val photoUrl: String = "",
  val photoBase64: String = "",
  val deviceModel: String = "",
  val manufacturer: String = "",
  val androidVersion: String = "",
  val locationLabel: String = "",
  val lastIpAddress: String = "",
  val selectedMethod: String = "challenge_365",
  val challengeTitle: String = "",
  val totalSaved: Long = 0L,
  val todaySaved: Long = 0L,
  val totalWithdrawn: Long = 0L,
  val netSaved: Long = 0L,
  val targetAmount: Long = 0L,
  val streakDays: Long = 0L,
  val openCount: Long = 1L,
  val notificationsSentCount: Long = 0L,
  @ServerTimestamp val lastNotificationSentAt: Timestamp? = null,
  val lastNotificationTitle: String = "",
  @ServerTimestamp val lastResponseAt: Timestamp? = null,
  val responseCount: Long = 0L,
  val responseStatus: String = "active",
  val appVersion: String = "1.0",
  val developerCongratsId: String = "",
  val developerCongratsMessage: String = "",
  @ServerTimestamp val developerCongratsAt: Timestamp? = null,
  val customNotifyId: String = "",
  val customNotifyTitle: String = "",
  val customNotifyMessage: String = "",
  @ServerTimestamp val customNotifyAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  @ServerTimestamp val lastOpenAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BroadcastDoc(
  @DocumentId val id: String = "",
  val message: String = "",
  val authorName: String = DeveloperConstants.DEVELOPER_NAME_BN,
  val latestVersionCode: Long = 0L,
  val latestVersionName: String = "",
  val updateDownloadUrl: String = "",
  val updateNotes: String = "",
  val githubRepo: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class AppUpdateInfo(
  val releaseKey: String,
  val versionName: String,
  val versionCode: Long = 0L,
  val downloadUrl: String,
  val releaseNotes: String,
  val source: String = "github",
)

data class DeveloperCongratsEvent(
  val id: String,
  val titleBn: String,
  val messageBn: String,
  val amountSaved: Int? = null,
  val milestoneTag: String? = null,
  val isLiveFromDeveloper: Boolean = false,
)

data class CustomDeveloperNotificationEvent(
  val id: String,
  val title: String,
  val message: String,
)
