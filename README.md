# 🔵 KRISHNA — Personal AI Voice Assistant

> **Tumhara phone. Tumhari awaaz.**
> Kotlin + Jetpack Compose · GitHub Actions se APK · koi server nahi.

---

## ⬇️ APK install

**https://github.com/Krishna20101/krishnaaaa/releases/latest**

`Krishna-vX.apk` download → tap → "Install unknown apps" allow → Install

---

## ✅ Abhi kya kaam karta hai

### 🎙️ Voice
- Hinglish speech-to-text (hi-IN), live transcription
- Mic tap-to-talk + **wake word "Krishna"** (beta)
- Auto loop: bol → samajh → jawab → awaaz

### 🗣️ Awaaz (TTS)
- **Edge neural** — Male `Madhur` *(default)* / Female `Swara` — free, koi key nahi
- **Phone TTS** — offline fallback, auto switch
- Speed control (−40%…+40%)

### 🧠 Dimaag
- Router: **Mercury → Gemini → Groq → OpenAI** (jo key hai wahi, fail ho to agla)
- Keys **Android Keystore** me encrypted (APK me 0 key)
- Memory: "yaad rakho …" + "kya yaad hai" + "bhool jao"
- Hinglish persona, chhote spoken answers

### 📱 Phone control (accessibility)
| Command | Kaam |
|---|---|
| "YouTube khol" / "insta chala" | App open (fuzzy naam matching) |
| "Torch on / band" | Flashlight |
| "Volume badha / kam / mute" | Volume |
| "Brightness kam karo" | Screen brightness (permission ke saath) |
| "Call karo Rahul ko" | Contacts → dialer |
| "WhatsApp par Rahul ko message bhejo ki …" | wa.me link — text prefilled |
| "7 baje ka alarm lagao" | Alarm set |
| "Screenshot le" / "Lock kar" | Accessibility global actions |
| "Home jao / peeche jao / recent apps" | Navigation |
| "X dabao" / "Y likho" | Click / type on screen |
| "Screen par kya likha hai" | Screen read |
| "Notification kya aaya" | WhatsApp/SMS/Telegram summary |
| "Battery kitna hai / time kya hai" | Local answers |

### 🧠 AI brain — Adaption Labs (naya default)
| Provider | Free tier | Notes |
|---|---|---|
| **Adaption Labs** ⭐ | **1250 credits** | OpenAI-compatible, `glm-5.3-flash` default, 25 req/min |
| Mercury | — | Fallback |
| Gemini / Groq / OpenAI | varies | Fallback |

- Base URL: `https://api.prod.adaptionlabs.ai/api/v1`
- Models (Settings me radio se choose karo): `glm-5.3-flash` (default, sasta + vision), `gemma-4-31b-it` (sabse sasta), `deepseek-v4.1-flash-1017`, `qwen3.5-397b`, `glm-5.2`
- Key kabhi APK me nahi — Settings me paste karo, Android Keystore se encrypt hoti hai

### ⏰ Reminders & notes
| Command | Kaam |
|---|---|
| "10 minute baad paani peene ke liye yaad dilana" | Alarm + notification |
| "reminders dikhao" / "reminder clear karo" | List / clear |
| "note likho XYZ" / "notes dikhao" / "notes mitao" | Notes |
| "briefing do" | Time + battery + reminders + notes + notifications |

### 🧠 Screen samajhna (AI)
- **"screen samjho"** / **"screen par kya ho raha hai"** → screen ka text padh ke AI se Hindi me explanation

### 🔄 Extra
- **WhatsApp auto-send** (Settings toggle) — send button khud dabata hai
- **Update checker** — naya APK aane par app me hi batata hai
- **Quick Settings tile** — notification shade se Krishna kholo

### 🛠️ Setup tab
Ek jagah permissions: mic, contacts, notifications, **accessibility**, notification access, modify system settings, battery unrestricted — OPPO/ColorOS tips ke saath. Plus recent actions ka audit log.

---

## 🔜 Aage

Phase 4-7: Vosk offline wake word, routines/automation, vision (screenshot → AI), downloads, widgets, offline mode, backup.

Pura plan: [`KRISHNA_SPEC_v2.md`](KRISHNA_SPEC_v2.md)

---

## 🏗️ Build

```
push → GitHub Actions → assembleDebug → GitHub Release (APK)
```
Local: `gradle assembleDebug`

Stack: Kotlin 2.0.21 · Compose Material3 · AGP 8.7.2 · Gradle 8.9 · JDK 17 · minSdk 26 / targetSdk 35

---

## 🔐 Security

- API keys sirf Settings me, `AndroidKeyStore` + AES-GCM se encrypted
- Firebase / service account JSON kabhi APK me nahi
- Sab data phone me (local-first), koi cloud sync nahi
- `.env`, `*.keystore`, `google-services.json` git-ignored
