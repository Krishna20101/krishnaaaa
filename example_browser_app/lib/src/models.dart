enum BrowserTabKind { normal, incognito }

class BrowserTab {
  BrowserTab({
    required this.id,
    required this.title,
    required this.url,
    this.kind = BrowserTabKind.normal,
    this.isLoading = false,
    this.progress = 0,
  });

  final String id;
  String title;
  String url;
  final BrowserTabKind kind;
  bool isLoading;
  int progress;

  bool get isIncognito => kind == BrowserTabKind.incognito;

  factory BrowserTab.home(String id, {bool incognito = false}) {
    return BrowserTab(
      id: id,
      title: incognito ? 'Incognito' : 'New Tab',
      url: 'https://www.google.com',
      kind: incognito ? BrowserTabKind.incognito : BrowserTabKind.normal,
    );
  }

  Map<String, dynamic> toJson() => <String, dynamic>{
        'id': id,
        'title': title,
        'url': url,
        'kind': kind.name,
        'isLoading': isLoading,
        'progress': progress,
      };

  factory BrowserTab.fromJson(Map<String, dynamic> json) {
    return BrowserTab(
      id: json['id'] as String? ?? DateTime.now().microsecondsSinceEpoch.toString(),
      title: json['title'] as String? ?? 'New Tab',
      url: json['url'] as String? ?? 'https://www.google.com',
      kind: (json['kind'] as String?) == 'incognito'
          ? BrowserTabKind.incognito
          : BrowserTabKind.normal,
      isLoading: json['isLoading'] as bool? ?? false,
      progress: (json['progress'] as num?)?.toInt() ?? 0,
    );
  }
}

class HistoryItem {
  const HistoryItem({
    required this.title,
    required this.url,
    required this.visitedAt,
  });

  final String title;
  final String url;
  final DateTime visitedAt;

  Map<String, dynamic> toJson() => <String, dynamic>{
        'title': title,
        'url': url,
        'visitedAt': visitedAt.toIso8601String(),
      };

  factory HistoryItem.fromJson(Map<String, dynamic> json) {
    return HistoryItem(
      title: json['title'] as String? ?? 'Page',
      url: json['url'] as String? ?? '',
      visitedAt: DateTime.tryParse(json['visitedAt'] as String? ?? '') ??
          DateTime.now(),
    );
  }
}

class BookmarkItem {
  const BookmarkItem({
    required this.title,
    required this.url,
    required this.createdAt,
  });

  final String title;
  final String url;
  final DateTime createdAt;

  Map<String, dynamic> toJson() => <String, dynamic>{
        'title': title,
        'url': url,
        'createdAt': createdAt.toIso8601String(),
      };

  factory BookmarkItem.fromJson(Map<String, dynamic> json) {
    return BookmarkItem(
      title: json['title'] as String? ?? 'Bookmark',
      url: json['url'] as String? ?? '',
      createdAt: DateTime.tryParse(json['createdAt'] as String? ?? '') ??
          DateTime.now(),
    );
  }
}

class DownloadItem {
  const DownloadItem({
    required this.id,
    required this.url,
    required this.fileName,
    this.mimeType,
    this.status = 'queued',
    this.progress = 0,
    this.savedPath,
    required this.createdAt,
  });

  final String id;
  final String url;
  final String fileName;
  final String? mimeType;
  final String status; // queued | downloading | completed | failed
  final double progress; // 0..1
  final String? savedPath;
  final DateTime createdAt;

  bool get isCompleted => status == 'completed' && savedPath != null;

  DownloadItem copyWith({
    String? status,
    double? progress,
    String? savedPath,
  }) {
    return DownloadItem(
      id: id,
      url: url,
      fileName: fileName,
      mimeType: mimeType,
      status: status ?? this.status,
      progress: progress ?? this.progress,
      savedPath: savedPath ?? this.savedPath,
      createdAt: createdAt,
    );
  }

  Map<String, dynamic> toJson() => <String, dynamic>{
        'id': id,
        'url': url,
        'fileName': fileName,
        'mimeType': mimeType,
        'status': status,
        'progress': progress,
        'savedPath': savedPath,
        'createdAt': createdAt.toIso8601String(),
      };

  factory DownloadItem.fromJson(Map<String, dynamic> json) {
    return DownloadItem(
      id: json['id'] as String? ?? DateTime.now().microsecondsSinceEpoch.toString(),
      url: json['url'] as String? ?? '',
      fileName: json['fileName'] as String? ?? 'download',
      mimeType: json['mimeType'] as String?,
      status: json['status'] as String? ?? 'queued',
      progress: (json['progress'] as num?)?.toDouble() ?? 0,
      savedPath: json['savedPath'] as String?,
      createdAt: DateTime.tryParse(json['createdAt'] as String? ?? '') ??
          DateTime.now(),
    );
  }
}
