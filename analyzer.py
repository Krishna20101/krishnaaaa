"""
Clone Detector — static analysis engine.

Kisi site ka URL do to ye uske public pages/files padh kar signals
dhundta hai jo batate hain ki site asal mein kisi aur site ka clone
(naya naam/logo, purana backend) to nahi hai:

- Page + JS/CSS files mein mile hue bahari domains (backend/API/media)
- AdSense / Analytics / GTM / FB pixel IDs
- Favicon ka MD5 hash (same favicon = same owner ka strong clue,
  Shodan/FOFA par is hash se same icon wali sites mil jati hain)
- DNS IP match (target aur bahari domain ek hi server par hain?)
- crt.sh se related subdomains (best-effort)

Ye sirf Python standard library use karta hai — koi pip install nahi.
"""

import hashlib
import http.cookiejar
import json
import re
import socket
import threading
from collections import Counter, defaultdict
from urllib.parse import urljoin, urlparse
from urllib.request import HTTPCookieProcessor, Request, build_opener

USER_AGENT = (
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/124.0 Safari/537.36 CloneDetector/1.0"
)

# Ye domains "asal site" nahi hote — ye duniya bhar ki sites use karti hain
# (CDNs aur common services). Inhe candidate nahi mana jayega.
CDN_AND_SERVICES = (
    "googleapis.com",
    "gstatic.com",
    "google.com",
    "google-analytics.com",
    "googletagmanager.com",
    "doubleclick.net",
    "googlesyndication.com",
    "authority.net",
    "facebook.net",
    "connect.facebook.net",
    "cdnjs.cloudflare.com",
    "cloudflare.com",
    "cdn.jsdelivr.net",
    "unpkg.com",
    "bootstrapcdn.com",
    "amazonaws.com",
    "ajax.googleapis.com",
    "jquery.com",
    "fonts.googleapis.com",
    "fonts.gstatic.com",
    "sentry.io",
    "hotjar.com",
    "clarity.ms",
    "bat.bing.com",
    "w3.org",  # XML/SVG namespace (xmlns) — asal site kabhi nahi hota
    "schema.org",  # JSON-LD @context — asal site kabhi nahi hota
)

# Ye public platforms hain jahan har user ki site alag subdomain par hoti hai.
# In par registrable domain poora host hota hai (app.region.run.app),
# aur crt.sh ka result inke liye bekaar shor hota hai.
PUBLIC_SUFFIXES = {
    "run.app", "appspot.com", "firebaseapp.com", "web.app",
    "github.io", "vercel.app", "netlify.app", "herokuapp.com",
    "pages.dev", "workers.dev", "glitch.me", "replit.dev", "repl.co",
    "surge.sh", "now.sh",
}

# Har thread ka apna cookie jar — kuch sites cookie set karke aage badhti hain
# ("Cookie check" wale pages), bina cookie ke asal content hi nahi milta.
_thread_local = threading.local()


def _get_opener():
    if not hasattr(_thread_local, "opener"):
        jar = http.cookiejar.CookieJar()
        _thread_local.opener = build_opener(HTTPCookieProcessor(jar))
    return _thread_local.opener


URL_RE = re.compile(r"https?://[^\s\"'<>\)\]\}]+")
ADSENSE_RE = re.compile(r"ca-pub-\d{10,}")
GA_RE = re.compile(r"\bG-[A-Z0-9]{6,}\b")
UA_GA_RE = re.compile(r"\bUA-\d+-\d+\b")
GTM_RE = re.compile(r"\bGTM-[A-Z0-9]+\b")
FB_RE = re.compile(r"""fbq\(\s*['"]init['"]\s*,\s*['"](\d{10,})['"]""")


def fetch_bytes(url, max_bytes=1_500_000, timeout=8):
    """URL fetch karke (final_url, bytes) deta hai. Size cap ke saath."""
    req = Request(url, headers={"User-Agent": USER_AGENT, "Accept": "*/*"})
    with _get_opener().open(req, timeout=timeout) as resp:
        data = resp.read(max_bytes + 1)
        return resp.geturl(), data[:max_bytes]


