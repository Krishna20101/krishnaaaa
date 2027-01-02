import 'package:flutter/foundation.dart';

import 'app_config.dart';
import 'models.dart';
import 'storage_service.dart';
import 'url_utils.dart';

/// Poore app ka shared state: tabs, history, bookmarks, downloads aur coins.
/// Koi paid state-management package nahi — Flutter ka apna ChangeNotifier.
class BrowserStore extends ChangeNotifier {
  BrowserStore(this._storage);

  final StorageService _storage;

  final List<BrowserTab> _tabs = <BrowserTab>[];
  String? _activeTabId;
  final List<HistoryItem> _history = <HistoryItem>[];
  final List<BookmarkItem> _bookmarks = <BookmarkItem>[];
  final List<DownloadItem> _downloads = <DownloadItem>[];

  int _coins = 0;
  bool _isPremium = false;
  String _inviteCode = 'EXA000000';
  String? _referredBy;
  String? _lastCheckInDate;
  bool _isOnline = true;
  bool _initialized = false;

  List<BrowserTab> get tabs => List<BrowserTab>.unmodifiable(_tabs);
  List<HistoryItem> get history => List<HistoryItem>.unmodifiable(_history);
  List<BookmarkItem> get bookmarks =>
      List<BookmarkItem>.unmodifiable(_bookmarks);
  List<DownloadItem> get downloads =>
      List<DownloadItem>.unmodifiable(_downloads);
  int get coins => _coins;
  bool get isPremium => _isPremium;
  String get inviteCode => _inviteCode;
  String? get referredBy => _referredBy;
  bool get isOnline => _isOnline;
  bool get isInitialized => _initialized;
  bool get hasCheckedInToday =>
      _lastCheckInDate != null && _lastCheckInDate == UrlUtils.todayKey();

  BrowserTab get activeTab {
    if (_tabs.isEmpty) {
      throw StateError('No browser tab exists yet');
    }
    return _tabs.firstWhere(
      (t) => t.id == _activeTabId,
      orElse: () => _tabs.first,
    );
  }

  String get activeTabId => activeTab.id;

  Future<void> init() async {
    final savedTabs = await _storage.loadTabs();
    final savedActiveId = await _storage.loadActiveTabId();
    final savedHistory = await _storage.loadHistory();
    final savedBookmarks = await _storage.loadBookmarks();
    final savedDownloads = await _storage.loadDownloads();

    _tabs
      ..clear()
      ..addAll(savedTabs);
    if (_tabs.isEmpty) {
      _tabs.add(BrowserTab.home(_newId()));
    }

    _activeTabId = _tabs.any((t) => t.id == savedActiveId)
        ? savedActiveId
        : _tabs.first.id;
    _history
      ..clear()
      ..addAll(savedHistory);
    _bookmarks
      ..clear()
      ..addAll(savedBookmarks);
    _downloads
      ..clear()
      ..addAll(savedDownloads);
    _coins = await _storage.loadCoins();
    _isPremium = await _storage.loadIsPremium();
    _inviteCode = await _storage.loadInviteCode();
    _referredBy = await _storage.loadReferredBy();
    _lastCheckInDate = await _storage.loadLastCheckInDate();
    _initialized = true;
    notifyListeners();
  }

  void setOnline(bool online) {
    if (_isOnline == online) return;
    _isOnline = online;
    notifyListeners();
  }

  void setActiveTab(String id) {
    if (!_tabs.any((t) => t.id == id)) return;
    _activeTabId = id;
    _storage.saveActiveTabId(id);
    notifyListeners();
  }

  /// Naya tab kholta hai. Agar [newTab] false hai to active tab me hi
  /// URL load hota hai.
  BrowserTab openUrl(
    String input, {
    bool newTab = true,
    bool incognito = false,
  }) {
    final url = UrlUtils.normalize(input);

    if (!newTab && _tabs.isNotEmpty) {
      final tab = activeTab;
      tab
        ..url = url
        ..title = UrlUtils.titleForUrl(url)
        ..progress = 0
        ..isLoading = true;
      _activeTabId = tab.id;
      _persistTabs();
      notifyListeners();
      return tab;
    }

    final tab = BrowserTab(
      id: _newId(),
      title: UrlUtils.titleForUrl(url),
      url: url,
      kind: incognito ? BrowserTabKind.incognito : BrowserTabKind.normal,
      isLoading: true,
    );
    _tabs.add(tab);
    _activeTabId = tab.id;
    _storage.saveActiveTabId(tab.id);
    _persistTabs();
    notifyListeners();
    return tab;
  }

  BrowserTab newTab({bool incognito = false}) {
    final tab = BrowserTab.home(_newId(), incognito: incognito);
    _tabs.add(tab);
    _activeTabId = tab.id;
    _storage.saveActiveTabId(tab.id);
    _persistTabs();
    notifyListeners();
    return tab;
  }

  void closeTab(String id) {
    final index = _tabs.indexWhere((t) => t.id == id);
    if (index < 0) return;

    final wasActive = _activeTabId == id;
    _tabs.removeAt(index);

    if (_tabs.isEmpty) {
      _tabs.add(BrowserTab.home(_newId()));
    }
    if (wasActive) {
      _activeTabId = _tabs.first.id;
      _storage.saveActiveTabId(_activeTabId!);
    }
    _persistTabs();
    notifyListeners();
  }

