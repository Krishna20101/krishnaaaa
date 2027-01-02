import 'package:flutter_test/flutter_test.dart';
import 'package:example_browser/src/app_config.dart';
import 'package:example_browser/src/url_utils.dart';

void main() {
  group('UrlUtils.normalize', () {
    test('empty input goes home', () {
      expect(UrlUtils.normalize(''), AppConfig.homeUrl);
      expect(UrlUtils.normalize('   '), AppConfig.homeUrl);
    });

    test('full URL stays as-is', () {
      expect(
        UrlUtils.normalize('https://example.com/page?q=1'),
        'https://example.com/page?q=1',
      );
    });

    test('bare domain gets https prefix', () {
      expect(UrlUtils.normalize('google.com'), 'https://google.com');
      expect(UrlUtils.normalize('www.youtube.com/watch?v=x'),
          'https://www.youtube.com/watch?v=x');
    });

    test('plain words become a Google search', () {
      final result = UrlUtils.normalize('flutter tutorial');
      expect(result, startsWith('https://www.google.com/search?q='));
      expect(result, contains('flutter+tutorial'));
    });
  });

  group('UrlUtils helpers', () {
    test('title comes from host', () {
      expect(UrlUtils.titleForUrl('https://www.bbc.com/news'), 'bbc.com');
      expect(UrlUtils.titleForUrl('about:blank'), 'New Tab');
    });

    test('web url detection', () {
      expect(UrlUtils.isWebUrl('https://example.com'), isTrue);
      expect(UrlUtils.isWebUrl('tel:+911234567890'), isFalse);
    });

    test('filename sanitizing', () {
      expect(UrlUtils.sanitizeFileName('a/b:c?.pdf'), 'a_b_c_.pdf');
      expect(UrlUtils.sanitizeFileName(''), 'download');
      expect(
        UrlUtils.fileNameFromUrl('https://x.com/files/report.pdf', null),
        'report.pdf',
      );
    });
  });
}

