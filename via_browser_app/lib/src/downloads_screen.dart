import 'dart:io';

import 'package:flutter/material.dart';
import 'package:open_filex/open_filex.dart';
import 'package:share_plus/share_plus.dart';

import 'browser_store.dart';
import 'models.dart';

class DownloadsScreen extends StatelessWidget {
  const DownloadsScreen({super.key, required this.store});

  final BrowserStore store;

  IconData _iconFor(String fileName) {
    final lower = fileName.toLowerCase();
    if (lower.endsWith('.pdf')) return Icons.picture_as_pdf;
    if (lower.endsWith('.mp3') || lower.endsWith('.wav') || lower.endsWith('.m4a')) {
      return Icons.audiotrack;
    }
    if (lower.endsWith('.mp4') ||
        lower.endsWith('.mkv') ||
        lower.endsWith('.webm') ||
        lower.endsWith('.mov')) {
      return Icons.play_circle_fill;
    }
    if (lower.endsWith('.jpg') ||
        lower.endsWith('.jpeg') ||
        lower.endsWith('.png') ||
        lower.endsWith('.webp')) {
      return Icons.image;
    }
    if (lower.endsWith('.zip') || lower.endsWith('.rar')) {
      return Icons.folder_zip;
    }
    if (lower.endsWith('.apk')) return Icons.android;
    return Icons.insert_drive_file;
  }

  String _statusText(DownloadItem item) {
    switch (item.status) {
      case 'downloading':
        final pct = (item.progress * 100).round();
        return 'Downloading… $pct%';
      case 'completed':
        return 'Completed';
      case 'failed':
        return 'Failed — tap again from browser page';
      default:
        return 'Queued';
    }
  }

  Future<void> _openFile(BuildContext context, DownloadItem item) async {
    final path = item.savedPath;
    if (path == null) return;
    final result = await OpenFilex.open(path);
    if (!context.mounted) return;
    if (result.type != ResultType.done) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('File nahi khul payi: ${result.message}')),
      );
    }
  }

  Future<void> _shareFile(DownloadItem item) async {
    final path = item.savedPath;
    if (path == null) return;
    try {
      await SharePlus.instance.share(
        ShareParams(
          files: <XFile>[XFile(path)],
          text: item.fileName,
        ),
      );
    } catch (_) {
      // User ne share cancel kiya to kuch nahi karna.
    }
  }

  Future<void> _deleteItem(BuildContext context, DownloadItem item) async {
    final path = item.savedPath;
    if (path != null) {
      try {
        await File(path).delete();
      } catch (_) {
        // File pehle se gayab ho to ignore karo.
      }
    }
    store.removeDownload(item.id);
    if (context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Download removed')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Downloads')),
      body: ListenableBuilder(
        listenable: store,
        builder: (context, _) {
          final items = store.downloads;
          if (items.isEmpty) {
            return const Center(
              child: Padding(
                padding: EdgeInsets.all(24),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: <Widget>[
                    Icon(Icons.download_done, size: 64),
                    SizedBox(height: 12),
                    Text(
                      'Abhi koi download nahi hai',
                      style: TextStyle(fontSize: 16, fontWeight: FontWeight.w600),
                    ),
                    SizedBox(height: 6),
                    Text(
                      'Browser me kisi file/link par tap karoge to download yahan dikhega.',
                      textAlign: TextAlign.center,
                    ),
                  ],
                ),
              ),
            );
          }

          return ListView.builder(
            itemCount: items.length,
            itemBuilder: (context, index) {
              final item = items[index];
              return Card(
                margin: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
                child: Padding(
                  padding: const EdgeInsets.all(12),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: <Widget>[
                      Row(
                        children: <Widget>[
                          Icon(_iconFor(item.fileName), size: 34),
                          const SizedBox(width: 12),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: <Widget>[
                                Text(
                                  item.fileName,
                                  maxLines: 2,
                                  overflow: TextOverflow.ellipsis,
                                  style: const TextStyle(
                                    fontWeight: FontWeight.w600,
                                  ),
                                ),
                                const SizedBox(height: 2),
                                Text(
                                  _statusText(item),
                                  style: Theme.of(context).textTheme.bodySmall,
                                ),
                              ],
                            ),
                          ),
                          IconButton(
                            tooltip: 'Delete',
                            icon: const Icon(Icons.delete_outline),
                            onPressed: () => _deleteItem(context, item),
                          ),
                        ],
                      ),
                      if (item.status == 'downloading' ||
                          item.status == 'queued') ...<Widget>[
                        const SizedBox(height: 10),
                        LinearProgressIndicator(
                          value:
                              item.progress <= 0 ? null : item.progress.clamp(0, 1),
                        ),
                      ],
                      if (item.isCompleted) ...<Widget>[
                        const SizedBox(height: 8),
                        Row(
                          children: <Widget>[
                            FilledButton.tonalIcon(
                              onPressed: () => _openFile(context, item),
                              icon: const Icon(Icons.open_in_new),
                              label: const Text('Open'),
                            ),
                            const SizedBox(width: 8),
                            OutlinedButton.icon(
                              onPressed: () => _shareFile(item),
                              icon: const Icon(Icons.share),
                              label: const Text('Share'),
                            ),
                          ],
                        ),
                      ],
                    ],
                  ),
                ),
              );
            },
          );
        },
      ),
    );
  }
}
