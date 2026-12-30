# 🤖 JARVIS — Personal Android Assistant (Spec v1.0)

> **Status:** Draft — aapke review ke liye. Ye code nahi, sirf plan hai.
> **Owner:** Krishna (personal use, sideload APK — Play Store nahi)

---

## 1. Vision

Phone me ek app jo **bolne se poora phone chalaye** — apps khole, call kare, message bheje,
notification padhe, notes yaad rakhe, internet se kaam kare. Hinglish samjhe, Hinglish me jawab de.
Sab kuch **free** chale — koi monthly server kharcha nahi.

**Ek line me:** *"Phone me baith ke, bol ke, sab kaam karwa lo."*

---

## 2. Final Decisions (jo aapne choose kiye)

| Decision | Choice |
|---|---|
| Platform | **Native Android (Kotlin + Jetpack Compose)** |
| Main power | **Phone control** (apps, call, SMS, WhatsApp, notification, volume, alarm) |
| Backend | **Koi server nahi** — key aap app ki Settings me paste karoge (APK me 0 key) |
| Voice | **Wake word "Hey Jarvis" + Tap to talk** dono |
| APK build | **GitHub Actions** → har push par APK → GitHub Release (phone se direct download) |
| Language | Hinglish / Hindi / English (mix samjhe) |
| Cost | ₹0 — free AI tiers + GitHub Actions free minutes |

---

## 3. Architecture

```
┌─────────────────────────── AAPKE PHONE ME ───────────────────────────┐
│                                                                       │
│  UI Layer (Jetpack Compose, Material 3 Dark/AMOLED)                   │
│   ├── Home: Jarvis orb + mic + quick actions                          │
│   ├── Chat: text + voice conversation, streaming reply                │
│   ├── Tasks / Notes / Reminders                                       │
│   └── Settings: API keys, voice, permissions, logs                    │
│                                                                       │
│  Voice Engine                                                         │
│   ├── Wake word: "Hey Jarvis" (Porcupine, foreground service)         │
│   ├── STT: Android on-device (hi-IN / en-IN) + Whisper fallback       │
│   └── TTS: Android TTS (Hindi + English), speed/pitch control         │
│                                                                       │
│  Brain Layer                                                          │
│   ├── Provider router: Gemini ⇄ Groq ⇄ OpenAI (fast → heavy)          │
│   ├── Tool/Function calling → phone actions                           │
│   ├── Memory: session + local long-term facts                         │
│   └── Offline fallback: rule-based commands (no internet bhi chale)   │
│                                                                       │
│  Action Layer (system access)                                         │
│   ├── AccessibilityService → apps kholna, tap, type, read screen      │
│   ├── NotificationListenerService → notifications padhna/summarize    │
│   ├── Intents → call, SMS, WhatsApp, alarm, camera, share             │
│   └── Device controls → volume, brightness, flashlight, WiFi/Bluetooth│
│                                                                       │
│  Data Layer                                                           │
│   ├── Room DB → notes, tasks, reminders, chat history, logs           │
│   ├── EncryptedSharedPreferences → API keys (APK me kabhi nahi)       │
│   └── WorkManager → reminders & scheduled automation                  │
│                                                                       │
└───────────────────────────────────────────────────────────────────────┘
        ▲  no backend — AI calls seedha phone se (HTTPS)
        │
┌───────┴──────────── GitHub ───────────────────────────────────────────┐
│  Push → Actions build → signed APK → GitHub Release (auto)            │
└───────────────────────────────────────────────────────────────────────┘
```

---

## 4. Feature Modules

### 4.1 🎙️ Voice Core
- **Wake word** — "Hey Jarvis" bolo, app background me sunti rahe (foreground service + notification)
- **Tap to talk** — mic button dabao, bolo
- **Continuous mode** — jawab ke baad 2 sec sunta rahe (bol ke interrupt kar sakte ho)
- **Barge-in** — Jarvis bol raha ho to bhi aap beech me bol ke rukwa sako
- **Hinglish STT** — "YouTube kholo", "Ammi ko call karo", "kal 7 baje uthana"
- **TTS** — natural Hindi voice, speed slider. Premium voice (ElevenLabs) optional
- **Silent mode** — sirf text me jawab (meeting me kaam aaye)

