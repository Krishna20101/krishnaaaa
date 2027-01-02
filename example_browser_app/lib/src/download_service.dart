import 'dart:io';

import 'package:dio/dio.dart';
import 'package:path_provider/path_provider.dart';

import 'url_utils.dart';

class DownloadService {
  DownloadService();

  final Dio _dio = Dio(
    BaseOptions(
      followRedirects: true,
      maxRedirects: 5,
      receiveTimeout: const Duration(minutes: 10),
    ),
  );

  /// File ko app ke downloads folder me save karke uska path return karta hai.
  /// [onProgress] 0..1 ke beech progress deta hai.
  Future<String> downloadFile({
    required String url,
    required String fileName,
    required void Function(double progress) onProgress,
  }) async {
    final base = await getExternalStorageDirectory() ??
        await getApplicationDocumentsDirectory();
    final dir = Directory('${base.path}/Download/ExampleBrowser');
    if (!await dir.exists()) {
      await dir.create(recursive: true);
    }

    var safeName = UrlUtils.sanitizeFileName(fileName);
    var file = File('${dir.path}/$safeName');
    if (await file.exists()) {
      final dotIndex = safeName.lastIndexOf('.');
      final stamp = DateTime.now().millisecondsSinceEpoch.toString();
      if (dotIndex > 0 && dotIndex < safeName.length - 1) {
        safeName =
            '${safeName.substring(0, dotIndex)}_$stamp${safeName.substring(dotIndex)}';
      } else {
        safeName = '${safeName}_$stamp';
      }
      file = File('${dir.path}/$safeName');
    }

    await _dio.download(
      url,
      file.path,
      onReceiveProgress: (received, total) {
        if (total > 0) {
          onProgress((received / total).clamp(0.0, 1.0));
        }
      },
      options: Options(
        headers: <String, dynamic>{
          'User-Agent':
              'Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 '
              '(KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36',
        },
      ),
    );

    return file.path;
  }
}
