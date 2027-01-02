# Example Browser (Flutter) — Placeholder Project

Ye ek complete Flutter Android browser app project hai. Saare naam, logo,
package, version, domain aur IDs **placeholder/example** hain — release se
pehle sirf apni details lagani hain (zyadatar ek hi file me, neeche dekho).

## Features

- **Browser** — WebView browsing, search/address bar, back/forward/reload, home
- **Tabs** — multiple normal + incognito tabs, tab switcher (list) sheet
- **Incognito** — alag mode, history save nahi, tabs restart par gayab
- **History & Bookmarks** — save, open, delete, clear-all
- **Downloads** — WebView downloads intercept hokar progress ke saath save,
  Open / Share / Delete
- **Desktop site toggle** — browser menu se mobile/desktop user-agent switch
- **Reels tab** — configured URL app ke andar WebView me (abhi Instagram Reels;
  `AppConfig.reelsUrl`)
- **Rewards** — coins wallet, daily bonus, rewarded video ad, invite link
  share/copy, app rating, withdraw info (demo — production me server
  verification lagegi)
- **Ads (AdMob)** — Banner, Interstitial, Rewarded aur App Open formats,
  saare TEST IDs ke saath ready (release par real IDs)
- **Premium screen** — monthly/lifetime remove-ads plans (Play Billing
  products `AppConfig` me enable karne ke baad real purchase chalega)
- **Home-screen widget** — search bar + New tab / Incognito / Downloads
- **Deep links** — `examplebrowser://open` · `//reels` · `//incognito` ·
  `//downloads` · `//rewards` · `//premium`
- **Offline detection** — internet band ho to banner + message
- **Default browser** — Settings se system default-app screen
- **Clear cookies** — Settings se website cookies saaf

## Ek hi jagah edit karo — `lib/src/app_config.dart`

Naam, package placeholder, displayed version, deep-link scheme, support
email, privacy/terms URLs, referral domain, reels URL, user-agents, AdMob
IDs + ad switches, rewards rates, premium product IDs aur Firebase
placeholder values — sab isi ek file me hain.

Android ke sirf 2 hisse yahan se auto nahi hote, unhe bhi mila lena:
- Package/applicationId: `android/app/build.gradle.kts`
- AdMob App ID: `android/app/src/main/AndroidManifest.xml`

Firebase login/data-sync abhi **connection nahi hai** (app bina Firebase ke
poora chalta hai, data device par save hota hai). Baad me lagana ho to
`AppConfig` me Firebase placeholder fields bhari hui hain — wahi ek jagah
edit karke `firebase_core`/auth/firestore lagana hoga.

## Local run

Chahiye: Flutter **3.24+** (stable, latest best), Android Studio + SDK,
**Java 17**, ek Android phone/emulator.

```bash
cd example_browser_app
flutter pub get
flutter analyze
flutter run
```

## GitHub Actions se test APK

Repo root par `.github/workflows/build-test-apk.yml` hai (app folder se
alag). Ye workflow:

- `main` par push, `main` ke liye PR, ya manual **Run workflow** par chalta hai
- `flutter build apk --debug` karke **test APK** banata hai
- APK ko run ke **Artifacts** me `example-browser-test-apk` naam se upload
  karta hai — wahan se download karke phone par install/test kar sakte ho

Debug APK ka size release build se bada hota hai (debug runtime + saari
ABIs), isliye ye size me kaafi bada dikhega — ye normal hai. Play Store
release ke liye AAB banta hai, jiska per-device size Play optimize karta hai:

```bash
cd example_browser_app
flutter build appbundle --release
# output: build/app/outputs/bundle/release/app-release.aab
```

## Play Store release checklist

1. **Package name** — abhi `com.example.example_browser` placeholder hai.
   Apna unique package lagao (`build.gradle.kts` + `AppConfig` +
   Kotlin folder path). Publish ke baad package change nahi hota.
2. **AdMob real IDs** — App ID (Manifest) aur banner/interstitial/rewarded/
   app-open/native unit IDs (`AppConfig`) replace karo.
3. **Signing** — abhi release debug key se sign hota hai (Play accept nahi
   karega). Apna upload keystore banao, `android/key.properties` lagao aur
   release signing config set karo. Keystore hamesha backup rakho.
4. **Firebase (optional)** — login, cross-device wallet, secure referral aur
   real withdraw ke liye Firebase lagao; coins ka balance server-side verify
   hona chahiye. Abhi ye demo/local mode hai.
5. **Premium products** — Play Billing me monthly/lifetime products banao,
   phir `AppConfig.premiumPurchasesEnabled = true` aur sahi product IDs daalo.
6. **Domain/privacy** — apna hosting domain, privacy policy + terms URLs,
   support email lagao; universal links ke liye `assetlinks.json` setup karo.
7. **Play Console fee** — publish ke liye Google Play Developer account ka
   **$25 one-time** registration fee lagta hai.

## Project structure

```
lib/
  main.dart                  entry point + theme
  src/
    app_config.dart          ★ saari editable details (ek hi jagah)
    models.dart              tab/history/bookmark/download models
    storage_service.dart     local storage (SharedPreferences)
    browser_store.dart       app state + premium flag
    url_utils.dart           search-or-URL helpers
    download_service.dart    Dio downloader
    ad_service.dart          AdMob: rewarded + interstitial + app-open
    banner_ad_widget.dart    banner (premium par hide)
    browser_screen.dart      WebView browser (tabs/incognito/desktop/downloads)
    home_screen.dart         home, search, shortcuts
    reels_screen.dart        reels WebView tab
    rewards_screen.dart      wallet, bonus, invite & earn
    premium_screen.dart      premium plans (Play Billing)
    downloads_screen.dart    downloads list
    library_screen.dart      history & bookmarks
    settings_screen.dart     settings, default browser, cookies, data clear
    main_shell.dart          bottom nav, deep links, offline, ad triggers
android/app/src/main/kotlin/com/example/example_browser/
  MainActivity.kt            FlutterActivity + system method channel
  ExampleWidgetProvider.kt   home-screen widget provider
android/app/src/main/res/    icons, widget layout/drawables, themes
assets/logo.png              placeholder logo (512x512)
```

## Notes

- **Withdraw demo hai:** balance device par hai; production payout se pehle
  server verification, fraud checks aur payout setup chahiye hoga.
- **Reels abhi external URL hai:** apni reels feed lagani ho to
  `AppConfig.reelsUrl` badlo ya baad me native feed banao.
- Is workspace me Flutter/Android SDK available nahi tha, isliye build yahan
  nahi hua. Pehli baar local/GitHub Actions par `flutter pub get` +
  `flutter analyze` + build karke verify kar lena; version conflicts
  `pubspec.yaml` me adjust ho sakte hain.