### 4.2 🧠 AI Brain
- **Multi-provider router** — Gemini Flash (default, fast) → Groq (turbo) → OpenAI (heavy)
- Auto-fallback: ek key fail/limit ho to dusra provider
- **Tool calling** — AI samjhe aur seedha phone action chalaye (arg extract kare)
- **Memory**
  - Short: current conversation
  - Long: "mera naam Krishna hai", "main Delhi me rehta hoon" → local DB me save
- **Voice profile** — polite Hinglish tone, chhote jawab (driving me kaam aaye)
- **Offline mode** — bina internet: "torch on", "alarm lagao", "camera kholo" sab chalega

### 4.3 📱 Phone Control (main power)
| Command | Kaise |
|---|---|
| "YouTube kholo" | App launch by name (fuzzy match) |
| "Ammi ko call karo" | Contact lookup → ACTION_CALL |
| "Rahul ko SMS bhejo ki main aa raha hoon" | SMS intent + voice text |
| "WhatsApp par ye message bhejo" | Intent prefill + auto-send (accessibility) |
| "Naya notification kya aaya?" | Notification listener → AI summary |
| "Volume 50% karo" / "Torch on" / "Brightness badhao" | Device controls |
| "Kal 6 baje uthana" | Alarm / WorkManager reminder |
| "Camera kholo aur photo lo" | Camera intent + shutter |
| "Screen par 'Login' dabao" | Accessibility tap-by-text |
| "Is app me mera naam type karo" | Accessibility set text |
| "Screenshot lo aur share karo" | MediaProjection |
| "Battery kitni hai?" / "Kitna data bacha?" | System stats |

> ⚠️ Accessibility permission **very powerful** hoti hai — isliye app me
> **app-lock (PIN/biometric)** aur ek **audit log** rahega ki kis waqt kya action chala.

### 4.4 ✅ Productivity
- **Notes** — bol ke likhwao, tag karo, search karo
- **To-do** — "task add karo X" / "aaj ke task dikhao", swipe complete
- **Reminders** — "1 ghante baad paani peene ka yaad dilana"
- **Daily briefing** — subah: aaj ke tasks + weather + notifications summary
- **Study mode** — PDF/material open karo, Jarvis padh ke sunaye (TTS)

### 4.5 🌐 Internet Tools
- **Web search** — Tavily / Serper / Brave key (jo aapke paas hai)
- **YouTube** — video search, MP3/video download (youtubedl-android lib)
- **Weather, news, translate, dictionary**
- **"Is link ka summary do"** — URL padh ke Hindi me bata de

### 4.6 ⚙️ Automation (Phase 6)
- **Custom routine** — "Jab main charger lagaun to Jarvis bole: aaj ke tasks…"
- **Voice macros** — ek command me 5 kaam
- **Widgets** — home screen par 4 quick action buttons

### 4.7 🎨 Personalization
- Dark AMOLED theme (accent color choose), Jarvis orb animation
- App name / icon / wake word (paid custom voice optional)
- **Key settings screen** — Gemini / Groq / OpenAI / search-key, har ek alag + "Test" button

### 4.8 🔒 Security
- API keys → `EncryptedSharedPreferences`, **APK me hardcoded kabhi nahi**
- App lock: PIN + biometric
- Sensitive command confirm: "call karne se pehle" ya "paise/personal" wale kaam par haan bolna
- Local-only data (koi cloud upload nahi)

---

## 5. Screens (9)

