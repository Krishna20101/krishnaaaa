import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_inappwebview/flutter_inappwebview.dart';
import 'package:in_app_review/in_app_review.dart';
import 'package:share_plus/share_plus.dart';
import 'package:url_launcher/url_launcher.dart';

import 'app_config.dart';
import 'browser_store.dart';

class SettingsScreen extends StatelessWidget {
  const SettingsScreen({
    super.key,
    required this.store,
    required this.onOpenDownloads,
    required this.onOpenLibrary,
    required this.onOpenRewards,
    required this.onOpenPremium,
  });

  final BrowserStore store;
  final VoidCallback onOpenDownloads;
  final VoidCallback onOpenLibrary;
  final VoidCallback onOpenRewards;
  final VoidCallback onOpenPremium;

  static const MethodChannel _systemChannel =
      MethodChannel('example_browser/system');

  Future<void> _openDefaultBrowserSettings(BuildContext context) async {
    try {
      await _systemChannel.invokeMethod<void>('openDefaultBrowserSettings');
    } catch (_) {
      if (!context.mounted) return;
      await showDialog<void>(
        context: context,
        builder: (dialogContext) => AlertDialog(
          title: const Text('Default browser set karo'),
          content: Text(
            'Phone ki Settings → Apps → Default apps → Browser me jaakar '
            '${AppConfig.appName} ko default browser chuno.',
          ),
          actions: <Widget>[
            TextButton(
              onPressed: () => Navigator.of(dialogContext).pop(),
              child: const Text('Theek hai'),
            ),
          ],
        ),
      );
    }
  }

  Future<void> _launch(String url) async {
    final uri = Uri.tryParse(url);
    if (uri == null) return;
    await launchUrl(uri, mode: LaunchMode.externalApplication);
  }

  Future<void> _clearCookies(BuildContext context) async {
    try {
      await CookieManager.instance().deleteAllCookies();
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Cookies clear ho gayi')),
      );
    } catch (_) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Cookies clear nahi ho payi')),
      );
    }
  }

  Future<void> _rateApp(BuildContext context) async {
    try {
      final review = InAppReview.instance;
      if (await review.isAvailable()) {
        await review.requestReview();
      } else {
        await review.openStoreListing();
      }
    } catch (_) {
      if (context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Store listing abhi available nahi hai')),
        );
      }
    }
  }

  Future<void> _shareApp() async {
    try {
      await SharePlus.instance.share(
        ShareParams(
          text:
              '${AppConfig.appName} try karo!\n'
              'https://play.google.com/store/apps/details?id='
              '${AppConfig.applicationId}',
        ),
      );
    } catch (_) {
      // Share cancel ho gaya to ignore karo.
    }
  }

  Future<void> _confirmClearLocalData(BuildContext context) async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Saara local data delete karein?'),
        content: const Text(
          'History, bookmarks, downloads, coins aur settings is device se '
          'hat jayenge.',
        ),
        actions: <Widget>[
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(false),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(dialogContext).pop(true),
            child: const Text('Delete all'),
          ),
        ],
      ),
    );

    if (ok == true) {
      await store.clearAllLocalData();
      if (context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Local data delete ho gaya')),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return ListView(
      padding: const EdgeInsets.all(16),
      children: <Widget>[
        const Text(
          'Settings',
          style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800),
        ),
        const SizedBox(height: 16),
        Card(
          child: Column(
            children: <Widget>[
              ListTile(
                leading: const Icon(Icons.language),
                title: const Text('Default browser'),
                subtitle: Text('${AppConfig.appName} ko system default banao'),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => _openDefaultBrowserSettings(context),
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.history),
                title: const Text('History & bookmarks'),
                trailing: const Icon(Icons.chevron_right),
                onTap: onOpenLibrary,
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.download),
                title: const Text('Downloads'),
                trailing: const Icon(Icons.chevron_right),
                onTap: onOpenDownloads,
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.stars),
                title: const Text('Rewards wallet'),
                trailing: const Icon(Icons.chevron_right),
                onTap: onOpenRewards,
              ),
              const Divider(height: 1),
              ListenableBuilder(
                listenable: store,
                builder: (context, _) {
                  return ListTile(
                    leading: const Icon(Icons.workspace_premium),
                    title: const Text('Premium / Remove Ads'),
                    subtitle: Text(
                      store.isPremium
                          ? 'Premium active hai'
                          : 'Ads hatao (AppConfig se products configure karo)',
                    ),
                    trailing: const Icon(Icons.chevron_right),
                    onTap: onOpenPremium,
                  );
                },
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        Card(
          child: Column(
            children: <Widget>[
              ListTile(
                leading: const Icon(Icons.star_rate),
                title: const Text('Rate the app'),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => _rateApp(context),
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.share),
                title: const Text('Share app'),
                trailing: const Icon(Icons.chevron_right),
                onTap: _shareApp,
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.privacy_tip),
                title: const Text('Privacy policy'),
                trailing: const Icon(Icons.open_in_new),
                onTap: () => _launch(AppConfig.privacyPolicyUrl),
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.mail),
                title: const Text('Support email'),
                subtitle: Text(AppConfig.supportEmail),
                trailing: const Icon(Icons.open_in_new),
                onTap: () => _launch('mailto:${AppConfig.supportEmail}'),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        Card(
          child: Column(
            children: <Widget>[
              ListTile(
                leading: const Icon(Icons.info_outline),
                title: const Text('Version'),
                subtitle: Text(AppConfig.appVersion),
              ),
              const Divider(height: 1),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.cookie),
                title: const Text('Clear cookies'),
                subtitle: const Text(
                  'Website login/cookies is device se hat jayenge',
                ),
                onTap: () => _clearCookies(context),
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.delete_sweep, color: Colors.red),
                title: const Text(
                  'Delete local data',
                  style: TextStyle(color: Colors.red),
                ),
                subtitle: const Text('History, bookmarks, coins, downloads'),
                onTap: () => _confirmClearLocalData(context),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
