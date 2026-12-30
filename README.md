# 🔵 KRISHNA — Personal AI Voice Assistant

> **Tumhara phone. Tumhari awaaz.**
> Ek personal Android assistant — Kotlin + Jetpack Compose, GitHub Actions se APK build.

---

## ⬇️ APK install (phone par)

1. Ye link kholo: **https://github.com/Krishna20101/krishnaaaa/releases/latest**
2. `Krishna-v0.X.apk` download karo
3. Phone me kholein → "Install unknown apps" allow karo → **Install**
4. App khulne par **Settings → Voice test** se awaaz check karo

---

## ✨ Abhi kya kaam karta hai (Phase 0)

| Feature | Status |
|---|---|
| HUD home screen (animated orb, glass cards) | ✅ |
| Settings — voice engine picker | ✅ |
| **Edge neural Hindi voice** — Male (Madhur) *default* / Female (Swara) | ✅ |
| **Phone TTS** — offline fallback (auto switch agar internet na ho) | ✅ |
| Speech speed control (−40% … +40%) | ✅ |
| Voice test (type karke suno) | ✅ |
| **GitHub Actions** — har push par APK + Release | ✅ |
| Wake word, mic, AI brain, phone control | 🔜 Phase 1-3 |

---

## 🗣️ Voice engines

| Engine | Type | Internet | Key |
|---|---|---|---|
| **Male · Madhur** (`hi-IN-MadhurNeural`) | Edge neural | Haan | ❌ |
| **Female · Swara** (`hi-IN-SwaraNeural`) | Edge neural | Haan | ❌ |
| **Phone TTS** | Android built-in | Nahi | ❌ |
| **Piper male/female** | On-device neural | Nahi | ❌ (Phase 2) |

Default = **Male**. Settings me jo tick karoge wahi chalega.
Edge fail ho jaye to app **khud** phone TTS par chala jata hai — kabhi chup nahi baithta.

---

## 🏗️ Tech stack

- **Kotlin 2.0.21** + **Jetpack Compose** (Material 3)
- AGP 8.7.2 · Gradle 8.9 · JDK 17 · minSdk 26 / targetSdk 35
- OkHttp (Edge TTS WebSocket) · DataStore · Coroutines
- Build: **GitHub Actions → APK → GitHub Release**

---

## 🔨 Build (CI)

Har push par `.github/workflows/build.yml` chalta hai:
```
assembleDebug → Krishna-v0.<run>.apk → GitHub Release
```

Local build (Android Studio me repo kholo — wrapper auto-generate ho jayega):
```bash
gradle assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔐 Security rules

- **API keys kabhi code me nahi** — Settings screen se paste hongi (`EncryptedSharedPreferences`)
- **Firebase service account JSON APK me nahi** — Auth + rules ya local-first
- `.env`, `*.keystore`, `google-services.json` git-ignored

---

## 📄 Docs

- [`KRISHNA_SPEC_v2.md`](KRISHNA_SPEC_v2.md) — pura spec, phases, security analysis
