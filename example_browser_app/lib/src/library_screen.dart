import 'package:flutter/material.dart';

import 'browser_store.dart';

/// History + Bookmarks ki combined screen.
class LibraryScreen extends StatefulWidget {
  const LibraryScreen({super.key, required this.store, required this.onOpenUrl});

  final BrowserStore store;

  /// URL open karne ka callback. Browser ke andar se aaye ho to ye naya tab
  /// khol deta hai; language shell se aaye ho to browser screen push karta hai.
  final void Function(String url) onOpenUrl;

  @override
  State<LibraryScreen> createState() => _LibraryScreenState();
}

class _LibraryScreenState extends State<LibraryScreen> {
  int _tabIndex = 0;

  String _formatDate(DateTime date) {
    String two(int n) => n.toString().padLeft(2, '0');
    return '${two(date.day)}/${two(date.month)}/${date.year}  '
        '${two(date.hour)}:${two(date.minute)}';
  }

  Future<void> _confirmClearHistory() async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (dialogContext) => AlertDialog(
        title: const Text('History clear karein?'),
        content: const Text('Saari browsing history delete ho jayegi.'),
        actions: <Widget>[
          TextButton(
            onPressed: () => Navigator.of(dialogContext).pop(false),
            child: const Text('Cancel'),
          ),
          FilledButton(
            onPressed: () => Navigator.of(dialogContext).pop(true),
            child: const Text('Clear'),
          ),
        ],
      ),
    );
    if (ok == true) {
      widget.store.clearHistory();
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('History & Bookmarks'),
        actions: <Widget>[
          if (_tabIndex == 0 && widget.store.history.isNotEmpty)
            IconButton(
              tooltip: 'Clear history',
              icon: const Icon(Icons.delete_sweep),
              onPressed: _confirmClearHistory,
            ),
        ],
      ),
      body: ListenableBuilder(
        listenable: widget.store,
        builder: (context, _) {
          return Column(
            children: <Widget>[
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 12, 16, 8),
                child: SegmentedButton<int>(
                  segments: const <ButtonSegment<int>>[
                    ButtonSegment<int>(
                      value: 0,
                      icon: Icon(Icons.history),
                      label: Text('History'),
                    ),
                    ButtonSegment<int>(
                      value: 1,
                      icon: Icon(Icons.bookmark),
                      label: Text('Bookmarks'),
                    ),
                  ],
                  selected: <int>{_tabIndex},
                  onSelectionChanged: (selection) {
                    setState(() => _tabIndex = selection.first);
                  },
                ),
              ),
              Expanded(
                child: _tabIndex == 0 ? _buildHistory() : _buildBookmarks(),
              ),
            ],
          );
        },
      ),
    );
  }

  Widget _buildHistory() {
    final items = widget.store.history;
    if (items.isEmpty) {
      return const Center(
        child: Padding(
          padding: EdgeInsets.all(24),
          child: Text(
            'History khaali hai.\nJo website khologe wo yahan dikhegi.',
            textAlign: TextAlign.center,
          ),
        ),
      );
    }

    return ListView.builder(
      itemCount: items.length,
      itemBuilder: (context, index) {
        final item = items[index];
        return ListTile(
          leading: const Icon(Icons.language),
          title: Text(item.title, maxLines: 1, overflow: TextOverflow.ellipsis),
          subtitle: Text(
            '${item.url}\n${_formatDate(item.visitedAt)}',
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
          ),
          trailing: IconButton(
            tooltip: 'Remove',
            icon: const Icon(Icons.close),
            onPressed: () => widget.store.removeHistoryAt(index),
          ),
          onTap: () => widget.onOpenUrl(item.url),
        );
      },
    );
  }

  Widget _buildBookmarks() {
    final items = widget.store.bookmarks;
    if (items.isEmpty) {
      return const Center(
        child: Padding(
          padding: EdgeInsets.all(24),
          child: Text(
            'Koi bookmark nahi hai.\nBrowser me page kholkar bookmark icon dabao.',
            textAlign: TextAlign.center,
          ),
        ),
      );
    }

    return ListView.builder(
      itemCount: items.length,
      itemBuilder: (context, index) {
        final item = items[index];
        return ListTile(
          leading: const Icon(Icons.bookmark, color: Colors.amber),
          title: Text(item.title, maxLines: 1, overflow: TextOverflow.ellipsis),
          subtitle: Text(
            item.url,
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
          trailing: IconButton(
            tooltip: 'Remove bookmark',
            icon: const Icon(Icons.delete_outline),
            onPressed: () => widget.store.removeBookmark(item.url),
          ),
          onTap: () => widget.onOpenUrl(item.url),
        );
      },
    );
  }
}
