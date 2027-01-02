import 'package:flutter/material.dart';

import 'app_config.dart';
import 'banner_ad_widget.dart';
import 'browser_store.dart';

class _Shortcut {
  const _Shortcut(this.label, this.url, this.icon, this.color);

  final String label;
  final String url;
  final IconData icon;
  final Color color;
}

class HomeScreen extends StatefulWidget {
  const HomeScreen({
    super.key,
    required this.store,
    required this.onOpenBrowser,
    required this.onOpenDownloads,
    required this.onOpenRewards,
    required this.onOpenReels,
  });

  final BrowserStore store;
  final void Function(String url, {bool incognito}) onOpenBrowser;
  final VoidCallback onOpenDownloads;
  final VoidCallback onOpenRewards;
  final VoidCallback onOpenReels;

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  final TextEditingController _searchController = TextEditingController();

  static const List<_Shortcut> _shortcuts = <_Shortcut>[
    _Shortcut('Google', 'https://www.google.com', Icons.search, Colors.blue),
    _Shortcut('YouTube', 'https://www.youtube.com', Icons.play_circle, Colors.red),
    _Shortcut('Instagram', 'https://www.instagram.com', Icons.camera_alt, Colors.pink),
    _Shortcut('Facebook', 'https://www.facebook.com', Icons.thumb_up, Colors.indigo),
    _Shortcut('WhatsApp', 'https://web.whatsapp.com', Icons.chat, Colors.green),
    _Shortcut('Telegram', 'https://web.telegram.org', Icons.send, Colors.lightBlue),
    _Shortcut('X (Twitter)', 'https://x.com', Icons.alternate_email, Colors.grey),
    _Shortcut('Wikipedia', 'https://www.wikipedia.org', Icons.menu_book, Colors.brown),
  ];

