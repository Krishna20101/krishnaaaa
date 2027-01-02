import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_inappwebview/flutter_inappwebview.dart';
import 'package:share_plus/share_plus.dart';
import 'package:url_launcher/url_launcher.dart';

import 'app_config.dart';
import 'browser_store.dart';
import 'download_service.dart';
import 'downloads_screen.dart';
import 'library_screen.dart';
import 'models.dart';
import 'rewards_screen.dart';
import 'url_utils.dart';

/// WebView browser: multiple tabs, incognito tabs, history/bookmarks,
/// downloads aur share support ke saath.
class BrowserScreen extends StatefulWidget {
  const BrowserScreen({
    super.key,
    required this.store,
    this.initialUrl,
    this.initialIncognito = false,
  });

  final BrowserStore store;
  final String? initialUrl;
  final bool initialIncognito;

  @override
  State<BrowserScreen> createState() => _BrowserScreenState();
}

class _BrowserScreenState extends State<BrowserScreen> {
  final Map<String, InAppWebViewController> _controllers =
      <String, InAppWebViewController>{};
  final TextEditingController _addressController = TextEditingController();
  final FocusNode _addressFocusNode = FocusNode();
  final DownloadService _downloadService = DownloadService();
  bool _allowSystemPop = false;
  bool _desktopMode = false;
  int _webViewEpoch = 0;

