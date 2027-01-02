import 'dart:async';

import 'package:flutter/material.dart';
import 'package:in_app_purchase/in_app_purchase.dart';

import 'app_config.dart';
import 'browser_store.dart';

/// Premium (Remove Ads) screen.
///
/// Play Billing products [AppConfig.premiumPurchasesEnabled] = true karke
/// aur product IDs lagane ke baad hi asli purchase chalega. Tab tak ye
/// screen cleanly "not configured" state dikhati hai — app crash nahi hoga.
class PremiumScreen extends StatefulWidget {
  const PremiumScreen({super.key, required this.store});

  final BrowserStore store;

  @override
  State<PremiumScreen> createState() => _PremiumScreenState();
}

class _PremiumScreenState extends State<PremiumScreen> {
  final InAppPurchase _iap = InAppPurchase.instance;
  StreamSubscription<List<PurchaseDetails>>? _purchaseSubscription;

  List<ProductDetails> _products = const <ProductDetails>[];
  bool _available = false;
  bool _loading = true;
  bool _busy = false;
  String? _error;

  BrowserStore get store => widget.store;

  @override
  void initState() {
    super.initState();
    _initBilling();
  }

  @override
  void dispose() {
    _purchaseSubscription?.cancel();
    super.dispose();
  }

  Future<void> _initBilling() async {
    var available = false;
    String? error;
    try {
      available = await _iap.isAvailable();
      if (!available) {
        error = 'Is device par Play Store billing available nahi hai.';
      }
    } catch (e) {
      error = e.toString();
    }

    if (!mounted) return;
    setState(() {
      _available = available;
      _error = error;
      _loading = false;
    });

    _purchaseSubscription = _iap.purchaseStream.listen(
      _handlePurchases,
      onError: (Object e) {
        if (!mounted) return;
        setState(() => _error = e.toString());
      },
    );

    if (available && AppConfig.premiumPurchasesEnabled) {
      await _loadProducts();
    }
  }

  Future<void> _loadProducts() async {
    if (!mounted) return;
    setState(() => _loading = true);
    try {
      final response = await _iap.queryProductDetails(
        <String>{
          AppConfig.premiumMonthlyProductId,
          AppConfig.premiumLifetimeProductId,
        },
      );
      if (!mounted) return;
      setState(() {
        _products = response.productDetails;
        _error = response.error?.message;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = e.toString();
        _loading = false;
      });
    }
  }