def fetch_text(url, max_bytes=1_500_000, timeout=8):
    final_url, raw = fetch_bytes(url, max_bytes, timeout)
    return final_url, raw.decode("utf-8", errors="replace")


def domain_of(url):
    host = urlparse(url).hostname
    return host.lower() if host else ""


def registrable(host):
    """Host ka main domain (approx): api.example.com -> example.com.
    IP literals aur localhost apne aap hi rehte hain."""
    if not host:
        return ""
    host = host.lower()
    parts = host.split(".")
    if len(parts) == 4 and all(p.isdigit() for p in parts):
        return host  # IP literal
    if "." not in host:
        return host  # localhost wagera
    last_two = ".".join(parts[-2:])
    if last_two in PUBLIC_SUFFIXES:
        # Shared platform: har app ka apna poora host hota hai
        # (myapp.vercel.app, app.region.run.app, user.github.io).
        return host
    return ".".join(parts[-2:])


def is_shared_platform(host):
    """run.app / vercel.app jaisi shared hosting par hai? (in par crt.sh bekaar)"""
    if not host:
        return False
    parts = host.lower().split(".")
    return len(parts) >= 2 and ".".join(parts[-2:]) in PUBLIC_SUFFIXES


def is_cdn(host):
    return any(host == s or host.endswith("." + s) for s in CDN_AND_SERVICES)


def dns_ip(host):
    try:
        return socket.gethostbyname(host)
    except Exception:
        return None


def scan_domains(text, counter, sources, source_name):
    for url in URL_RE.findall(text):
        host = domain_of(url)
        if host:
            counter[host] += 1
            sources[host].add(source_name)


def find_ids(html):
    return {
        "adsense": sorted(set(ADSENSE_RE.findall(html))),
        "analytics_ga": sorted(set(GA_RE.findall(html))),
        "analytics_ua": sorted(set(UA_GA_RE.findall(html))),
        "gtm": sorted(set(GTM_RE.findall(html))),
        "fb_pixel": sorted(set(FB_RE.findall(html))),
    }


def analyze_html(html, base_url):
    title = ""
    m = re.search(r"<title[^>]*>(.*?)</title>", html, re.I | re.S)
    if m:
        title = re.sub(r"<[^>]+>", "", m.group(1)).strip()

    generator = ""
    m = re.search(
        r"""<meta[^>]+name=["']generator["'][^>]*content=["']([^"']+)""", html, re.I
    )
    if m:
        generator = m.group(1).strip()

    favicon = ""
    m = re.search(
        r"""<link[^>]+rel=["'][^"']*icon[^"']*["'][^>]*href=["']([^"']+)""", html, re.I
    )
    if not m:
        m = re.search(
            r"""<link[^>]+href=["']([^"']+)["'][^>]*rel=["'][^"']*icon""", html, re.I
        )
    if m:
        favicon = urljoin(base_url, m.group(1))

    assets = []
    for m in re.finditer(r"""<script[^>]+src=["']([^"']+)""", html, re.I):
        assets.append(urljoin(base_url, m.group(1)))
    for m in re.finditer(r"""<link[^>]+href=["']([^"']+)""", html, re.I):
        href = m.group(1)
        if ".css" in urlparse(href).path.lower():
            assets.append(urljoin(base_url, href))

    return {
        "title": title,
        "generator": generator,
        "favicon": favicon,
        "assets": assets,
    }


INTERSTITIAL_PHRASES = (
    "cookie check",
    "just a moment",
    "checking your browser",
    "enable javascript",
    "javascript is required",
    "please enable javascript",
    "verify you are human",
    "are you a robot",
    "attention required",
)


def looks_like_interstitial(title, html):
    """Page asal content hai ya bot/cookie-check wala darwaza?"""
    text = (title + " " + (html or "")[:6000]).lower()
    return any(phrase in text for phrase in INTERSTITIAL_PHRASES)


