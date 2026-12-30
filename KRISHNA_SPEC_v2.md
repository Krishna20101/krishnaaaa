# 🔵 KRISHNA — Personal AI Voice Assistant · Spec v2.0

> **Ye document kya hai:** aapke diye gaye "Project Krishna" prompt ka **upgraded version**.
> Copy nahi — intent samajh ke, galtiyan theek ki, aur capability kaafi badhayi.
> **Status:** review ke liye. Code abhi nahi (aapke kehne par shuru karunga).
> **Purana `JARVIS_SPEC.md` is document se replace ho gaya hai.**

---

## 1. BRAND — 🚫 No spiritual, ✅ Tech / HUD

Aapne clearly bola: **Krishna naam aapka hai, god wala nahi.** To poora religious layer hata diya.

| Purane prompt me tha (hata diya) | Naya (final) |
|---|---|
| 🕉️ Om symbol, "divine" wording | ❌ Kuch bhi nahi — zero religious iconography |
| Gold (#FFD700) "Krishna/divine theme" | ❌ Gold nahi |
| Logo = religious placeholder | **"K" monogram + neural orb** (abstract, futuristic) |

### Naya design direction — "HUD"
```
Background   #05070A   deep space black
Primary      #00E5FF   electric cyan (JARVIS HUD feel)
Accent       #7C4DFF   violet
Surface      glass panels + 1px cyan glow border
Motion       rotating rings, live waveform, scanline sweep
Font         Space Grotesk / Inter
```

**Persona:** witty Hinglish dost — chhote jawab (2-3 line), seedha kaam ki baat.
Aapko **"Boss"** bolega (settings me badal sakte ho).
**Tagline:** *"Tumhara phone. Tumhari awaaz."*

---

## 2. Aapke prompt ka INTENT (jo mujhe samajh aaya)

1. Phone me **24x7 zinda** rehne wala assistant — sirf app nahi, ek *presence*
2. **"Hey Krishna"** bolo, turant ready (2-4 sec response)
3. **Mercury AI** = dimaag, **Fish Audio** = awaaz (robotic Android TTS nahi)
4. **Accessibility se poora phone control** — apps, WhatsApp, notifications
5. **Yaad rakhe** — naam, pasand, purani baatein (memory system)
6. **Action JSON** — AI sirf jawab na de, phone par kaam karwaye
7. **OPPO/ColorOS** handle kare (jo background apps maar deta hai)
8. Dark + futuristic UI, floating mic button, live status
9. **Complete code** — TODO nahi, chalne wala
10. **Hinglish**, "Boss" bole, chhote jawab

---

## 3. ⚠️ Aapke prompt me 12 problems — aur mera fix

| # | Problem (aapke prompt me) | Kyun kharab hai | Mera fix |
|---|---|---|---|
| 1 | `MERCURY_API_KEY` **Constants.java me hardcoded** | APK me key **plain text** — koi bhi nikaal ke padh lega, paisa ud jayega | **Settings screen** → `EncryptedSharedPreferences` (Keystore). APK me 0 key |
| 2 | `FISH_API_KEY` bhi hardcoded | Same | Same fix + "Test" button |
| 3 | **Firebase service account JSON APK me** | Ye **admin-level** access hai — poora DB koi control kar sakta hai. Sabse bada hole | **Firebase Auth + rules**, ya **local-first (Room)** + optional sync |
| 4 | `?auth={SECRET}` database secret | Legacy/insecure | Firebase **ID token** ya local-first |
| 5 | Wake word = **continuous SpeechRecognizer** | Android background me mic nahi deta; battery khatam; 30-60% hi chalta | **Porcupine/Vosk KWS** + duty-cycle. Tap-to-talk 100% |
| 6 | `Thread.sleep(2000)` se wait | Device speed se tut jata hai | **Event-driven wait** (element aane tak) + retry/backoff |
| 7 | **WiFi toggle** programmatic | Android 10+ me **blocked** — code chalta hi nahi | Settings panel + accessibility Quick Settings (permission ke saath) |
| 8 | `GLOBAL_ACTION_TAKE_SCREENSHOT` | Sirf **Android 11+**, shaky | MediaProjection fallback + version check |
| 9 | `GLOBAL_ACTION_LOCK_SCREEN` | Android 9+ only | Version check + DeviceAdmin fallback |
| 10 | Sab **Java**, koi UI framework nahi | Async/lifecycle bugs | **Kotlin + Compose** (aapne bola "jo sahi lage") |
| 11 | Workflow `contents: read` | APK Release me nahi, artifact me — phone se download mushkil | `contents: write` → **auto GitHub Release**, 1-tap install |
| 12 | Koi **confirm / undo / audit log** nahi | Galti se message chala jaye, pata na chale | Sensitive confirm + **audit log** + undo (jahan possible) |

---

## 4. ARCHITECTURE — Local-first

```
┌──────────────────────── AAPKA PHONE ─────────────────────────┐
│  UI (Compose · HUD)                                           │
│   Home · Chat · Memory · Routines · Settings · Logs · Stats    │
│                                                               │
│  Voice Engine    Wake word · Tap · VAD · Barge-in · Hinglish   │
│  Brain           Mercury → Gemini → Groq → OpenAI (fallback)   │
│                  Planner → Tool registry → Validator           │
│  Hands           Accessibility · NotificationListener ·         │
│                  Intents · MediaProjection · Vision            │
│  Voice Out       Fish Audio → ElevenLabs → Android TTS         │
│  Data            Room (local) · EncryptedPrefs (keys) ·        │
│                  Firebase (optional, default OFF)              │
└───────────────────────────────────────────────────────────────┘
                     │
                     ▼
       GitHub Actions → APK → GitHub Release
```

**Exec pipeline (har command ka safar):**
```
Voice/Text → Intent Parse → Plan → Tool Validate
  → [Sensitive? → "Confirm karo Boss?" → haan/nahi]
  → Execute (retry + wait-for-element)
  → Verify (kaam hua?)
  → Speak result + Audit log
```

---

## 5. FEATURE MAP — ✅ = aapke prompt se · ➕ = mera addition

### 5.1 🎙️ Voice
- ✅ Wake word "Hey Krishna" (variations), ✅ floating draggable mic, ✅ VAD, ✅ live transcript, ✅ Hinglish
- ➕ **Barge-in** — Jarvis bol raha ho to beech me bol ke rukwao
- ➕ **Continuous conversation** — jawab ke baad 3s sunta rahe (wake word dobara nahi)
- ➕ **Offline wake word**, ➕ **headset/Bluetooth** input, ➕ **Driving mode**

### 5.2 🧠 AI Brain
- ✅ Mercury AI, ✅ action JSON, ✅ context
- ➕ **Multi-provider router** (ek fail = dusra auto)
- ➕ **Streaming reply** — pehla shabd ~0.8s me
- ➕ **Offline rule engine** — net nahi to bhi torch/alarm/call chalega
- ➕ **Vision** — "screen par kya hai?", button dabana, form fill, **scam SMS detect**
- ➕ **Cost guard** — monthly token budget

### 5.3 🗣️ Voice Out
- ✅ Fish Audio (mp3 + queue), ✅ Android TTS fallback, ✅ mute / "chup ho ja"
- ➕ **Voice clone** (Fish reference_id — aapki apni awaaz ya preset)
- ➕ Speed/pitch slider, per-language voice, ➕ **Whisper mode** (raat me dheere), ➕ text-only mode

### 5.4 📱 Phone Control
- ✅ App open by name, ✅ Home/Back/Recents, ✅ type text, ✅ click button
- ✅ Volume/brightness/torch, ✅ screenshot, ✅ lock, ✅ call, ✅ alarm
- ➕ **Fuzzy matching** — "insta khol", "yt chala"
- ➕ **App search** device par (Hindi naam bhi)
- ➕ **Media control** — play/pause/next (koi bhi music app)
- ➕ Screen record, QR scan, file share
- ➕ **Storage cleanup** — bade files suggest, delete confirm ke saath
- ➕ Rotation lock / airplane / DND (jahan allow ho)
- ➕ Uninstall/disable helper (confirm ke saath)

### 5.5 💬 WhatsApp / Messaging
- ✅ Open → search contact → type → **send button multi-strategy click**
- ✅ Read incoming aloud, ✅ reply to last
- ➕ **Send verification** — bhejne ke baad chat me dikha? warna retry
- ➕ **Prefill vs auto-send** setting (default: confirm ke baad send)
- ➕ **Broadcast** — "teen doston ko same message"
- ➕ **SMS fallback** — WhatsApp na ho to SMS
- ➕ **Undo window** — 5s me "cancel" bola to delete try

### 5.6 🔔 Notifications
- ✅ Listen + filter (WhatsApp/SMS/Call/Telegram/Insta), ✅ read aloud
- ➕ **Priority triage** — OTP/spam/promo chup, sirf important bole
- ➕ **"Kya important aaya?"** — summary
- ➕ **Auto-reply rules** ("driving me hoon")
- ➕ **OTP auto-read + clipboard**
- ➕ Missed-call summary, spam call log

### 5.7 🧠 Memory
- ✅ Short-term (last 6-7) + summary + long-term facts
- ✅ Compression every 50 messages, ✅ Firebase structure
- ➕ **Local-first Room** — net ke bina bhi memory
- ➕ **Fact extraction** + **"mujhe bhool jao"** (delete)
- ➕ **Memory editor UI** — khud dekho/edit/delete (transparency)
- ➕ Preference learning (kaunse app/shortcut zyada) → suggestions
- ➕ **Token budget hard cap** (2000) — context overflow nahi

### 5.8 ⚙️ Automation (naya)
- ➕ **Routines** — Trigger (time/charger/WiFi/app khulna/notification) × Action chain
  - Example: *charger lagaya → DND on + "Good night Boss"*
- ➕ **Voice macros** — "office mode" = ek command me 6 kaam
- ➕ **Scheduled briefing** — subah 8 baje: tasks + weather + important notifications

### 5.9 📚 Study / Productivity (aapke purane repos se inspired)
- ➕ **PDF read aloud** ("ye chapter sunao"), ➕ **PDF summarize** (10 page → 5 line)
- ➕ **Translate** (English → Hindi), ➕ **Quiz banao** notes se
- ➕ Notes / To-do / Reminders (voice se), ➕ **Daily briefing**, ➕ **weekly stats**

### 5.10 🎬 Media & Downloads
- ✅ YouTube open/search/play/pause
- ➕ **MP3/video download** (youtubedl-android, quality choose)
- ➕ Music commands ("lofi chala", "next"), ➕ **gallery search** ("kal ki photos")
- ➕ **Clipboard actions** — "jo copy kiya wo padho / summarize / translate"

### 5.11 🛡️ Security (aapke prompt me nahi tha)
- ➕ Keys **APK me nahi** — settings me paste (Keystore encrypted)
- ➕ **App lock** (PIN + biometric) — accessibility app hai, zaroori
- ➕ **Sensitive confirm** — call/message/delete par "haan bolo"
- ➕ **Audit log** — kab kya action chala
- ➕ **Panic stop** — notification se ek tap me sab band
- ➕ **Local-only by default**, ➕ **crash log viewer**

### 5.12 🧩 Extras
- ➕ **Quick Settings tile**, ➕ **home screen widget** (4 shortcuts)
- ➕ **Update checker** — GitHub Release se naya APK, app me "update available"
- ➕ **Backup/Restore** — memory + settings JSON export
- ➕ **Multi-language** (Hindi/English/Hinglish auto-detect)
- ➕ **"Phir se karo"** — last command repeat
- ➕ **"Why did it fail?"** — kaunsa step toota (accessibility off? app nahi mila?)

---

## 6. TECH STACK (final)

| Layer | Choice | Kyun |
|---|---|---|
| Language | **Kotlin** (Java nahi) | Coroutines, null-safety, kam code |
| UI | **Jetpack Compose + Material 3** | HUD animations, dark theme |
| DI | Hilt | Services + ViewModels clean |
| Async | Coroutines + Flow | `Thread.sleep` ka khatma |
| HTTP | OkHttp + kotlinx.serialization | Fast + streaming |
| DB | **Room** + Firebase (optional) | Local-first = reliable |
| Prefs | DataStore + EncryptedSharedPreferences | Keys safe |
| Scheduling | WorkManager | Reminders, routines, briefing |
| Wake word | **Vosk** (free/offline) ya Porcupine | Dedicated engine |
| STT | Android SpeechRecognizer (hi-IN) + Whisper fallback | Free + accurate |
| Vision | Screenshot → Gemini/GPT vision | Screen samajhna |
| minSdk / targetSdk | **26 / 35** | Aapke prompt se match |

---

## 7. TOOL FRAMEWORK (switch-case nahi)

```kotlin
@Tool(
  name = "open_app",
  schema = """{"app": {"type":"string","required":true}}""",
  sensitivity = LOW,
  requireConfirm = false
)
suspend fun openApp(app: String): ToolResult
```

**Fayde:** AI ko JSON schema milta hai (galat action nahi), naya tool = 1 file,
har tool ka sensitivity level, execute ke baad **verify**, fail par structured error.

**~34 tools (Phase 2-3 tak):**
`open_app · close_app · search_app · tap_text · set_text · press_button · scroll · go_home · go_back · go_recents · call_contact · send_sms · whatsapp_send · whatsapp_read · read_notifications · set_volume · set_brightness · torch · wifi_panel · bluetooth_panel · dnd · airplane · screenshot · screen_record · lock_screen · play_media · youtube_search · download_media · clipboard_read · clipboard_write · time_date · battery_status · storage_status · open_settings_page`

---

## 8. WORKFLOW (aapke studyhelpernew se improved)

```yaml
name: Build APK
on:
  push: { branches: [main, "arena/**"] }
  workflow_dispatch:
permissions:
  contents: write            # ← Release ke liye (purane me read tha)
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - checkout
      - setup-java 17 (temurin)
      - gradle cache          # 2-3 min → ~40s
      - ./gradlew assembleDebug assembleRelease
      - sign release (secrets se keystore)
      - GitHub Release v1.<run_number> + APK + sha256
```

**Phone par bas ek link:** `github.com/Krishna20101/krishnaaaa/releases/latest` → tap → install.

---

## 9. PHASES

| Phase | Kya | Aapko milega |
|---|---|---|
| **0** | Scaffold + HUD home + Actions pipeline | Installable APK + Release link |
| **1** | Voice + Mercury + Fish Audio + chat UI | Bol ke baat, awaaz me jawab |
| **2** | 10 core tools (app, torch, volume, call, screenshot…) | Asli assistant feel |
| **3** | WhatsApp + notifications read/reply | Daily driver |
| **4** | Memory + settings + keys + audit log | Yaad rakhega, safe |
| **5** | Routines + briefing + offline engine | Automation |
| **6** | Vision + downloads + study mode + widgets | Full power |
| **7** | Polish, stats, backup, update checker | "Released" version |

---

## 10. JO MUJHE AAPSE CHAHIYE (3 cheezein)

1. **Wake word** — "Hey Krishna" ke liye **Vosk** (free, offline, custom phrase) ya **Porcupine** (super reliable, custom word **paid**)?
   → mera suggestion: **Vosk free** + "Hey Jarvis" (Porcupine free keyword) backup.
2. **Firebase** — aapke paas pehle se project hai (screenshot me `studyhelper-3...` dikha). Wahi optional sync ke liye use karein ya **bilkul local**?
   → mera suggestion: **local-first now**, Firebase baad me.
3. **Awaaz** — Fish Audio ka `reference_id` aapke paas hai? Wo **kiski awaaz** hai (aapki clone ya preset)?

---

## 11. RISKS (honest)

1. **ColorOS** background apps maarta hai → app **100% 24x7 nahi** ho sakta bina user settings (auto-start ON + recent lock + battery no-restriction). Setup wizard me step-by-step guide hoga.
2. **"0% TODO" ka dawa** realistic nahi — par har file compile-ready hogi aur har phase ka tested APK milega.
3. **WhatsApp automation** update se tut sakta hai → multi-strategy + verify + SMS fallback.
4. **Play Store** par allowed nahi (accessibility policy) — **sideload hi**, personal use ke liye theek.
5. **APK yahan build nahi hota** — Android SDK blocked hai. Build GitHub Actions par. Main logic/web-preview yahan test karunga, APK aap phone par.
