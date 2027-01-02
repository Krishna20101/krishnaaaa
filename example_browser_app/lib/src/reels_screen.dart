import 'package:flutter/material.dart';
import 'package:flutter_inappwebview/flutter_inappwebview.dart';

import 'app_config.dart';
import 'banner_ad_widget.dart';
import 'browser_store.dart';

/// Reels page: configured reels URL ko app ke andar WebView me kholta hai.
/// Baad me yahan apni khud ki reels website/feed ka URL lag sakta hai.
class ReelsScreen extends StatefulWidget {
  const ReelsScreen({super.key, required this.store, required this.onOpenRewards});

  final BrowserStore store;
  final VoidCallback onOpenRewards;

  @override
  State<ReelsScreen> createState() => _ReelsScreenState();
}

class _ReelsScreenState extends State<ReelsScreen> {
  bool _activated = false;
  bool _hasError = false;
  int _reloadToken = 0;
  int _progress = 0;

  @override
  Widget build(BuildContext context) {
    if (!_activated) {
      // Pehli baar Reels tab khulte hi load hoga — app start par
      // background me data waste nahi hoga.
      return Center(
        child: FilledButton.icon(
          onPressed: () => setState(() => _activated = true),
          icon: const Icon(Icons.play_circle),
          label: const Text('Reels kholo'),
        ),
      );
    }

    return Column(
      children: <Widget>[
        Material(
          color: Theme.of(context).colorScheme.surface,
          child: Padding(
            padding: const EdgeInsets.fromLTRB(16, 10, 8, 10),
            child: Row(
              children: <Widget>[
                const Icon(Icons.play_circle_fill, color: Colors.orange),
                const SizedBox(width: 8),
                const Expanded(
                  child: Text(
                    'Reels',
                    style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700),
                  ),
                ),
                TextButton.icon(
                  onPressed: widget.onOpenRewards,
                  icon: const Icon(Icons.stars),
                  label: const Text('Coins'),
                ),
                IconButton(
                  tooltip: 'Reload',
                  icon: const Icon(Icons.refresh),
                  onPressed: () {
                    setState(() {
                      _hasError = false;
                      _progress = 0;
                      _reloadToken++;
                    });
                  },
                ),
              ],
            ),
          ),
        ),
        if (_progress < 100)
          LinearProgressIndicator(
            value: _progress <= 0 ? null : _progress / 100,
            minHeight: 2,
          ),
        Expanded(
          child: _hasError
              ? Center(
                  child: Padding(
                    padding: const EdgeInsets.all(24),
                    child: Column(
                      mainAxisSize: MainAxisSize.min,
                      children: <Widget>[
                        const Icon(Icons.cloud_off, size: 56),
                        const SizedBox(height: 12),
                        const Text(
                          'Reels load nahi ho payi.\nInternet connection check karke retry karo.',
                          textAlign: TextAlign.center,
                        ),
                        const SizedBox(height: 16),
                        FilledButton(
                          onPressed: () {
                            setState(() {
                              _hasError = false;
                              _progress = 0;
                              _reloadToken++;
                            });
                          },
                          child: const Text('Retry'),
                        ),
                      ],
                    ),
                  ),
                )
              : InAppWebView(
                  key: ValueKey<int>(_reloadToken),
                  initialUrlRequest: URLRequest(
                    url: WebUri(AppConfig.reelsUrl),
                  ),
                  initialSettings: InAppWebViewSettings(
                    javaScriptEnabled: true,
                    transparentBackground: true,
                    domStorageEnabled: true,
                    mediaPlaybackRequiresUserGesture: false,
                    allowsInlineMediaPlayback: true,
                    supportZoom: true,
                  ),
                  onProgressChanged: (controller, progress) {
                    if (!mounted) return;
                    setState(() => _progress = progress);
                  },
                  onLoadStop: (controller, url) {
                    if (!mounted) return;
                    setState(() {
                      _progress = 100;
                      _hasError = false;
                    });
                  },
                  onReceivedError: (controller, request, error) {
                    if (!mounted) return;
                    setState(() => _hasError = true);
                  },
                ),
        ),
        Padding(
          padding: const EdgeInsets.only(bottom: 8),
          child: BannerAdWidget(
            adUnitId: AppConfig.bannerAdUnitId,
            store: widget.store,
          ),
        ),
      ],
    );
  }
}
