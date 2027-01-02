import 'dart:ui' show Orientation;

import 'package:flutter/foundation.dart';
import 'package:google_mobile_ads/google_mobile_ads.dart';

import 'app_config.dart';

/// AdMob helper — Banner, Interstitial, Rewarded aur App Open formats.
///
/// Saare ad unit IDs [AppConfig] me hain. Abhi Google TEST IDs use hui hain
/// taaki app bina apne AdMob account ke run/test ho jaye. Release se pehle
/// apne real IDs lagana aur AndroidManifest me apna AdMob App ID dena hai.
class AdService {
  AdService._();

  static RewardedAd? _rewardedAd;
  static bool _rewardedLoading = false;

  static InterstitialAd? _interstitialAd;
  static bool _interstitialLoading = false;

  static AppOpenAd? _appOpenAd;
  static bool _appOpenLoading = false;

  static bool _initialized = false;

  static Future<void> initialize() async {
    if (_initialized) return;
    try {
      await MobileAds.instance.initialize();
      _initialized = true;
      preloadRewarded();
      preloadInterstitial();
      preloadAppOpen();
    } catch (e) {
      debugPrint('AdMob initialize failed: $e');
    }
  }

  // ---------------------------------------------------------- Rewarded
  static void preloadRewarded() {
    if (!AppConfig.enableRewardedAds) return;
    if (_rewardedAd != null || _rewardedLoading) return;
    _rewardedLoading = true;

    RewardedAd.load(
      adUnitId: AppConfig.rewardedAdUnitId,
      request: const AdRequest(),
      rewardedAdLoadCallback: RewardedAdLoadCallback(
        onAdLoaded: (RewardedAd ad) {
          _rewardedAd = ad;
          _rewardedLoading = false;
        },
        onAdFailedToLoad: (LoadAdError error) {
          _rewardedAd = null;
          _rewardedLoading = false;
          debugPrint('Rewarded ad failed to load: $error');
        },
      ),
    );
  }

  /// Rewarded ad dikhata hai. User poora ad dekh le to [onReward] call hota hai.
  /// Agar ad load nahi hai to pehle load karke next click par dikhayega.
  static Future<bool> showRewarded({
    required VoidCallback onReward,
  }) async {
    if (!AppConfig.enableRewardedAds) return false;

    final ad = _rewardedAd;
    if (ad == null) {
      preloadRewarded();
      return false;
    }

    _rewardedAd = null;
    var rewardGiven = false;

    ad.fullScreenContentCallback = FullScreenContentCallback<RewardedAd>(
      onAdDismissedFullScreenContent: (RewardedAd ad) {
        ad.dispose();
        preloadRewarded();
      },
      onAdFailedToShowFullScreenContent: (RewardedAd ad, AdError error) {
        ad.dispose();
        preloadRewarded();
        debugPrint('Rewarded ad failed to show: $error');
      },
    );

    await ad.show(
      onUserEarnedReward: (Ad ad, RewardItem reward) {
        if (!rewardGiven) {
          rewardGiven = true;
          onReward();
        }
      },
    );
    return true;
  }

  // ------------------------------------------------------- Interstitial
  static void preloadInterstitial() {
    if (!AppConfig.enableInterstitialAds) return;
    if (_interstitialAd != null || _interstitialLoading) return;
    _interstitialLoading = true;

    InterstitialAd.load(
      adUnitId: AppConfig.interstitialAdUnitId,
      request: const AdRequest(),
      adLoadCallback: InterstitialAdLoadCallback(
        onAdLoaded: (InterstitialAd ad) {
          _interstitialAd = ad;
          _interstitialLoading = false;
        },
        onAdFailedToLoad: (LoadAdError error) {
          _interstitialAd = null;
          _interstitialLoading = false;
          debugPrint('Interstitial ad failed to load: $error');
        },
      ),
    );
  }

  /// Interstitial dikhata hai. Ad band hone (ya load na hone) par [onClosed]
  /// call hota hai taaki caller apna kaam continue kar sake.
  /// Return true = ad show ho gaya, false = ad ready nahi tha.
  static Future<bool> showInterstitial({VoidCallback? onClosed}) async {
    var closedCalled = false;
    void finishOnce() {
      if (closedCalled) return;
      closedCalled = true;
      onClosed?.call();
    }

    if (!AppConfig.enableInterstitialAds) {
      finishOnce();
      return false;
    }

    final ad = _interstitialAd;
    if (ad == null) {
      preloadInterstitial();
      finishOnce();
      return false;
    }

    _interstitialAd = null;
    ad.fullScreenContentCallback = FullScreenContentCallback<InterstitialAd>(
      onAdDismissedFullScreenContent: (InterstitialAd ad) {
        ad.dispose();
        preloadInterstitial();
        finishOnce();
      },
      onAdFailedToShowFullScreenContent:
          (InterstitialAd ad, AdError error) {
        ad.dispose();
        preloadInterstitial();
        debugPrint('Interstitial ad failed to show: $error');
        finishOnce();
      },
    );

    await ad.show();
    return true;
  }

  // ---------------------------------------------------------- App Open
  static void preloadAppOpen() {
    if (!AppConfig.enableAppOpenAds) return;
    if (_appOpenAd != null || _appOpenLoading) return;
    _appOpenLoading = true;

    AppOpenAd.load(
      adUnitId: AppConfig.appOpenAdUnitId,
      orientation: Orientation.portrait,
      request: const AdRequest(),
      appOpenAdLoadCallback: AppOpenAdLoadCallback(
        onAdLoaded: (AppOpenAd ad) {
          _appOpenAd = ad;
          _appOpenLoading = false;
        },
        onAdFailedToLoad: (LoadAdError error) {
          _appOpenAd = null;
          _appOpenLoading = false;
          debugPrint('App open ad failed to load: $error');
        },
      ),
    );
  }

  /// Agar app-open ad ready hai to dikhata hai.
  /// Return true = ad show ho gaya.
  static Future<bool> showAppOpenIfReady() async {
    if (!AppConfig.enableAppOpenAds) return false;

    final ad = _appOpenAd;
    if (ad == null) {
      preloadAppOpen();
      return false;
    }

    _appOpenAd = null;
    ad.fullScreenContentCallback = FullScreenContentCallback<AppOpenAd>(
      onAdDismissedFullScreenContent: (AppOpenAd ad) {
        ad.dispose();
        preloadAppOpen();
      },
      onAdFailedToShowFullScreenContent: (AppOpenAd ad, AdError error) {
        ad.dispose();
        preloadAppOpen();
        debugPrint('App open ad failed to show: $error');
      },
    );

    await ad.show();
    return true;
  }
}
