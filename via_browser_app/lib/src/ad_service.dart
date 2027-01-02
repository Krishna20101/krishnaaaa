import 'package:flutter/foundation.dart';
import 'package:google_mobile_ads/google_mobile_ads.dart';

import 'app_config.dart';

/// AdMob helper.
///
/// Abhi TEST ad unit IDs use ho rahi hain taaki app bina apne AdMob account
/// ke bhi run ho jaye. Release se pehle [AppConfig] me apne real IDs lagana
/// aur AndroidManifest me apna AdMob App ID dena zaroori hai.
class AdService {
  AdService._();

  static RewardedAd? _rewardedAd;
  static bool _rewardedLoading = false;
  static bool _initialized = false;

  static Future<void> initialize() async {
    if (_initialized) return;
    try {
      await MobileAds.instance.initialize();
      _initialized = true;
    } catch (e) {
      debugPrint('AdMob initialize failed: $e');
    }
  }

  static void preloadRewarded() {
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
}
