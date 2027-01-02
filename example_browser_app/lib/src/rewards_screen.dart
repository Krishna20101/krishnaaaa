import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:in_app_review/in_app_review.dart';
import 'package:share_plus/share_plus.dart';

import 'ad_service.dart';
import 'app_config.dart';
import 'banner_ad_widget.dart';
import 'browser_store.dart';

/// Rewards / Earn screen.
///
/// Abhi coins device (SharedPreferences) me save hote hain — demo ke liye
/// theek hai. Production me coins Firebase par server-side verify hokar
/// save hone chahiye, warna user data edit karke coins badha sakta hai.
/// Withdraw bhi production me server verification ke baad hi hona chahiye.
class RewardsScreen extends StatefulWidget {
  const RewardsScreen({super.key, required this.store});

  final BrowserStore store;

  @override
  State<RewardsScreen> createState() => _RewardsScreenState();
}

class _RewardsScreenState extends State<RewardsScreen> {
  bool _adBusy = false;

  BrowserStore get store => widget.store;

  @override
  void initState() {
    super.initState();
    AdService.preloadRewarded();
  }

  String get _inviteLink => '${AppConfig.referralBaseUrl}/${store.inviteCode}';

  Future<void> _copyInviteLink() async {
    await Clipboard.setData(ClipboardData(text: _inviteLink));
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(content: Text('Invite link copied')),
    );
  }

  Future<void> _shareInvite() async {
    try {
      await SharePlus.instance.share(
        ShareParams(
          text:
              '${AppConfig.appName} try karo — fast browsing, reels aur rewards!\n'
              'Mera invite link: $_inviteLink',
        ),
      );
    } catch (_) {
      // User ne share cancel kiya to ignore karo.
    }
  }

  void _claimDailyBonus() {
    final claimed = store.claimDailyCheckIn();
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(
          claimed
              ? 'Daily bonus mila: +${AppConfig.dailyBonusCoins} coins'
              : 'Aaj ka daily bonus pehle hi claim ho gaya hai',
        ),
      ),
    );
  }

  Future<void> _watchRewardedAd() async {
    if (_adBusy) return;
    setState(() => _adBusy = true);
    try {
      final shown = await AdService.showRewarded(
        onReward: () {
          store.addCoins(AppConfig.rewardedAdCoins);
          if (mounted) {
            ScaffoldMessenger.of(context).showSnackBar(
              SnackBar(
                content:
                    Text('Reward mila: +${AppConfig.rewardedAdCoins} coins'),
              ),
            );
          }
        },
      );
      if (!shown && mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('Ad abhi load nahi hai. Thodi der me dobara try karo.'),
          ),
        );
      }
    } finally {
      if (mounted) setState(() => _adBusy = false);
    }
  }

  Future<void> _rateApp() async {
    try {
      final review = InAppReview.instance;
      if (await review.isAvailable()) {
        await review.requestReview();
      } else {
        await review.openStoreListing();
      }
    } catch (_) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Store listing abhi available nahi hai')),
        );
      }
    }
  }

  void _showWithdrawInfo() {
    final rupees = store.coins / AppConfig.coinsPerRupee;
    showDialog<void>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('Withdraw (Demo)'),
        content: Text(
          'Demo version me payout connected nahi hai.\n\n'
          'Balance: ${store.coins} coins = ₹${rupees.toStringAsFixed(2)}\n'
          'Rate: ${AppConfig.coinsPerRupee} coins = ₹1\nMinimum withdraw: ${AppConfig.minWithdrawCoins} coins\n\n'
          'Production me yahan Firebase se verified balance, '
          'UPI details aur payout request lagega.',
        ),
        actions: <Widget>[
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(),
            child: const Text('Samajh gaya'),
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: store,
      builder: (context, _) {
        final rupees = store.coins / AppConfig.coinsPerRupee;
        return Scaffold(
          appBar: AppBar(title: const Text('Earn Rewards')),
          body: ListView(
            padding: const EdgeInsets.all(16),
            children: <Widget>[
              Container(
                padding: const EdgeInsets.all(20),
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.circular(20),
                  gradient: const LinearGradient(
                    colors: <Color>[Color(0xFFFF8A00), Color(0xFFFFC247)],
                    begin: Alignment.topLeft,
                    end: Alignment.bottomRight,
                  ),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: <Widget>[
                    const Row(
                      children: <Widget>[
                        Icon(Icons.stars, color: Colors.black87),
                        SizedBox(width: 8),
                        Text(
                          'My Wallet',
                          style: TextStyle(
                            fontSize: 16,
                            fontWeight: FontWeight.w700,
                            color: Colors.black87,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    Text(
                      '${store.coins} coins',
                      style: const TextStyle(
                        fontSize: 34,
                        fontWeight: FontWeight.w800,
                        color: Colors.black,
                      ),
                    ),
                    Text(
                      '≈ ₹${rupees.toStringAsFixed(2)}  •  '
                      '${AppConfig.coinsPerRupee} coins = ₹1',
                      style: const TextStyle(color: Colors.black87),
                    ),
                    const SizedBox(height: 16),
                    Row(
                      children: <Widget>[
                        Expanded(
                          child: FilledButton.icon(
                            onPressed: _showWithdrawInfo,
                            icon: const Icon(Icons.payments),
                            label: const Text('Withdraw (Demo)'),
                          ),
                        ),
                        const SizedBox(width: 10),
                        Expanded(
                          child: OutlinedButton.icon(
                            onPressed: _adBusy ? null : _watchRewardedAd,
                            icon: _adBusy
                                ? const SizedBox(
                                    width: 16,
                                    height: 16,
                                    child: CircularProgressIndicator(
                                      strokeWidth: 2,
                                    ),
                                  )
                                : const Icon(Icons.play_circle),
                            label: Text('Watch ad +${AppConfig.rewardedAdCoins}'),
                          ),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 16),
              Card(
                child: ListTile(
                  leading: const Icon(Icons.calendar_month),
                  title: const Text('Daily Bonus'),
                  subtitle: Text(
                    store.hasCheckedInToday
                        ? 'Aaj ka bonus mil gaya hai. Kal phir aana!'
                        : 'Roz pehli baar aane par bonus lo',
                  ),
                  trailing: FilledButton(
                    onPressed: store.hasCheckedInToday ? null : _claimDailyBonus,
                    child: Text('+${AppConfig.dailyBonusCoins}'),
                  ),
                ),
              ),
              const SizedBox(height: 12),
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: <Widget>[
                      const Row(
                        children: <Widget>[
                          Icon(Icons.group_add),
                          SizedBox(width: 8),
                          Text(
                            'Invite & Earn',
                            style: TextStyle(
                              fontSize: 16,
                              fontWeight: FontWeight.w700,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 8),
                      const Text(
                        'Apna invite link doston ko bhejo. '
                        'Production version me har successful invite par '
                        'coins milenge — uske liye Firebase auth/referral '
                        'verification lagega.',
                      ),
                      const SizedBox(height: 10),
                      SelectableText(
                        _inviteLink,
                        style: const TextStyle(fontWeight: FontWeight.w600),
                      ),
                      const SizedBox(height: 4),
                      Text('Your code: ${store.inviteCode}'),
                      if (store.referredBy != null)
                        Text('Referred by: ${store.referredBy}'),
                      const SizedBox(height: 12),
                      Row(
                        children: <Widget>[
                          Expanded(
                            child: FilledButton.icon(
                              onPressed: _shareInvite,
                              icon: const Icon(Icons.share),
                              label: const Text('Share invite'),
                            ),
                          ),
                          const SizedBox(width: 10),
                          Expanded(
                            child: OutlinedButton.icon(
                              onPressed: _copyInviteLink,
                              icon: const Icon(Icons.copy),
                              label: const Text('Copy link'),
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ),
              const SizedBox(height: 12),
              Card(
                child: Column(
                  children: <Widget>[
                    ListTile(
                      leading: const Icon(Icons.play_circle),
                      title: const Text('Watch rewarded video'),
                      subtitle:
                          Text('Ad poora dekho aur ${AppConfig.rewardedAdCoins} coins pao'),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: _adBusy ? null : _watchRewardedAd,
                    ),
                    ListTile(
                      leading: const Icon(Icons.star_rate),
                      title: const Text('Rate the app'),
                      subtitle: const Text('Play Store par 5-star rating do'),
                      trailing: const Icon(Icons.chevron_right),
                      onTap: _rateApp,
                    ),
                  ],
                ),
              ),
              const SizedBox(height: 16),
              Center(child: BannerAdWidget(adUnitId: AppConfig.bannerAdUnitId, store: store)),
            ],
          ),
        );
      },
    );
  }
}
