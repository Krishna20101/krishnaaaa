import 'package:flutter/material.dart';

import 'src/app_config.dart';
import 'src/ad_service.dart';
import 'src/browser_store.dart';
import 'src/main_shell.dart';
import 'src/storage_service.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  await AdService.initialize();

  final store = BrowserStore(StorageService());
  await store.init();

  runApp(ExampleBrowserApp(store: store));
}

class ExampleBrowserApp extends StatelessWidget {
  const ExampleBrowserApp({super.key, required this.store});

  final BrowserStore store;

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: AppConfig.appName,
      debugShowCheckedModeBanner: false,
      themeMode: ThemeMode.dark,
      theme: ThemeData(
        useMaterial3: true,
        brightness: Brightness.dark,
        colorScheme: ColorScheme.fromSeed(
          seedColor: const Color(0xFFFF8A00),
          brightness: Brightness.dark,
        ),
        scaffoldBackgroundColor: const Color(0xFF0B0B0F),
        appBarTheme: const AppBarTheme(
          backgroundColor: Color(0xFF0B0B0F),
          foregroundColor: Colors.white,
          elevation: 0,
        ),
        cardTheme: CardThemeData(
          color: const Color(0xFF17171E),
          elevation: 0,
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
            side: const BorderSide(color: Color(0xFF26262E)),
          ),
        ),
        navigationBarTheme: const NavigationBarThemeData(
          backgroundColor: Color(0xFF111116),
          indicatorColor: Color(0xFFFF8A00),
        ),
      ),
      home: MainShell(store: store),
    );
  }
}