  BrowserStore get store => widget.store;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      if (widget.initialUrl != null) {
        store.openUrl(
          widget.initialUrl!,
          incognito: widget.initialIncognito,
        );
      } else if (widget.initialIncognito) {
        store.newTab(incognito: true);
      }
    });
  }

  @override
  void dispose() {
    _addressController.dispose();
    _addressFocusNode.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: store,
      builder: (context, _) {
        final tab = store.activeTab;
        if (!_addressFocusNode.hasFocus &&
            _addressController.text != tab.url) {
          _addressController.text = tab.url;
        }

        return PopScope(
          canPop: _allowSystemPop,
          onPopInvokedWithResult: (didPop, result) {
            if (!didPop) {
              _goBack(tab);
            }
          },
          child: Scaffold(
            body: SafeArea(
            child: Column(
              children: <Widget>[
                _buildTopBar(context, tab),
                if (tab.progress < 100)
                  LinearProgressIndicator(
                    value: tab.progress <= 0 ? null : tab.progress / 100,
                    minHeight: 2,
                  )
                else
                  const SizedBox(height: 2),
                if (tab.isIncognito) _buildIncognitoBanner(),
                Expanded(
                  child: Stack(
                    children: <Widget>[
                      for (final t in store.tabs)
                        Positioned.fill(
                          child: Offstage(
                            offstage: t.id != tab.id,
                            child: _buildWebView(t),
                          ),
                        ),
                    ],
                  ),
                ),
                _buildBottomBar(context, tab),
              ],
            ),
          ),
          ),
        );
      },
    );
  }

  Widget _buildTopBar(BuildContext context, BrowserTab tab) {
    final bookmarked = store.isBookmarked(tab.url);
    return Container(
      color: Theme.of(context).colorScheme.surface,
      padding: const EdgeInsets.fromLTRB(4, 6, 4, 6),
      child: Row(
        children: <Widget>[
          IconButton(
            tooltip: 'Back',
            icon: const Icon(Icons.arrow_back),
            onPressed: () => _goBack(tab),
          ),
          IconButton(
            tooltip: 'Forward',
            icon: const Icon(Icons.arrow_forward),
            onPressed: () => _goForward(tab),
          ),
          IconButton(
            tooltip: 'Refresh',
            icon: const Icon(Icons.refresh),
            onPressed: () => _reload(tab),
          ),
          Expanded(
            child: TextField(
              controller: _addressController,
              focusNode: _addressFocusNode,
              keyboardType: TextInputType.url,
              textInputAction: TextInputAction.go,
              decoration: InputDecoration(
                hintText: 'Search or type web address',
                prefixIcon: Icon(
                  tab.isIncognito ? Icons.visibility_off : Icons.lock,
                  size: 18,
                ),
                filled: true,
                fillColor:
                    Theme.of(context).colorScheme.surfaceContainerHighest,
                border: OutlineInputBorder(
                  borderRadius: BorderRadius.circular(28),
                  borderSide: BorderSide.none,
                ),
                contentPadding:
                    const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
                isDense: true,
              ),
              onSubmitted: (value) => _submitAddress(tab, value),
            ),
          ),
          IconButton(
            tooltip: bookmarked ? 'Remove bookmark' : 'Bookmark',
            icon: Icon(
              bookmarked ? Icons.bookmark : Icons.bookmark_border,
              color: bookmarked ? Colors.amber : null,
            ),
            onPressed: () => _toggleBookmark(tab),
          ),
          IconButton(
            tooltip: 'Share',
            icon: const Icon(Icons.share),
            onPressed: () => _shareCurrent(tab),
          ),
          IconButton(
            tooltip: 'Menu',
            icon: const Icon(Icons.more_vert),
            onPressed: () => _showMenu(context, tab),
          ),
        ],
      ),
    );
  }

  Widget _buildIncognitoBanner() {
    return Container(
      width: double.infinity,
      color: const Color(0xFF3B2A5C),
      padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
      child: const Row(
        children: <Widget>[
          Icon(Icons.visibility_off, size: 16, color: Colors.white70),
          SizedBox(width: 8),
          Expanded(
            child: Text(
              'Incognito mode — history yahan save nahi hogi',
              style: TextStyle(color: Colors.white70, fontSize: 12),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildBottomBar(BuildContext context, BrowserTab activeTab) {
    return Container(
      color: Theme.of(context).colorScheme.surface,
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceAround,
        children: <Widget>[
          IconButton(
            tooltip: 'Home',
            icon: const Icon(Icons.home),
            onPressed: () => _loadUrl(activeTab, 'https://www.google.com'),
          ),
          IconButton(
            tooltip: 'Tabs (${store.tabs.length})',
            icon: Badge(
              label: Text('${store.tabs.length}'),
              child: const Icon(Icons.tab),
            ),
            onPressed: () => _showTabsSheet(context),
          ),
          IconButton(
            tooltip: 'New tab',
            icon: const Icon(Icons.add),
            onPressed: () => store.newTab(),
          ),
          IconButton(
            tooltip: 'Incognito tab',
            icon: Icon(
              Icons.visibility_off,
              color: activeTab.isIncognito ? Colors.purple.shade300 : null,
            ),
            onPressed: () => store.newTab(incognito: true),
          ),
          IconButton(
            tooltip: 'Downloads',
            icon: const Icon(Icons.download),
            onPressed: () {
              Navigator.of(context).push(
                MaterialPageRoute<void>(
                  builder: (_) => DownloadsScreen(store: store),
                ),
              );
            },
          ),
        ],
      ),
    );
  }

  Widget _buildWebView(BrowserTab tab) {
    return InAppWebView(
      key: ValueKey<String>('${tab.id}-$_webViewEpoch-$_desktopMode'),
      initialUrlRequest: URLRequest(url: WebUri(tab.url)),
      initialSettings: InAppWebViewSettings(
        javaScriptEnabled: true,
        incognito: tab.isIncognito,
        transparentBackground: true,
        domStorageEnabled: true,
        databaseEnabled: true,
        supportZoom: true,
        useWideViewPort: true,
        loadWithOverviewMode: true,
        mediaPlaybackRequiresUserGesture: false,
        allowsInlineMediaPlayback: true,
        userAgent: _desktopMode
            ? AppConfig.desktopUserAgent
            : AppConfig.mobileUserAgent,
      ),
      onWebViewCreated: (controller) {
        _controllers[tab.id] = controller;
      },
      onLoadStart: (controller, url) {
        if (url == null) return;
        final urlString = url.toString();
        store.updateTabUrl(tab.id, urlString);
        store.updateTabProgress(tab.id, 0, loading: true);
      },
      onProgressChanged: (controller, progress) {
        store.updateTabProgress(tab.id, progress);
      },
      onLoadStop: (controller, url) {
        if (url == null) return;
        final urlString = url.toString();
        store.updateTabUrl(tab.id, urlString);
        final title = UrlUtils.titleForUrl(urlString);
        store.updateTabTitle(tab.id, title);
        store.updateTabProgress(tab.id, 100, loading: false);
        store.addHistory(urlString, title, incognito: tab.isIncognito);
      },
      onTitleChanged: (controller, title) {
        store.updateTabTitle(tab.id, title);
      },
      onReceivedError: (controller, request, error) {
        store.updateTabProgress(tab.id, 100, loading: false);
      },
      onDownloadStartRequest: _handleDownload,
      shouldOverrideUrlLoading: _decideNavigation,
    );
  }

  Future<NavigationActionPolicy?> _decideNavigation(
    InAppWebViewController controller,
    NavigationAction action,
  ) async {
    final uri = action.request.url;
    if (uri == null) return NavigationActionPolicy.ALLOW;

    final scheme = uri.scheme.toLowerCase();
    if (scheme == 'tel' || scheme == 'mailto' || scheme == 'sms') {
      await launchUrl(
        Uri.parse(uri.toString()),
        mode: LaunchMode.externalApplication,
      );
      return NavigationActionPolicy.CANCEL;
    }

    if (scheme == 'intent') {
      final fallback = uri.queryParameters['browser_fallback_url'];
      if (fallback != null && fallback.isNotEmpty) {
        await launchUrl(
          Uri.parse(Uri.decodeComponent(fallback)),
          mode: LaunchMode.externalApplication,
        );
      }
      return NavigationActionPolicy.CANCEL;
    }

    return NavigationActionPolicy.ALLOW;
  }

  Future<void> _handleDownload(
    InAppWebViewController controller,
    DownloadStartRequest request,
  ) async {
    final url = request.url.toString();
    if (url.isEmpty) return;

    final fileName =
        UrlUtils.fileNameFromUrl(url, request.suggestedFilename);
    final item = store.addDownload(url, fileName, request.mimeType);
    store.updateDownload(item.id, status: 'downloading', progress: 0);

    if (mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Download started: $fileName')),
      );
    }

    try {
      final path = await _downloadService.downloadFile(
        url: url,
        fileName: fileName,
        onProgress: (p) {
          store.updateDownload(item.id, status: 'downloading', progress: p);
        },
      );
      store.updateDownload(
        item.id,
        status: 'completed',
        progress: 1,
        savedPath: path,
      );
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Download complete: $fileName'),
            action: SnackBarAction(
              label: 'View',
              onPressed: () {
                Navigator.of(context).push(
                  MaterialPageRoute<void>(
                    builder: (_) => DownloadsScreen(store: store),
                  ),
                );
              },
            ),
          ),
        );
      }
    } catch (e) {
      store.updateDownload(item.id, status: 'failed');
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Download failed: $fileName')),
        );
      }
    }
  }

  Future<void> _goBack(BrowserTab tab) async {
    final controller = _controllers[tab.id];
    if (controller != null && await controller.canGoBack()) {
      await controller.goBack();
    } else if (mounted) {
      setState(() => _allowSystemPop = true);
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (mounted) {
          Navigator.of(context).maybePop();
        }
      });
    }
  }

  Future<void> _goForward(BrowserTab tab) async {
    final controller = _controllers[tab.id];
    if (controller != null && await controller.canGoForward()) {
      await controller.goForward();
    }
  }

  Future<void> _reload(BrowserTab tab) async {
    final controller = _controllers[tab.id];
    if (controller != null) {
      await controller.reload();
    } else {
      await _loadUrl(tab, tab.url);
    }
  }

  Future<void> _loadUrl(BrowserTab tab, String url) async {
    final normalized = UrlUtils.normalize(url);
    store.updateTabUrl(tab.id, normalized);
    store.updateTabProgress(tab.id, 0, loading: true);
    _addressController.text = normalized;

    final controller = _controllers[tab.id];
    if (controller != null) {
      await controller.loadUrl(
        urlRequest: URLRequest(url: WebUri(normalized)),
      );
    }
  }

  void _submitAddress(BrowserTab tab, String value) {
    final normalized = UrlUtils.normalize(value);
    _addressFocusNode.unfocus();
    if (normalized == tab.url) return;
    _loadUrl(tab, normalized);
  }

  void _toggleBookmark(BrowserTab tab) {
    final added = store.toggleBookmark(tab.url, tab.title);
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(added ? 'Bookmark added' : 'Bookmark removed'),
      ),
    );
  }

  Future<void> _shareCurrent(BrowserTab tab) async {
    try {
      await Share.share('${tab.title}\n${tab.url}');
    } catch (_) {
      // Share sheet band ho gaya to kuch karna zaroori nahi.
    }
  }

  void _showTabsSheet(BuildContext context) {
    showModalBottomSheet<void>(
      context: context,
      showDragHandle: true,
      builder: (sheetContext) {
        return ListenableBuilder(
          listenable: store,
          builder: (context, _) {
            return SafeArea(
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: <Widget>[
                  const ListTile(
                    leading: Icon(Icons.tab),
                    title: Text('Open tabs'),
                  ),
                  Flexible(
                    child: ListView.builder(
                      shrinkWrap: true,
                      itemCount: store.tabs.length,
                      itemBuilder: (context, index) {
                        final tab = store.tabs[index];
                        final isActive = tab.id == store.activeTabId;
                        return ListTile(
                          leading: Icon(
                            tab.isIncognito
                                ? Icons.visibility_off
                                : Icons.language,
                            color: tab.isIncognito
                                ? Colors.purple.shade300
                                : null,
                          ),
                          title: Text(
                            tab.title,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                          subtitle: Text(
                            tab.url,
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                          ),
                          selected: isActive,
                          trailing: IconButton(
                            icon: const Icon(Icons.close),
                            tooltip: 'Close tab',
                            onPressed: () {
                              _controllers.remove(tab.id);
                              store.closeTab(tab.id);
                            },
                          ),
                          onTap: () {
                            Navigator.of(sheetContext).pop();
                            store.setActiveTab(tab.id);
                          },
                        );
                      },
                    ),
                  ),
                  const Divider(height: 1),
                  Row(
                    children: <Widget>[
                      Expanded(
                        child: TextButton.icon(
                          icon: const Icon(Icons.add),
                          label: const Text('New tab'),
                          onPressed: () {
                            Navigator.of(sheetContext).pop();
                            store.newTab();
                          },
                        ),
                      ),
                      Expanded(
                        child: TextButton.icon(
                          icon: const Icon(Icons.visibility_off),
                          label: const Text('Incognito'),
                          onPressed: () {
                            Navigator.of(sheetContext).pop();
                            store.newTab(incognito: true);
                          },
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            );
          },
        );
      },
    );
  }

  void _showMenu(BuildContext context, BrowserTab tab) {
    showModalBottomSheet<void>(
      context: context,
      showDragHandle: true,
      builder: (sheetContext) {
        return SafeArea(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: <Widget>[
              ListTile(
                leading: const Icon(Icons.add),
                title: const Text('New tab'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  store.newTab();
                },
              ),
              ListTile(
                leading: const Icon(Icons.visibility_off),
                title: const Text('New incognito tab'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  store.newTab(incognito: true);
                },
              ),
              ListTile(
                leading: const Icon(Icons.history),
                title: const Text('History & bookmarks'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => LibraryScreen(
                        store: store,
                        onOpenUrl: (url) =>
                            store.openUrl(url, newTab: true),
                      ),
                    ),
                  );
                },
              ),
              ListTile(
                leading: const Icon(Icons.download),
                title: const Text('Downloads'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => DownloadsScreen(store: store),
                    ),
                  );
                },
              ),
              ListTile(
                leading: const Icon(Icons.stars),
                title: const Text('Earn rewards'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => RewardsScreen(store: store),
                    ),
                  );
                },
              ),
              ListTile(
                leading: Icon(
                  _desktopMode ? Icons.smartphone : Icons.desktop_windows,
                ),
                title: Text(_desktopMode ? 'Mobile site' : 'Desktop site'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  setState(() {
                    _desktopMode = !_desktopMode;
                    _webViewEpoch++;
                  });
                  ScaffoldMessenger.of(context).showSnackBar(
                    SnackBar(
                      content: Text(
                        _desktopMode
                            ? 'Desktop site mode on'
                            : 'Mobile site mode on',
                      ),
                    ),
                  );
                },
              ),
              ListTile(
                leading: const Icon(Icons.link),
                title: const Text('Copy link'),
                onTap: () async {
                  Navigator.of(sheetContext).pop();
                  await Clipboard.setData(ClipboardData(text: tab.url));
                  if (context.mounted) {
                    ScaffoldMessenger.of(context).showSnackBar(
                      const SnackBar(content: Text('Link copied')),
                    );
                  }
                },
              ),
              ListTile(
                leading: const Icon(Icons.share),
                title: const Text('Share page'),
                onTap: () {
                  Navigator.of(sheetContext).pop();
                  _shareCurrent(tab);
                },
              ),
            ],
          ),
        );
      },
    );
  }
}
