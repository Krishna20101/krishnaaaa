import 'package:flutter/material.dart';
import 'package:google_mobile_ads/google_mobile_ads.dart';

import 'app_config.dart';
import 'browser_store.dart';

/// Neeche dikhne wala chhota banner ad.
/// Premium active hone par ad hide ho jata hai.
/// Test ID use hone par "Test Ad" likha aayega — ye normal hai.
class BannerAdWidget extends StatefulWidget {
  const BannerAdWidget({super.key, required this.adUnitId, this.store});

  final String adUnitId;
  final BrowserStore? store;

  @override
  State<BannerAdWidget> createState() => _BannerAdWidgetState();
}

class _BannerAdWidgetState extends State<BannerAdWidget> {
  BannerAd? _ad;
  bool _loaded = false;

  @override
  void initState() {
    super.initState();
    if (AppConfig.enableBannerAds) {
      _createAd();
    }
  }

  void _createAd() {
    final ad = BannerAd(
      adUnitId: widget.adUnitId,
      size: AdSize.banner,
      request: const AdRequest(),
      listener: BannerAdListener(
        onAdLoaded: (Ad ad) {
          if (!mounted) return;
          setState(() => _loaded = true);
        },
        onAdFailedToLoad: (Ad ad, LoadAdError error) {
          debugPrint('Banner ad failed to load: $error');
          ad.dispose();
          if (mounted) {
            setState(() {
              _loaded = false;
              _ad = null;
            });
          }
        },
      ),
    );
    _ad = ad;
    ad.load();
  }

  @override
  void dispose() {
    _ad?.dispose();
    super.dispose();
  }

  Widget _buildAd() {
    if (!_loaded || _ad == null) {
      return const SizedBox(height: 54);
    }
    return SizedBox(
      width: _ad!.size.width.toDouble(),
      height: _ad!.size.height.toDouble(),
      child: AdWidget(ad: _ad!),
    );
  }

  @override
  Widget build(BuildContext context) {
    final store = widget.store;
    if (store == null) {
      return _buildAd();
    }
    return ListenableBuilder(
      listenable: store,
      builder: (context, _) {
        if (!AppConfig.enableBannerAds || store.isPremium) {
          return const SizedBox(height: 54);
        }
        return _buildAd();
      },
    );
  }
}
