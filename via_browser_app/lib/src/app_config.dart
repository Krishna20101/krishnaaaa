/// Production me apni details yahan replace karna.
///
/// NOTE:
/// - Neeche diye gaye AdMob IDs Google ke official TEST IDs hain.
///   Test IDs se build/run hoga, lekin Play Store release se pehle
///   apne AdMob App ID aur Ad Unit IDs lagana zaroori hai.
/// - [applicationId] ko bhi release se pehle apne unique package name se
///   badal dena (jaise com.aapka-naam.via_browser). Ek baar Play Store par
///   publish ho gaya to package name change nahi hota.
class AppConfig {
  AppConfig._();

  static const String appName = 'Via Browser';

  /// TODO(release): Apna unique package/application ID yahan aur
  /// android/app/build.gradle.kts me set karo.
  static const String applicationId = 'com.example.via_browser';

  /// TODO(release): apna AdMob App ID (ca-app-pub-xxxx~yyyy)
  static const String admobAppId = 'ca-app-pub-3940256099942544~1458002511';

  /// TODO(release): apne Banner ad unit ka ID.
  static const String bannerAdUnitId =
      'ca-app-pub-3940256099942544/6300978111';

  /// TODO(release): apne Rewarded ad unit ka ID.
  static const String rewardedAdUnitId =
      'ca-app-pub-3940256099942544/5224354917';

  /// TODO(release): apne Interstitial ad unit ka ID.
  static const String interstitialAdUnitId =
      'ca-app-pub-3940256099942544/1033173712';

  /// Referral/invite links ke liye apna Firebase Hosting domain.
  /// Example: https://your-project.web.app/r/INVITECODE
  static const String referralBaseUrl = 'https://your-project.web.app/r';

  /// Reels page ke liye URL. Baad me apni khud ki reels web page ka URL
  /// lag sakta hai, ya koi reels website.
  static const String reelsUrl = 'https://www.instagram.com/reels/';

  /// TODO(release): Play Store ko privacy policy URL chahiye hota hai.
  static const String privacyPolicyUrl =
      'https://your-project.web.app/privacy-policy';

  static const String supportEmail = 'support@example.com';
  static const String homeUrl = 'https://www.google.com';
}
