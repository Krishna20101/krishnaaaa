import 'dart:async';

import 'package:app_links/app_links.dart';
import 'package:connectivity_plus/connectivity_plus.dart';
import 'package:flutter/material.dart';

import 'ad_service.dart';
import 'app_config.dart';
import 'browser_screen.dart';
import 'browser_store.dart';
import 'downloads_screen.dart';
import 'home_screen.dart';
import 'library_screen.dart';
import 'premium_screen.dart';
import 'reels_screen.dart';
import 'rewards_screen.dart';
import 'settings_screen.dart';

/// Bottom navigation + deep-link handling wala main app frame.
class MainShell extends StatefulWidget {
  const MainShell({super.key, required this.store});

  final BrowserStore store;

  @override
  State<MainShell> createState() => _MainShellState();
}

class _MainShellState extends State<MainShell>
    with WidgetsBindingObserver {
  int _selectedIndex = 0;

  final AppLinks _appLinks = AppLinks();
  StreamSubscription<Uri>? _linkSubscription;
  StreamSubscription<List<ConnectivityResult>>? _connectivitySubscription;
  bool _wasOnline = true;
  int _browserOpenCount = 0;
  DateTime? _backgroundAt;

  BrowserStore get store => widget.store;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _initPlatformLinks();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.inactive ||
        state == AppLifecycleState.paused ||
        state == AppLifecycleState.hidden) {
      _backgroundAt = DateTime.now();
      return;
    }
    if (state == AppLifecycleState.resumed) {
      final backgroundAt = _backgroundAt;
      _backgroundAt = null;
      if (backgroundAt == null || store.isPremium) return;
      final away = DateTime.now().difference(backgroundAt);
      if (away >=
          Duration(seconds: AppConfig.appOpenMinBackgroundSeconds)) {
        AdService.showAppOpenIfReady();
      }
    }
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _linkSubscription?.cancel();
    _connectivitySubscription?.cancel();
    super.dispose();
  }

  Future<void> _initPlatformLinks() async {
    try {
      _linkSubscription = _appLinks.uriLinkStream.listen(
        _handleDeepLink,
        onError: (Object _) {},
      );
    } catch (_) {
      // Deep links baad me setup honge to bhi app normal chalega.
    }

    try {
      final initialLink = await _appLinks.getInitialLink();
      if (initialLink != null) {
        _handleDeepLink(initialLink);
      }
    } catch (_) {}

    try {
      _connectivitySubscription =
          Connectivity().onConnectivityChanged.listen(_updateOnline);
      final results = await Connectivity().checkConnectivity();
      _updateOnline(results);
    } catch (_) {
      // Connectivity plugin unavailable ho to ignore karo.
    }
  }

  void _updateOnline(List<ConnectivityResult> results) {
    final online = results.any((r) => r != ConnectivityResult.none);
    store.setOnline(online);

    if (!online && _wasOnline && mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('You are offline. Internet connection check karo.'),
        ),
      );
    } else if (online && !_wasOnline && mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('You are back online!')),
      );
    }
    _wasOnline = online;
  }

  Future<void> _handleDeepLink(Uri uri) async {
    if (!mounted) return;

    if (uri.scheme == AppConfig.deepLinkScheme) {
      final host = uri.host.toLowerCase();
      final path = uri.path.toLowerCase();

      if (host == 'reels' || path.contains('reels')) {
        setState(() => _selectedIndex = 1);
        return;
      }
      if (host == 'downloads' || path.contains('downloads')) {
        await _openDownloads();
        return;
      }
      if (host == 'incognito' || path.contains('incognito')) {
        await _openBrowser(
          url: AppConfig.homeUrl,
          incognito: true,
        );
        return;
      }
      if (host == 'premium' || path.contains('premium')) {
        await _openPremium();
        return;
      }
      if (host == 'rewards' || host == 'earn' || path.contains('rewards')) {
        setState(() => _selectedIndex = 2);
        return;
      }

      final targetUrl = uri.queryParameters['url'] ??
          uri.queryParameters['q'] ??
          (uri.pathSegments.isNotEmpty
              ? Uri.decodeFull(uri.pathSegments.join('/'))
              : null);
      await _openBrowser(url: targetUrl);
      return;
    }

    // Referral links: https://your-project.web.app/r/CODE
    if ((uri.scheme == 'https' || uri.scheme == 'http') &&
        uri.pathSegments.isNotEmpty &&
        uri.pathSegments.first == 'r') {
      setState(() => _selectedIndex = 2);
      if (uri.pathSegments.length > 1) {
        await store.setReferredBy(uri.pathSegments[1]);
      }
    }
  }

  Future<void> _openBrowser({String? url, bool incognito = false}) async {
    if (!mounted) return;
    _browserOpenCount++;

    final every = AppConfig.interstitialEveryBrowserOpens;
    final shouldShowInterstitial = AppConfig.enableInterstitialAds &&
        !store.isPremium &&
        every > 0 &&
        _browserOpenCount % every == 0;

    if (shouldShowInterstitial) {
      // Ad show hua to band hone par browser khulega; ad ready nahi tha to
      // onClosed turant call hokar browser khul jayega.
      await AdService.showInterstitial(
        onClosed: () {
          if (mounted) {
            _pushBrowser(url: url, incognito: incognito);
          }
        },
      );
      return;
    }

    await _pushBrowser(url: url, incognito: incognito);
  }

  Future<void> _pushBrowser({String? url, bool incognito = false}) async {
    if (!mounted) return;
    await Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => BrowserScreen(
          store: store,
          initialUrl: url,
          initialIncognito: incognito,
        ),
      ),
    );
    if (mounted) setState(() {});
  }

  Future<void> _openPremium() async {
    if (!mounted) return;
    await Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => PremiumScreen(store: store),
      ),
    );
    if (mounted) setState(() {});
  }

  Future<void> _openDownloads() async {
    if (!mounted) return;
    await Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => DownloadsScreen(store: store),
      ),
    );
  }

  Future<void> _openLibrary() async {
    if (!mounted) return;
    await Navigator.of(context).push(
      MaterialPageRoute<void>(
        builder: (_) => LibraryScreen(
          store: store,
          onOpenUrl: (url) async {
            Navigator.of(context).pop();
            await Future<void>.delayed(
              const Duration(milliseconds: 80),
            );
            if (mounted) {
              await _openBrowser(url: url);
            }
          },
        ),
      ),
    );
  }

  void _selectTab(int index) {
    setState(() => _selectedIndex = index);
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: store,
      builder: (context, _) {
        return Scaffold(
          body: SafeArea(
            child: Column(
              children: <Widget>[
                if (!store.isOnline)
                  Container(
                    width: double.infinity,
                    color: Colors.deepOrange.shade900,
                    padding: const EdgeInsets.symmetric(
                      horizontal: 16,
                      vertical: 8,
                    ),
                    child: const Row(
                      children: <Widget>[
                        Icon(Icons.cloud_off, size: 18),
                        SizedBox(width: 8),
                        Text('You are offline'),
                      ],
                    ),
                  ),
                Expanded(
                  child: IndexedStack(
                    index: _selectedIndex,
                    children: <Widget>[
                      HomeScreen(
                        store: store,
                        onOpenBrowser: (url, {incognito = false}) =>
                            _openBrowser(url: url, incognito: incognito),
                        onOpenDownloads: _openDownloads,
                        onOpenRewards: () => _selectTab(2),
                        onOpenReels: () => _selectTab(1),
                      ),
                      ReelsScreen(
                        store: store,
                        onOpenRewards: () => _selectTab(2),
                      ),
                      RewardsScreen(store: store),
                      SettingsScreen(
                        store: store,
                        onOpenDownloads: _openDownloads,
                        onOpenLibrary: _openLibrary,
                        onOpenRewards: () => _selectTab(2),
                        onOpenPremium: _openPremium,
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          bottomNavigationBar: NavigationBar(
            selectedIndex: _selectedIndex,
            onDestinationSelected: _selectTab,
            destinations: const <Widget>[
              NavigationDestination(
                icon: Icon(Icons.home_outlined),
                selectedIcon: Icon(Icons.home),
                label: 'Home',
              ),
              NavigationDestination(
                icon: Icon(Icons.play_circle_outline),
                selectedIcon: Icon(Icons.play_circle_fill),
                label: 'Reels',
              ),
              NavigationDestination(
                icon: Icon(Icons.stars_outlined),
                selectedIcon: Icon(Icons.stars),
                label: 'Earn',
              ),
              NavigationDestination(
                icon: Icon(Icons.settings_outlined),
                selectedIcon: Icon(Icons.settings),
                label: 'Settings',
              ),
            ],
          ),
        );
      },
    );
  }
}
