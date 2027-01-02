import 'dart:convert';
import 'dart:math';

import 'package:shared_preferences/shared_preferences.dart';

import 'app_config.dart';
import 'models.dart';

/// Saara local data (tabs, history, bookmarks, downloads, coins)
/// SharedPreferences me save karta hai.
///
/// Production version me yahi data Firebase (Auth + Firestore) par sync
/// hoga taaki user phone change kare to bhi data mile. Abhi ke liye app
/// bina kisi server ke poora chalta hai.
class StorageService {
  static const String _tabsKey = 'browser_tabs_v1';
  static const String _activeTabKey = 'active_tab_id_v1';
  static const String _historyKey = 'history_v1';
  static const String _bookmarksKey = 'bookmarks_v1';
  static const String _downloadsKey = 'downloads_v1';
  static const String _coinsKey = 'coin_balance_v1';
  static const String _premiumKey = 'is_premium_v1';
  static const String _inviteCodeKey = 'invite_code_v1';
  static const String _referredByKey = 'referred_by_v1';
  static const String _lastCheckInKey = 'last_check_in_v1';

  SharedPreferences? _prefs;

  Future<SharedPreferences> get _instance async {
    return _prefs ??= await SharedPreferences.getInstance();
  }

  Future<List<BrowserTab>> loadTabs() async {
    try {
      final prefs = await _instance;
      final raw = prefs.getStringList(_tabsKey) ?? const <String>[];
      return raw
          .map((s) => BrowserTab.fromJson(
              Map<String, dynamic>.from(jsonDecode(s) as Map)))
          .toList();
    } catch (_) {
      return <BrowserTab>[];
    }
  }

  Future<void> saveTabs(List<BrowserTab> tabs) async {
    final prefs = await _instance;
    // Incognito tabs privacy ke liye kabhi save nahi hote.
    final normalTabs =
        tabs.where((t) => !t.isIncognito).toList(growable: false);
    await prefs.setStringList(
      _tabsKey,
      normalTabs.map((t) => jsonEncode(t.toJson())).toList(),
    );
  }

  Future<String?> loadActiveTabId() async {
    final prefs = await _instance;
    return prefs.getString(_activeTabKey);
  }

  Future<void> saveActiveTabId(String id) async {
    final prefs = await _instance;
    await prefs.setString(_activeTabKey, id);
  }

  Future<List<HistoryItem>> loadHistory() async {
    try {
      final prefs = await _instance;
      final raw = prefs.getStringList(_historyKey) ?? const <String>[];
      return raw
          .map((s) => HistoryItem.fromJson(
              Map<String, dynamic>.from(jsonDecode(s) as Map)))
          .toList();
    } catch (_) {
      return <HistoryItem>[];
    }
  }

  Future<void> saveHistory(List<HistoryItem> items) async {
    final prefs = await _instance;
    await prefs.setStringList(
      _historyKey,
      items.map((e) => jsonEncode(e.toJson())).toList(),
    );
  }

  Future<List<BookmarkItem>> loadBookmarks() async {
    try {
      final prefs = await _instance;
      final raw = prefs.getStringList(_bookmarksKey) ?? const <String>[];
      return raw
          .map((s) => BookmarkItem.fromJson(
              Map<String, dynamic>.from(jsonDecode(s) as Map)))
          .toList();
    } catch (_) {
      return <BookmarkItem>[];
    }
  }

  Future<void> saveBookmarks(List<BookmarkItem> items) async {
    final prefs = await _instance;
    await prefs.setStringList(
      _bookmarksKey,
      items.map((e) => jsonEncode(e.toJson())).toList(),
    );
  }

  Future<List<DownloadItem>> loadDownloads() async {
    try {
      final prefs = await _instance;
      final raw = prefs.getStringList(_downloadsKey) ?? const <String>[];
      return raw
          .map((s) => DownloadItem.fromJson(
              Map<String, dynamic>.from(jsonDecode(s) as Map)))
          .toList();
    } catch (_) {
      return <DownloadItem>[];
    }
  }

  Future<void> saveDownloads(List<DownloadItem> items) async {
    final prefs = await _instance;
    await prefs.setStringList(
      _downloadsKey,
      items.map((e) => jsonEncode(e.toJson())).toList(),
    );
  }

  Future<int> loadCoins() async {
    final prefs = await _instance;
    return prefs.getInt(_coinsKey) ?? 0;
  }

  Future<void> saveCoins(int coins) async {
    final prefs = await _instance;
    await prefs.setInt(_coinsKey, coins);
  }

  Future<bool> loadIsPremium() async {
    final prefs = await _instance;
    return prefs.getBool(_premiumKey) ?? false;
  }

  Future<void> saveIsPremium(bool value) async {
    final prefs = await _instance;
    await prefs.setBool(_premiumKey, value);
  }

  Future<String> loadInviteCode() async {
    final prefs = await _instance;
    final existing = prefs.getString(_inviteCodeKey);
    if (existing != null && existing.isNotEmpty) return existing;

    const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    final random = Random();
    final suffix = List<String>.generate(
      6,
      (_) => alphabet[random.nextInt(alphabet.length)],
    ).join();
    final code = '${AppConfig.inviteCodePrefix}$suffix';
    await prefs.setString(_inviteCodeKey, code);
    return code;
  }

  Future<String?> loadReferredBy() async {
    final prefs = await _instance;
    return prefs.getString(_referredByKey);
  }

  Future<void> saveReferredBy(String code) async {
    final prefs = await _instance;
    await prefs.setString(_referredByKey, code);
  }

  Future<String?> loadLastCheckInDate() async {
    final prefs = await _instance;
    return prefs.getString(_lastCheckInKey);
  }

  Future<void> saveLastCheckInDate(String dateKey) async {
    final prefs = await _instance;
    await prefs.setString(_lastCheckInKey, dateKey);
  }

  Future<void> clearAllLocalData() async {
    final prefs = await _instance;
    await prefs.clear();
    _prefs = null;
  }
}