  void updateTabUrl(String id, String url) {
    final tab = _tabById(id);
    if (tab == null || tab.url == url) return;
    tab.url = url;
    if (tab.title == 'New Tab' || tab.title.isEmpty) {
      tab.title = UrlUtils.titleForUrl(url);
    }
    _persistTabs();
    notifyListeners();
  }

  void updateTabTitle(String id, String? title) {
    final tab = _tabById(id);
    if (tab == null || title == null || title.trim().isEmpty) return;
    if (tab.title == title) return;
    tab.title = title.trim();
    _persistTabs();
    notifyListeners();
  }

  void updateTabProgress(String id, int progress, {bool? loading}) {
    final tab = _tabById(id);
    if (tab == null) return;
    final clamped = progress.clamp(0, 100);
    final isLoading = loading ?? clamped < 100;
    if (tab.progress == clamped && tab.isLoading == isLoading) return;
    tab
      ..progress = clamped
      ..isLoading = isLoading;
    notifyListeners();
  }

  void addHistory(String url, String title, {required bool incognito}) {
    if (incognito || !UrlUtils.isWebUrl(url)) return;
    if (_history.isNotEmpty && _history.first.url == url) return;

    _history.insert(
      0,
      HistoryItem(
        title: title.trim().isEmpty ? UrlUtils.titleForUrl(url) : title.trim(),
        url: url,
        visitedAt: DateTime.now(),
      ),
    );
    if (_history.length > 150) {
      _history.removeRange(150, _history.length);
    }
    _storage.saveHistory(_history);
    notifyListeners();
  }

  void removeHistoryAt(int index) {
    if (index < 0 || index >= _history.length) return;
    _history.removeAt(index);
    _storage.saveHistory(_history);
    notifyListeners();
  }

  void clearHistory() {
    _history.clear();
    _storage.saveHistory(_history);
    notifyListeners();
  }

  bool isBookmarked(String url) => _bookmarks.any((b) => b.url == url);

  /// Bookmark add kare to true, remove kare to false return karta hai.
  bool toggleBookmark(String url, String title) {
    final existingIndex = _bookmarks.indexWhere((b) => b.url == url);
    if (existingIndex >= 0) {
      _bookmarks.removeAt(existingIndex);
      _storage.saveBookmarks(_bookmarks);
      notifyListeners();
      return false;
    }

    _bookmarks.insert(
      0,
      BookmarkItem(
        title: title.trim().isEmpty ? UrlUtils.titleForUrl(url) : title.trim(),
        url: url,
        createdAt: DateTime.now(),
      ),
    );
    _storage.saveBookmarks(_bookmarks);
    notifyListeners();
    return true;
  }

  void removeBookmark(String url) {
    _bookmarks.removeWhere((b) => b.url == url);
    _storage.saveBookmarks(_bookmarks);
    notifyListeners();
  }

  DownloadItem addDownload(String url, String fileName, String? mimeType) {
    final item = DownloadItem(
      id: _newId(),
      url: url,
      fileName: UrlUtils.sanitizeFileName(fileName),
      mimeType: mimeType,
      status: 'queued',
      createdAt: DateTime.now(),
    );
    _downloads.insert(0, item);
    _storage.saveDownloads(_downloads);
    notifyListeners();
    return item;
  }

  void updateDownload(
    String id, {
    String? status,
    double? progress,
    String? savedPath,
  }) {
    final index = _downloads.indexWhere((d) => d.id == id);
    if (index < 0) return;
    _downloads[index] = _downloads[index].copyWith(
      status: status,
      progress: progress,
      savedPath: savedPath,
    );
    _storage.saveDownloads(_downloads);
    notifyListeners();
  }

  void removeDownload(String id) {
    _downloads.removeWhere((d) => d.id == id);
    _storage.saveDownloads(_downloads);
    notifyListeners();
  }

  void addCoins(int amount) {
    if (amount == 0) return;
    _coins += amount;
    if (_coins < 0) _coins = 0;
    _storage.saveCoins(_coins);
    notifyListeners();
  }

  void setPremium(bool value) {
    if (_isPremium == value) return;
    _isPremium = value;
    _storage.saveIsPremium(value);
    notifyListeners();
  }

  /// Daily check-in: roz pehli baar click karne par bonus coins milte hain.
  bool claimDailyCheckIn() {
    final today = UrlUtils.todayKey();
    if (_lastCheckInDate == today) return false;
    _lastCheckInDate = today;
    _storage.saveLastCheckInDate(today);
    addCoins(AppConfig.dailyBonusCoins);
    return true;
  }

  Future<void> setReferredBy(String code) async {
    final clean = code.trim().toUpperCase();
    if (clean.isEmpty || _referredBy != null) return;
    _referredBy = clean;
    await _storage.saveReferredBy(clean);
    notifyListeners();
  }

  Future<void> clearAllLocalData() async {
    await _storage.clearAllLocalData();
    _tabs.clear();
    _tabs.add(BrowserTab.home(_newId()));
    _activeTabId = _tabs.first.id;
    _history.clear();
    _bookmarks.clear();
    _downloads.clear();
    _coins = 0;
    _isPremium = false;
    _referredBy = null;
    _lastCheckInDate = null;
    _inviteCode = await _storage.loadInviteCode();
    notifyListeners();
  }

  BrowserTab? _tabById(String id) {
    for (final tab in _tabs) {
      if (tab.id == id) return tab;
    }
    return null;
  }

  void _persistTabs() {
    _storage.saveTabs(_tabs);
  }

  String _newId() =>
      DateTime.now().microsecondsSinceEpoch.toString() +
      (_tabs.length + _history.length + _downloads.length).toString();
}