1. **Onboarding** — 4 step permission wizard (mic → notification → accessibility → battery whitelist)
2. **Home** — bada Jarvis orb, mic, 6 quick actions, last conversation
3. **Chat** — WhatsApp jaisa thread, voice bubbles, streaming text
4. **Tasks** — today / all / done tabs
5. **Notes** — list + voice note
6. **Reminders** — upcoming, repeat options
7. **Automation** (phase 6) — triggers + actions builder
8. **Settings** — keys, AI provider priority, TTS voice, wake word on/off, language mix
9. **Logs** — kaun sa action kab chala (audit), permission status health check

---

## 6. Build & Release (GitHub Actions)

**Repo structure**
```
krishnaaaa/
├── .github/workflows/android.yml     # APK build + release
├── app/                              # Kotlin app module
├── gradle/, build.gradle.kts, settings.gradle.kts
├── keystore/ (CI secrets se, repo me nahi)
└── JARVIS_SPEC.md
```

**Workflow `android.yml`**
1. Trigger: push on `main` + manual `workflow_dispatch`
2. Setup JDK 17 + Android SDK (runner me pehle se hota hai)
3. `./gradlew assembleDebug` → **debug APK** (turant test karne ke liye)
4. Optional: `assembleRelease` → signed via `KEYSTORE_BASE64`, `KEY_ALIAS`, `KEY_PASSWORD` secrets
5. Auto **GitHub Release** (`v1.0.<run_number>`) me APK upload → phone me link kholo → install
6. Fail ho to log summary comment

**Secrets (aap GitHub me daaloge, chat me nahi):**
`GEMINI_API_KEY` (optional, agar compile-time inject karna ho — warna app me paste), `KEYSTORE_BASE64`, `KEY_ALIAS`, `KEY_PASSWORD`, `STORE_PASSWORD`

---

## 7. Phases (roadmap)

| Phase | Kya banega | Aapko milega |
|---|---|---|
| **0** | Repo scaffold + Actions pipeline | Installable APK (splash + "Jarvis ready") — pipeline tested |
| **1** | Voice + AI chat + TTS Hinglish | Bol ke baat karna, jawab sunna |
| **2** | Phone control basics (app, call, SMS, WhatsApp, torch, alarm) | Asli "Jarvis" feel |
| **3** | Notification read + accessibility tap/type + screenshot | Phone poora control |
| **4** | Notes / tasks / reminders / daily briefing | Roz ka kaam |
| **5** | Internet tools (search, YouTube, weather) | Sab kaam ek jagah |
| **6** | Automation, widgets, memory, polish | Full Jarvis |

Har phase ke baad **naya APK** — aap phone par test karke batao, main next phase.

---

## 8. Risks / Dhyan dene wali baatein

1. **Accessibility + always-on mic = battery.** Solution: smart wake-word (screen off par low-power), settings me off switch.
2. **OEM killers** — Xiaomi/Realme/Vivo background app kill karte hain → onboarding me "battery optimization off" step + guide.
3. **Android 13+** me notification permission alag se maangna padta hai.
4. **WhatsApp auto-send** accessibility par depend karta hai — WhatsApp update se tut sakta hai (prefill hamesha chalega).
5. **Play Store nahi** — sideload hi, kyunki accessibility-based control Play policy ke against hai. Personal use ke liye bilkul theek.
6. **APK build sandbox me nahi hota** — GitHub Actions par hoga (jaisa aapne kaha). Main UI/logic ka preview yahan test karunga.

---

## 9. Open Questions (aapke jawab chahiye)

1. **AI keys kaun kaun se hain?** (sirf naam — value chat me nahi) → Gemini / Groq / OpenAI / Claude / ElevenLabs / Serper / Tavily?
2. **Wake word** — "Hey Jarvis" theek hai ya apna naam chahiye? (custom wake word paid hota hai)
3. **Jawab ki bhasha** — pure Hinglish bol ke, ya Hindi, ya English mix?
4. **App ka naam/icon** — "Jarvis" hi rakhein? (personal app, koi dikkat nahi)
5. **Sabse pehle kaun se 3 apps** control karne hain? (WhatsApp, YouTube, Instagram, Camera…)
6. **Aapka prompt** — bhejo, main is spec me merge karke improvements add kar dunga.