def crt_subdomains(domain):
    """crt.sh (public certificate logs) se domain ke related subdomains.
    Best-effort: fail ho to exception caller pakad lega."""
    url = f"https://crt.sh/?q=%25.{domain}&output=json"
    _, raw = fetch_bytes(url, max_bytes=3_000_000, timeout=6)
    entries = json.loads(raw.decode("utf-8", errors="replace"))
    names = set()
    for entry in entries:
        for line in str(entry.get("name_value", "")).splitlines():
            name = line.strip().lstrip("*.").lower()
            if name.endswith(domain):
                names.add(name)
    return sorted(names)[:100]


def analyze_url(raw_url, do_crt=True, asset_limit=12):
    url = (raw_url or "").strip()
    if not url:
        raise ValueError("URL khaali hai")
    if "://" not in url:
        url = "https://" + url

    errors = []
    try:
        final_url, html = fetch_text(url)
    except Exception as e:
        raise RuntimeError(f"Site khul nahi payi: {e}") from e

    page = analyze_html(html, final_url)

    counter = Counter()
    sources = defaultdict(set)
    scan_domains(html, counter, sources, "html")

    # JS/CSS files scan karo — asal backend ka URL aksar inmein chhupa hota hai
    scanned = 0
    for asset in page["assets"]:
        if scanned >= asset_limit:
            break
        path = urlparse(asset).path.lower()
        if not (path.endswith(".js") or path.endswith(".css")):
            continue
        try:
            _, text = fetch_text(asset, max_bytes=600_000, timeout=6)
        except Exception as e:
            errors.append(f"{asset} padh nahi paye: {e}")
            continue
        scanned += 1
        scan_domains(text, counter, sources, "js" if path.endswith(".js") else "css")

    target_host = domain_of(final_url)
    target_reg = registrable(target_host)
    target_ip = dns_ip(target_host)

    externals = []
    for host, count in counter.most_common():
        if registrable(host) == target_reg:
            continue  # apna hi domain/subdomain
        host_ip = dns_ip(host)
        externals.append(
            {
                "domain": host,
                "references": count,
                "sources": sorted(sources[host]),
                "is_cdn_or_service": is_cdn(host),
                "same_ip": bool(target_ip and host_ip and host_ip == target_ip),
                "ip": host_ip,
            }
        )

    candidate = next((e for e in externals if not e["is_cdn_or_service"]), None)

    favicon_info = None
    if page["favicon"]:
        try:
            _, raw = fetch_bytes(page["favicon"], max_bytes=300_000, timeout=6)
            favicon_info = {
                "url": page["favicon"],
                "md5": hashlib.md5(raw).hexdigest(),
                "size": len(raw),
            }
        except Exception as e:
            errors.append(f"Favicon nahi mila: {e}")

    ids = find_ids(html)

    subdomains = []
    is_ip_literal = target_reg.replace(".", "").isdigit()
    if (
        do_crt
        and target_reg
        and "." in target_reg
        and not is_ip_literal
        and not is_shared_platform(target_host)
    ):
        try:
            subdomains = crt_subdomains(target_reg)
        except Exception as e:
            errors.append(f"crt.sh se related domains nahi mile: {e}")

    signals = []
    interstitial = looks_like_interstitial(page["title"], html)
    if interstitial:
        signals.append(
            {
                "level": "info",
                "text": (
                    "Ye page bot/cookie-check ke peeche lagta hai "
                    f"(title: {page['title'] or '-'}). Static fetch ko asal content "
                    "nahi mila, isliye neeche ka result pakka nahi hai. Site ko "
                    "Chrome/browser mein kholkar asal content dekho — asal backend "
                    "wahi hoga jo browser mein load hota hai."
                ),
            }
        )
    elif scanned == 0 and not page["assets"]:
        signals.append(
            {
                "level": "info",
                "text": (
                    "Page par koi JS/CSS file nahi mili — ho sakta hai site poori "
                    "JavaScript se render hoti ho. Static tool uska runtime "
                    "backend nahi dekh sakta."
                ),
            }
        )
    if candidate:
        if candidate["same_ip"]:
            signals.append(
                {
                    "level": "strong",
                    "text": (
                        f"Target site aur {candidate['domain']} — dono ka server IP "
                        f"ek hi hai ({target_ip}). Matlab asal backend wahi hai, "
                        "upar sirf naam/logo badla hai."
                    ),
                }
            )
        if candidate["references"] >= 3:
            signals.append(
                {
                    "level": "strong",
                    "text": (
                        f"Site ka data {candidate['domain']} se aa raha hai "
                        f"({candidate['references']} references page/JS/CSS mein). "
                        "Ye asal backend ho sakta hai."
                    ),
                }
            )
        else:
            signals.append(
                {
                    "level": "medium",
                    "text": (
                        f"Ek bahari domain mila: {candidate['domain']} "
                        f"({candidate['references']} references). "
                        "Ye asal backend hai ya nahi, aur check karo."
                    ),
                }
            )
    for aid in ids["adsense"]:
        signals.append(
            {
                "level": "medium",
                "text": (
                    f"AdSense ID mila: {aid}. Agar yehi ID kisi aur site/app par "
                    "hai to dono ek hi owner ke hain — pakka proof."
                ),
            }
        )
    for aid in ids["analytics_ga"] + ids["analytics_ua"]:
        signals.append(
            {
                "level": "medium",
                "text": (
                    f"Analytics ID mila: {aid}. Dusri site par same ID mile "
                    "to dono same owner ki hain."
                ),
            }
        )
    for aid in ids["gtm"]:
        signals.append(
            {"level": "info", "text": f"Google Tag Manager ID: {aid}"}
        )
    for aid in ids["fb_pixel"]:
        signals.append(
            {
                "level": "medium",
                "text": (
                    f"Facebook Pixel ID: {aid}. Dusri site par same pixel "
                    "mile to dono same owner ki hain."
                ),
            }
        )
    if favicon_info:
        signals.append(
            {
                "level": "info",
                "text": (
                    f"Favicon MD5 hash: {favicon_info['md5']} — is hash ko "
                    "Shodan/FOFA par search karne se same icon wali saari "
                    "sites mil jayengi."
                ),
            }
        )
    if page["generator"]:
        signals.append(
            {"level": "info", "text": f"Generator tag: {page['generator']}"}
        )
    if subdomains:
        signals.append(
            {
                "level": "info",
                "text": (
                    f"crt.sh ke hisaab se {target_reg} ke {len(subdomains)} "
                    "related subdomains mile."
                ),
            }
        )
    if not candidate and not any(ids.values()):
        signals.append(
            {
                "level": "info",
                "text": (
                    "Koi bahari backend, ad ya analytics ID nahi mila. Ho sakta "
                    "hai site apna backend use karti ho (smart clone) ya ye "
                    "original hi ho."
                ),
            }
        )

    js_backed = bool(candidate) and (
        "js" in candidate["sources"] and candidate["references"] >= 2
    )
    if candidate and (
        candidate["same_ip"] or candidate["references"] >= 3 or js_backed
    ):
        verdict = f"Pakka clone signal mila — asal backend: {candidate['domain']}"
    elif interstitial:
        verdict = (
            "Pakka nahi keh sakte — site bot/cookie-check ke peeche hai, "
            "asal content fetch nahi hua"
        )
    elif candidate:
        verdict = (
            f"Ek bahari domain mila hai ({candidate['domain']}) — asal "
            "backend ho sakta hai, lekin pakka saboot nahi"
        )
    elif any(ids.values()):
        verdict = (
            "Kuch fingerprint signals mile hain — IDs ko dusri sites se "
            "compare karke pakka kar sakte ho"
        )
    else:
        verdict = "Pakka nahi keh sakte — koi strong clone signal nahi mila"

    return {
        "url": url,
        "final_url": final_url,
        "title": page["title"],
        "generator": page["generator"],
        "target_host": target_host,
        "target_ip": target_ip,
        "verdict": verdict,
        "candidate_original": candidate["domain"] if candidate else None,
        "interstitial": interstitial,
        "signals": signals,
        "ids": ids,
        "favicon": favicon_info,
        "external_domains": externals,
        "related_subdomains": subdomains,
        "scanned_assets": scanned,
        "errors": errors,
    }