  Future<void> _handlePurchases(List<PurchaseDetails> purchases) async {
    for (final purchase in purchases) {
      if (purchase.status == PurchaseStatus.purchased ||
          purchase.status == PurchaseStatus.restored) {
        store.setPremium(true);
        if (mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('Premium active ho gaya hai')),
          );
        }
      } else if (purchase.status == PurchaseStatus.error) {
        if (mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(
              content: Text(
                'Purchase error: ${purchase.error?.message ?? 'unknown'}',
              ),
            ),
          );
        }
      }

      if (purchase.pendingCompletePurchase) {
        await _iap.completePurchase(purchase);
      }
    }
    if (mounted) {
      setState(() => _busy = false);
    }
  }

  ProductDetails? _productById(String productId) {
    for (final product in _products) {
      if (product.id == productId) return product;
    }
    return null;
  }

  Future<void> _buy(String productId) async {
    if (_busy) return;

    if (!AppConfig.premiumPurchasesEnabled) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'Premium products abhi configure nahi hain. '
            'AppConfig me premiumPurchasesEnabled=true aur product IDs lagao.',
          ),
        ),
      );
      return;
    }

    if (!_available) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Play Store billing available nahi hai')),
      );
      return;
    }

    final product = _productById(productId);
    if (product == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Product nahi mila: $productId')),
      );
      return;
    }

    setState(() => _busy = true);
    try {
      await _iap.buyNonConsumable(
        purchaseParam: PurchaseParam(productDetails: product),
      );
    } catch (e) {
      if (mounted) {
        setState(() => _busy = false);
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Purchase start nahi hua: $e')),
        );
      }
    }
  }

  Future<void> _restore() async {
    if (!AppConfig.premiumPurchasesEnabled) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'Restore ke liye pehle premium products configure karo '
            '(AppConfig).',
          ),
        ),
      );
      return;
    }
    if (!_available) return;
    setState(() => _busy = true);
    await _iap.restorePurchases();
    if (mounted) {
      setState(() => _busy = false);
    }
  }

  Widget _planCard({
    required String title,
    required IconData icon,
    required String productId,
    required String fallbackNote,
  }) {
    final product = _productById(productId);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Row(
          children: <Widget>[
            CircleAvatar(child: Icon(icon)),
            const SizedBox(width: 14),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  Text(
                    title,
                    style: const TextStyle(
                      fontSize: 16,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    product != null
                        ? product.description
                        : 'Product ID: $productId\n$fallbackNote',
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                ],
              ),
            ),
            const SizedBox(width: 10),
            FilledButton(
              onPressed: _busy ? null : () => _buy(productId),
              child: Text(product?.price ?? 'Buy'),
            ),
          ],
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: store,
      builder: (context, _) {
        final isPremium = store.isPremium;
        return Scaffold(
          appBar: AppBar(title: const Text('Premium')),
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
                        Icon(Icons.workspace_premium, color: Colors.black87),
                        SizedBox(width: 8),
                        Text(
                          'Premium — Remove Ads',
                          style: TextStyle(
                            fontSize: 18,
                            fontWeight: FontWeight.w800,
                            color: Colors.black87,
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 8),
                    Text(
                      isPremium
                          ? 'Premium active hai. Banner, interstitial aur app-open ads band hain. Rewarded video dekhkar coins kamana phir bhi chalega.'
                          : 'Banner, interstitial aur app-open ads hatao. Rewarded video dekhkar coins kamana phir bhi chalega.',
                      style: const TextStyle(color: Colors.black87),
                    ),
                    if (_loading) ...<Widget>[
                      const SizedBox(height: 12),
                      const LinearProgressIndicator(),
                    ],
                  ],
                ),
              ),
              const SizedBox(height: 16),
              if (isPremium)
                const Card(
                  child: ListTile(
                    leading: Icon(Icons.verified, color: Colors.green),
                    title: Text('Premium active'),
                    subtitle: Text('Ads is device par hide hain'),
                  ),
                )
              else ...<Widget>[
                _planCard(
                  title: 'Monthly Premium',
                  icon: Icons.calendar_month,
                  productId: AppConfig.premiumMonthlyProductId,
                  fallbackNote:
                      'Play Console me subscription product banane ke baad price yahan dikhega.',
                ),
                const SizedBox(height: 10),
                _planCard(
                  title: 'Lifetime Premium',
                  icon: Icons.all_inclusive,
                  productId: AppConfig.premiumLifetimeProductId,
                  fallbackNote:
                      'Play Console me one-time product banane ke baad price yahan dikhega.',
                ),
              ],
              const SizedBox(height: 12),
              OutlinedButton.icon(
                onPressed: _busy ? null : _restore,
                icon: const Icon(Icons.restore),
                label: const Text('Restore purchase'),
              ),
              if (!AppConfig.premiumPurchasesEnabled) ...<Widget>[
                const SizedBox(height: 12),
                const Card(
                  child: ListTile(
                    leading: Icon(Icons.info_outline),
                    title: Text('Demo mode'),
                    subtitle: Text(
                      'Abhi Play Billing products configure nahi hain. '
                      'AppConfig me premiumPurchasesEnabled=true karke '
                      'Play Console product IDs lagao — phir real purchase chalega.',
                    ),
                  ),
                ),
              ],
              if (_error != null) ...<Widget>[
                const SizedBox(height: 12),
                Text(
                  _error!,
                  style: TextStyle(color: Theme.of(context).colorScheme.error),
                ),
              ],
            ],
          ),
        );
      },
    );
  }
}
