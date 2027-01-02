import 'app_config.dart';

class UrlUtils {
  UrlUtils._();

  /// User ke typed text ko sahi URL me badal deta hai:
  /// - agar poora URL hai to wahi use karta hai
  /// - agar domain jaisa lagta hai (google.com) to https:// laga deta hai
  /// - warna Google search query bana deta hai
  static String normalize(String input) {
    final value = input.trim();
    if (value.isEmpty) return AppConfig.homeUrl;

    final parsed = Uri.tryParse(value);
    if (parsed != null && parsed.scheme.isNotEmpty && parsed.host.isNotEmpty) {
      return value;
    }

    if (value.startsWith('www.')) {
      return 'https://$value';
    }

    final looksLikeDomain =
        !value.contains(' ') && !value.contains('\t') && value.contains('.');
    if (looksLikeDomain) {
      return 'https://$value';
    }

    return 'https://www.google.com/search?q=${Uri.encodeQueryComponent(value)}';
  }

  static String titleForUrl(String url) {
    try {
      final uri = Uri.parse(url);
      if (uri.host.isNotEmpty) {
        return uri.host.replaceFirst('www.', '');
      }
      if (uri.scheme == 'about') return 'New Tab';
    } catch (_) {
      // Fall through to default title.
    }
    return 'New Tab';
  }

  static bool isWebUrl(String url) {
    final uri = Uri.tryParse(url);
    return uri != null && (uri.scheme == 'http' || uri.scheme == 'https');
  }

  static String fileNameFromUrl(String url, String? suggested) {
    final cleanSuggested = (suggested ?? '').trim();
    if (cleanSuggested.isNotEmpty && cleanSuggested != 'download') {
      return cleanSuggested;
    }

    try {
      final uri = Uri.parse(url);
      final segments = uri.pathSegments
          .where((s) => s.trim().isNotEmpty)
          .toList(growable: false);
      if (segments.isNotEmpty) {
        return Uri.decodeFull(segments.last);
      }
    } catch (_) {
      // Fall through to default file name.
    }
    return 'download';
  }

  static String sanitizeFileName(String name) {
    var result = name.replaceAll(RegExp(r'[\\/:*?"<>|]'), '_').trim();
    if (result.isEmpty || result == '.') result = 'download';
    return result;
  }

  static String todayKey([DateTime? date]) {
    final d = date ?? DateTime.now();
    final m = d.month.toString().padLeft(2, '0');
    final day = d.day.toString().padLeft(2, '0');
    return '${d.year}-$m-$day';
  }
}
