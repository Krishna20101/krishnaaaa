# Via Browser (Flutter) — Apna Version

Ye ek fresh Flutter Android browser app hai jo original Via Browser jaisi
features ke saath scratch se banaya gaya hai. Repo root par padi hui
extracted APK files ko chheda nahi gaya hai — ye saara code
`via_browser_app/` folder me hai.

## Features (v1)

- **Browser** — InAppWebView based browsing, address bar, search ya URL typing
- **Tabs** — multiple normal + incognito tabs, tab switcher sheet
- **Incognito** — alag purple mode, history save nahi hoti, tabs restart par gayab
- **History & Bookmarks** — local save, delete, clear-all
- **Downloads** — WebView download intercept karke file save, progress, Open/Share
- **Reels tab** — configured reels URL WebView me (abhi Instagram Reels)
- **Rewards** — coins wallet, daily bonus, rewarded ad (test ad), invite link share/copy, rate-app
- **Home-screen widget** — search bar + New tab / Incognito / Downloads shortcuts
- **Deep links** — `viabrowser://open` · `viabrowser://reels` · `viabrowser://incognito` · `viabrowser://downloads` · `viabrowser://rewards`
- **Offline detection** — internet band ho to banner + message
- **Default browser** — Settings se system default-browser screen khulti hai

## Run karne ke liye chahiye

- Flutter SDK **3.24+** (stable channel)
- Android Studio + Android SDK (API 34+), **Java 17**
- Ek Android phone ya emulator

```bash
cd via_browser_app
flutter pub get
flutter analyze
flutter run
```

Release AAB (Play Store upload ke liye):

```bash
flutter build appbundle --release
# output: build/app/outputs/bundle/release/app-release.aab
```

## ⚠️ Release se pehle zaroor badalne wali cheezein

Abhi app **test/demo mode** me hai taaki bina kisi account ke run ho jaye.
Play Store par publish karne se pehle:

1. **Package name** — Abhi `com.example.via_browser` hai.
   Apna unique package lagao, jaise `com.aapka-naam.via_browser`.
   Files: `android/app/build.gradle.kts` (`namespace` + `applicationId`),
   `lib/src/app_config.dart`, aur Kotlin folder ka path
   `android/app/src/main/kotlin/com/example/via_browser/`.
   Play Store par ek baar publish ho gaya to package name change nahi hota.

2. **AdMob IDs** — Abhi saare IDs Google ke **TEST IDs** hain.
   Apna AdMob account bana kar real IDs lagao:
   - App ID: `android/app/src/main/AndroidManifest.xml`
     (`com.google.android.gms.ads.APPLICATION_ID`)
   - Banner/Rewarded/Interstitial: `lib/src/app_config.dart`
   - Rewarded ad abhi `RewardsScreen` me use hota hai; banner Home + Reels + Rewards par hai.

3. **Signing (upload key)** — Abhi release build debug key se sign hota hai
   (Play Store isko accept nahi karega). Apna upload keystore banao aur
   `android/key.properties` lagao:

   ```properties
   storeFile=/path/to/upload-key.jdk
   keyAlias=upload
   storePassword=your-password
   keyPassword=your-password
   ```

   Phir `android/app/build.gradle.kts` ke `release` build type me
   `signingConfig = signingConfigs.getByName("release")` ke liye ek
   `release` signing config banao (Android Studio: *Build → Generate Signed App Bundle*
   bhi yehi kaam karta hai). **Keystore ko hamesha backup karke rakho — kho gaya to
   app update nahi kar paoge.**

4. **Firebase (login/wallet sync)** — Abhi saara data device par hi save hota hai
   (SharedPreferences). Login, cross-device coins, secure withdraw aur referral
   verification ke liye agla step Firebase hai:
   Firebase project banao → `flutterfire configure` chalao →
   Auth + Firestore + FCM lagao. Coins ka production balance server-side
   (Cloud Functions/Firestore rules) se verify hona chahiye — client-only
   balance user edit karke badha sakta hai.

5. **Domain + referral links** — `AppConfig.referralBaseUrl` me apna
   Firebase Hosting domain lagao (`https://your-project.web.app/r`).
   Universal links ke liye `.well-known/assetlinks.json` host karo aur
   Manifest me host + `android:autoVerify` update karo.

6. **Privacy Policy + support email** — Play Store ko privacy policy URL
   chahiye. `AppConfig.privacyPolicyUrl` aur `supportEmail` update karo,
   aur Play Console me Data Safety section bharo.

7. **Play Console fee** — Play Store par publish karne ke liye Google Play
   Developer account ka **$25 one-time** registration fee lagta hai.
   App banane/test karne ke liye ye abhi nahi chahiye.

## Project structure

```
lib/
  main.dart                  entry point, theme
  src/
    app_config.dart          package/AdMob/domain placeholders (release check-list)
    models.dart              BrowserTab, HistoryItem, BookmarkItem, DownloadItem
    storage_service.dart     SharedPreferences layer
    browser_store.dart       app state (tabs/history/bookmarks/downloads/coins)
    url_utils.dart           search-or-URL detection, filename helpers
    download_service.dart    Dio downloader
    ad_service.dart          AdMob rewarded ads
    banner_ad_widget.dart    banner ad
    browser_screen.dart      WebView browser (tabs, incognito, downloads)
    home_screen.dart         home + search + shortcuts
    reels_screen.dart        reels WebView tab
    rewards_screen.dart      wallet, daily bonus, invite & earn
    downloads_screen.dart    download list (open/share/delete)
    library_screen.dart      history & bookmarks
    settings_screen.dart     settings, default browser, privacy, data clear
    main_shell.dart          bottom nav + deep links + offline detection
android/
  app/src/main/kotlin/com/example/via_browser/
    MainActivity.kt          FlutterActivity + default-browser method channel
    ViaWidgetProvider.kt     home-screen widget
  app/src/main/res/          icons, widget layout/drawables, themes
assets/
  logo.png                   app logo (512x512)
```

## Notes

- **Coins/withdraw abhi demo hain:** balance device par save hota hai aur
  Withdraw button ek info dialog kholta hai. Real payout se pehle server
  verification, fraud checks aur payout partner (manual ya gateway) lagana hoga.
- **Reels abhi external URL hai:** apni khud ki reels feed/hosting lagani ho to
  `AppConfig.reelsUrl` badlo (ya baad me native video feed banao).
- Is workspace me Flutter/Android SDK available nahi tha, isliye `flutter analyze`
  /APK build yahan run nahi ho paya. Pehli baar apne system par
  `flutter pub get && flutter analyze` chala kar dekh lena — agar koi version
  conflict aaye to package versions `pubspec.yaml` me adjust ho jayenge.
