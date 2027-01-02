# 🔍 Clone Detector

Kisi site ka URL daalo — ye batayega ki site asal mein **kisi aur site ka clone**
to nahi hai (upar naya naam/logo, andar purana backend). Ye wahi tool hai jo
"site ka naam badla hua hai lekin data asal site se hi aata hai" wale case ko pakadta hai.

## Chalana kaise hai

Koi install nahi chahiye — sirf Python 3 chahiye:

```bash
cd clone_detector
python3 server.py
```

Phir browser mein **http://localhost:8000** kholo, site ka URL daalo, **Analyze** dabao.

Port badalne ke liye: `PORT=9000 python3 server.py`

## Ye kya-kya check karta hai

1. **Bahari domains (sabse bada clue)** — page ki HTML + uski JS/CSS files scan
   karke dekhta hai ki data/images/videos/APIs **kis domain se** aa rahe hain.
   Agar target site ke domain ke alawa koi aur domain backend ki tarah use ho
   raha hai, wahi asal site hone ka sabse strong signal hai.
2. **Same IP check** — target site aur bahari domain ka server IP ek hai to
   dono ek hi hosting par hain.
3. **AdSense / Analytics / GTM / FB Pixel IDs** — ye IDs print hote hain.
   Agar yehi ID kisi dusri site par bhi hai to dono ek hi owner ki hain.
4. **Favicon ka MD5 hash** — is hash ko [Shodan](https://shodan.io) / FOFA par
   search karne se same icon wali saari sites mil jati hain.
5. **crt.sh related subdomains** — public certificate logs se domain ka poora footprint.
6. **Generator tag / Title** — WordPress wagera ki pehchan.

Common CDN/service domains (cdnjs, googleapis, cloudflare... hazaaron sites use
karti hain) ko candidate nahi mana jata — wo alag se "CDN/SERVICE" mark hote hain.

## Limitations (sachai)

- Ye **static analysis** hai: page + JS/CSS files padhta hai. Agar koi site ka
  backend URL JavaScript ke andar runtime par banta hai (encrypted/obfuscated),
  wo miss ho sakta hai. Uske liye headless-browser (Puppeteer/Playwright) wala
  advanced version banaya ja sakta hai — Network tab wali jaanch.
- Agar clone bilkul fresh code se bana hai, saara data apni hosting par hai aur
  IDs naye hain ("smart clone"), to pakka proof nahi milega. Sirf design ki
  similarity dikhegi.
- Domain ka main domain approx tareeke se nikala jata hai (last 2 hisse),
  isliye `example.co.uk` jaise domains par thoda dhyaan dena.

## Tests

```bash
cd clone_detector
python3 -m unittest test_analyzer -v
```

Tests bina internet ke chalte hain: fixture HTML par pure functions + do local
servers (clone + original) par end-to-end detection.

## Files

| File | Kaam |
|---|---|
| `server.py` | Chhota web server (sirf stdlib) — UI serve karta hai, `/analyze` API deta hai |
| `analyzer.py` | Detection engine — saari jaanch yahin hai |
| `index.html` | Browser wala simple UI |
| `test_analyzer.py` | Offline tests |
