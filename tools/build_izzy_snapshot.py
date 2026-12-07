"""Generate the bundled IzzyOnDroid snapshot only from the index authenticated by
the signed entry (same trust flow as build_fdroid_snapshot.py).

Usage: python3 tools/build_izzy_snapshot.py <entry.json> <index-v2.json>

Before running, verify the entry.jar signer outside this script, e.g.:
  keytool -printcert -jarfile entry.jar   ->  SHA256 must equal PIN below
  jarsigner -verify entry.jar             ->  jar verified
The script itself refuses to proceed unless the index matches the signed
entry's sha256/size, mirroring RepoTrust on-device.
"""
import json, hashlib, re, sys, datetime
from pathlib import Path
from html.parser import HTMLParser

PIN = "3bf0d6abfeae2f401707b6d966be743bf0eee49c2561b9ba39073711f628937a"
BASE = "https://apt.izzysoft.de/fdroid/repo"
root = Path(__file__).resolve().parents[1]
entry = json.loads(Path(sys.argv[1]).read_text())
src = Path(sys.argv[2])
ref = entry["index"]
assert src.stat().st_size == ref["size"] and hashlib.sha256(src.read_bytes()).hexdigest() == ref["sha256"], "Index does not match signed entry"

class Text(HTMLParser):
    def __init__(self):
        super().__init__(); self.text = []
    def handle_data(self, t): self.text.append(t)
    def handle_starttag(self, t, a):
        if t in ("p", "br", "li"): self.text.append("\n")

def loc(o):
    if not isinstance(o, dict): return o or ""
    return next((o[l] for l in ["es", "es-ES", "en-US", "en-GB"] if l in o), next(iter(o.values()), ""))

apps = []
for pkg, raw in json.loads(src.read_text())["packages"].items():
    if not re.fullmatch(r"[A-Za-z0-9_]+(?:\.[A-Za-z0-9_]+)+", pkg): continue
    m = raw["metadata"]; versions = []
    for v in raw.get("versions", {}).values():
        f = v.get("file", {}); man = v.get("manifest", {}); pins = man.get("signer", {}).get("sha256", [])
        if v.get("releaseChannels") or not f.get("name", "").endswith(".apk") or not re.fullmatch("[a-f0-9]{64}", f.get("sha256", "")) or not pins or not 0 < f.get("size", 0) <= 500 * 1024**2: continue
        if m.get("preferredSigner") and m["preferredSigner"] not in pins: continue
        versions.append(v)
    if not versions: continue
    versions.sort(key=lambda v: v["manifest"].get("versionCode", 0), reverse=True)
    v = versions[0]; man = v["manifest"]; assets = []
    for a in versions[:16]:
        am = a["manifest"]; f = a["file"]
        if am.get("versionName") != man.get("versionName"): continue
        assets.append(dict(id=am["versionCode"], name=f["name"][1:], url=BASE + f["name"], size=f["size"], digest="sha256:" + f["sha256"], signers=am["signer"]["sha256"], package=pkg, abis=am.get("nativecode", []), minSdk=am.get("usesSdk", {}).get("minSdkVersion", 1), maxSdk=am.get("usesSdk", {}).get("maxSdkVersion", 10000)))
    desc = Text(); desc.feed(loc(m.get("description")))
    icon = loc(m.get("icon", {})); shots = loc(m.get("screenshots", {}).get("phone", {})) or []
    apps.append(dict(repo="izzy/" + pkg, package=pkg, source="izzy", addedAt=datetime.datetime.fromtimestamp(m.get("added", 0) / 1000, datetime.timezone.utc).isoformat() if m.get("added") else "", name=loc(m.get("name")) or pkg, description=loc(m.get("summary")), longDescription="".join(desc.text)[:6000], version=man.get("versionName", ""), versionCode=man.get("versionCode", 0), date=datetime.datetime.fromtimestamp(v.get("added", 0) / 1000, datetime.timezone.utc).strftime("%Y-%m-%d"), available=True, indexed=False, assets=assets, topics=m.get("categories", []), license=m.get("license", ""), publisher=m.get("authorName", ""), referenceMinSdk=man.get("usesSdk", {}).get("minSdkVersion", 1), referenceVersion=man.get("versionName", ""), website=m.get("webSite", ""), sourceCode=m.get("sourceCode", ""), antiFeatures=v.get("antiFeatures", {}), iconPath=icon.get("name", "") if isinstance(icon, dict) else "", iconHash=icon.get("sha256", "") if isinstance(icon, dict) else "", screenshots=[dict(path=x["name"], sha256=x["sha256"]) for x in shots[:4]]))

(root / "app/src/main/assets/izzy-catalog.json").write_text(json.dumps(apps, ensure_ascii=False, separators=(",", ":")))
(root / "app/src/main/assets/izzy-snapshot.json").write_text(json.dumps(dict(timestamp=entry["timestamp"], indexHash=ref["sha256"], repositorySigner=PIN, count=len(apps))))
print("Signed IzzyOnDroid snapshot:", len(apps), "apps")