  BrowserStore get store => widget.store;

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  void _submitSearch(String value) {
    final query = value.trim();
    if (query.isEmpty) return;
    widget.onOpenBrowser(query);
    _searchController.clear();
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: store,
      builder: (context, _) {
        final activeTab = store.activeTab;
        final recent = store.history.take(5).toList(growable: false);

        return ListView(
          padding: const EdgeInsets.fromLTRB(16, 16, 16, 24),
          children: <Widget>[
            Container(
              padding: const EdgeInsets.all(20),
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(24),
                color: const Color(0xFF141419),
                border: Border.all(color: const Color(0xFF2A2A33)),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: <Widget>[
                  Row(
                    children: <Widget>[
                      ClipRRect(
                        borderRadius: BorderRadius.circular(16),
                        child: Image.asset(
                          'assets/logo.png',
                          width: 56,
                          height: 56,
                          fit: BoxFit.cover,
                          errorBuilder: (context, error, stackTrace) {
                            return Container(
                              width: 56,
                              height: 56,
                              decoration: BoxDecoration(
                                borderRadius: BorderRadius.circular(16),
                                gradient: const LinearGradient(
                                  colors: <Color>[
                                    Color(0xFFFF8A00),
                                    Color(0xFFFFC247),
                                  ],
                                ),
                              ),
                              child: const Icon(
                                Icons.language,
                                color: Colors.black,
                                size: 32,
                              ),
                            );
                          },
                        ),
                      ),
                      const SizedBox(width: 14),
                      const Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: <Widget>[
                            Text(
                              AppConfig.appName,
                              style: TextStyle(
                                fontSize: 22,
                                fontWeight: FontWeight.w800,
                              ),
                            ),
                            SizedBox(height: 2),
                            Text(
                              'Fast • Private • Rewards',
                              style: TextStyle(color: Colors.white70),
                            ),
                          ],
                        ),
                      ),
                      InkWell(
                        borderRadius: BorderRadius.circular(20),
                        onTap: widget.onOpenRewards,
                        child: Container(
                          padding: const EdgeInsets.symmetric(
                            horizontal: 12,
                            vertical: 8,
                          ),
                          decoration: BoxDecoration(
                            color: const Color(0xFFFF8A00),
                            borderRadius: BorderRadius.circular(20),
                          ),
                          child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: <Widget>[
                              const Icon(
                                Icons.stars,
                                size: 18,
                                color: Colors.black,
                              ),
                              const SizedBox(width: 4),
                              Text(
                                '${store.coins}',
                                style: const TextStyle(
                                  color: Colors.black,
                                  fontWeight: FontWeight.w800,
                                ),
                              ),
                            ],
                          ),
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 18),
                  TextField(
                    controller: _searchController,
                    keyboardType: TextInputType.url,
                    textInputAction: TextInputAction.search,
                    decoration: InputDecoration(
                      hintText: 'Search or type web address',
                      prefixIcon: const Icon(Icons.search),
                      suffixIcon: IconButton(
                        tooltip: 'Go',
                        icon: const Icon(Icons.arrow_forward),
                        onPressed: () => _submitSearch(_searchController.text),
                      ),
                      filled: true,
                      fillColor: const Color(0xFF1D1D24),
                      border: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(30),
                        borderSide: BorderSide.none,
                      ),
                    ),
                    onSubmitted: _submitSearch,
                  ),
                  const SizedBox(height: 16),
                  Row(
                    children: <Widget>[
                      Expanded(
                        child: _QuickAction(
                          icon: Icons.add,
                          label: 'New tab',
                          onTap: () =>
                              widget.onOpenBrowser(AppConfig.homeUrl),
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: _QuickAction(
                          icon: Icons.visibility_off,
                          label: 'Incognito',
                          onTap: () => widget.onOpenBrowser(
                            AppConfig.homeUrl,
                            incognito: true,
                          ),
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: _QuickAction(
                          icon: Icons.download,
                          label: 'Downloads',
                          onTap: widget.onOpenDownloads,
                        ),
                      ),
                      const SizedBox(width: 8),
                      Expanded(
                        child: _QuickAction(
                          icon: Icons.play_circle,
                          label: 'Reels',
                          onTap: widget.onOpenReels,
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: 18),
            const Text(
              'Shortcuts',
              style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: 10),
            GridView.builder(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              gridDelegate:
                  const SliverGridDelegateWithFixedCrossAxisCount(
                crossAxisCount: 4,
                childAspectRatio: 0.85,
                crossAxisSpacing: 10,
                mainAxisSpacing: 10,
              ),
              itemCount: _shortcuts.length,
              itemBuilder: (context, index) {
                final shortcut = _shortcuts[index];
                return InkWell(
                  borderRadius: BorderRadius.circular(16),
                  onTap: () => widget.onOpenBrowser(shortcut.url),
                  child: Container(
                    decoration: BoxDecoration(
                      color: const Color(0xFF17171E),
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: <Widget>[
                        CircleAvatar(
                          radius: 24,
                          backgroundColor: shortcut.color,
                          child: Icon(
                            shortcut.icon,
                            color: Colors.white,
                          ),
                        ),
                        const SizedBox(height: 8),
                        Text(
                          shortcut.label,
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: const TextStyle(fontSize: 12),
                        ),
                      ],
                    ),
                  ),
                );
              },
            ),
            const SizedBox(height: 18),
            Card(
              child: ListTile(
                leading: const Icon(Icons.tab),
                title: Text(
                  activeTab.title,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
                subtitle: Text(
                  activeTab.url,
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
                trailing: const Icon(Icons.chevron_right),
                onTap: () => widget.onOpenBrowser(activeTab.url),
              ),
            ),
            if (recent.isNotEmpty) ...<Widget>[
              const SizedBox(height: 16),
              const Text(
                'Recent',
                style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700),
              ),
              const SizedBox(height: 8),
              Wrap(
                spacing: 8,
                runSpacing: 8,
                children: <Widget>[
                  for (final item in recent)
                    ActionChip(
                      avatar: const Icon(Icons.history, size: 18),
                      label: Text(
                        item.title,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                      onPressed: () => widget.onOpenBrowser(item.url),
                    ),
                ],
              ),
            ],
            const SizedBox(height: 18),
            const Center(
              child: BannerAdWidget(adUnitId: AppConfig.bannerAdUnitId, store: store),
            ),
          ],
        );
      },
    );
  }
}

class _QuickAction extends StatelessWidget {
  const _QuickAction({
    required this.icon,
    required this.label,
    required this.onTap,
  });

  final IconData icon;
  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      borderRadius: BorderRadius.circular(16),
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 12),
        decoration: BoxDecoration(
          color: const Color(0xFF1D1D24),
          borderRadius: BorderRadius.circular(16),
        ),
        child: Column(
          children: <Widget>[
            Icon(icon, color: const Color(0xFFFFB03A)),
            const SizedBox(height: 6),
            Text(label, style: const TextStyle(fontSize: 12)),
          ],
        ),
      ),
    );
  }
}
