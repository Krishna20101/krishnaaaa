/// ============================================================
///  SAARE PERSONAL / PRODUCTION DETAILS — EK HI JAGAH
/// ============================================================
///
/// Release se pehle sirf isi file ko edit karna hai zyadatar cheezon ke liye:
/// app naam, package, version display, support/privacy links, referral
/// domain, reels URL, AdMob IDs, rewards rates, premium product IDs aur
/// Firebase placeholder values.
///
/// Dhyaan do — Android platform ke 2 hisse yahan se auto nahi badalte:
///   1) Package/applicationId: android/app/build.gradle.kts
///   2) AdMob App ID: android/app/src/main/AndroidManifest.xml
/// Ye dono bhi neeche wali values se match karke rakhna.
///
/// Abhi AdMob IDs Google ke official TEST IDs hain taaki app bina apne
/// account ke run/test ho jaye. Play Store release se pehle apne real
/// IDs lagana zaroori hai.
///
class AppConfig {
  AppConfig._();

  // ----------------------------------------------------------
  // Identity (placeholder — apna naam/package yahan badlo)
  // ----------------------------------------------------------
  static const String appName = 'Example Browser';
  static const String applicationId = 'com.example.example_browser';
  static const String appVersion = '0.1.0';
  static const String deepLinkScheme = 'examplebrowser';
  static const String inviteCodePrefix = 'EXA';

  static const String playStoreAppUrl =
      'https://play.google.com/store/apps/details?id=com.example.example_browser';

  // ----------------------------------------------------------
  // Links / support
  // ----------------------------------------------------------
  static const String supportEmail = 'support@example.com';
  static const String privacyPolicyUrl =
      'https://your-project.web.app/privacy-policy';
  static const String termsUrl = 'https://your-project.web.app/terms';

  /// Referral/invite links ka base. Example:
  /// https://your-project.web.app/r/EXA123456
  static const String referralBaseUrl = 'https://your-project.web.app/r';

  /// Reels tab ke andar khulne wala page.
  static const String reelsUrl = 'https://www.instagram.com/reels/';
  static const String homeUrl = 'https://www.google.com';

  // Browser user-agents (Desktop mode toggle ke liye)
  static const String mobileUserAgent =
      'Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 '
      '(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36';
  static const String desktopUserAgent =
      'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 '
      '(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36';

  // ----------------------------------------------------------
  // AdMob (abhi TEST IDs — release par real IDs lagao)
  // ----------------------------------------------------------
  static const String admobAppId = 'ca-app-pub-3940256099942544~1458002511';
  static const String bannerAdUnitId =
      'ca-app-pub-3940256099942544/6300978111';
  static const String interstitialAdUnitId =
      'ca-app-pub-3940256099942544/1033173712';
  static const String rewardedAdUnitId =
      'ca-app-pub-3940256099942544/5224354917';
  static const String appOpenAdUnitId =
      'ca-app-pub-3940256099942544/9257395921';
  static const String nativeAdUnitId =
      'ca-app-pub-3940256099942544/2247696110';

  static const bool enableBannerAds = true;
  static const bool enableInterstitialAds = true;
  static const bool enableRewardedAds = true;
  static const bool enableAppOpenAds = true;

  /// Har kitne browser-opens ke baad interstitial dikhana hai (0 = band).
  static const int interstitialEveryBrowserOpens = 3;

  /// App background me itni der rahe tabhi app-open ad dikhao.
  static const int appOpenMinBackgroundSeconds = 10;

  // ----------------------------------------------------------
  // Rewards economy (coins) — rates yahan se badlo
  // ----------------------------------------------------------
  static const int coinsPerRupee = 100;
  static const int minWithdrawCoins = 100;
  static const int rewardedAdCoins = 10;
  static const int dailyBonusCoins = 10;
  static const int inviteRewardCoins = 25;

  // ----------------------------------------------------------
  // Premium / Play Billing
  // ----------------------------------------------------------
  /// Play Console me products banane ke baad true karo aur neeche
  /// apne product IDs lagao. Tab tak Premium screen "not configured"
  /// state me rahegi (app crash nahi hoga).
  static const bool premiumPurchasesEnabled = false;
  static const String premiumMonthlyProductId = 'example_premium_monthly';
  static const String premiumLifetimeProductId = 'example_premium_lifetime';

  // ----------------------------------------------------------
  // Firebase (placeholder) — login/data sync baad me lagana hai
  // ----------------------------------------------------------
  /// Firebase baad me connect karne ke liye values isi ek jagah rakho.
  /// `flutterfire configure` chalane par jo values milti hain yahan daal
  /// dena, phir firebase_core/auth/firestore dependencies aur init code
  /// lagana hoga. Abhi app bina Firebase ke poora chalta hai (local data).
  static const bool firebaseEnabled = false;
  static const String firebaseApiKey = 'REPLACE_WITH_YOUR_FIREBASE_API_KEY';
  static const String firebaseAppId = 'REPLACE_WITH_YOUR_FIREBASE_APP_ID';
  static const String firebaseMessagingSenderId =
      'REPLACE_WITH_YOUR_MESSAGING_SENDER_ID';
  static const String firebaseProjectId = 'your-project-id';
  static const String firebaseStorageBucket = 'your-project-id.appspot.com';
  static const String firebaseDatabaseUrl =
      'https://your-project-id-default-rtdb.firebaseio.com';
  static const String firebaseIosBundleId = 'com.example.example_browser';
}
