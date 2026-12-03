"""Build compact offline assets for the app (run in CI).
meteorites.tsv: name, class, mass_g, F(fell)/N(found), year, lat, lon
land.txt: one polygon ring per line, "lon,lat lon,lat ..." (Natural Earth 110m land)
"""
import csv, io, json, os, re, sys, urllib.request

ASSETS = "app/src/main/assets"
os.makedirs(ASSETS, exist_ok=True)
SOURCES = [
    "https://data.nasa.gov/docs/legacy/meteorite_landings/Meteorite_Landings.csv",
    "https://data.nasa.gov/api/views/gh4g-9sfh/rows.csv?accessType=DOWNLOAD",
]

def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": "observatoria-build"})
    with urllib.request.urlopen(req, timeout=90) as r:
        return r.read()

def col(row, *keys):
    for k in row:
        lk = k.lower().strip()
        for want in keys:
            if lk == want or lk.startswith(want):
                return (row[k] or "").strip()
    return ""

text = None
for u in SOURCES:
    try:
        text = get(u).decode("utf-8", "replace")
        if "recclass" in text[:500].lower():
            print("catalog from", u); break
        text = None
    except Exception as e:
        print("failed", u, e)
if text is None:
    sys.exit("no meteorite catalog source worked")

out = []
for row in csv.DictReader(io.StringIO(text)):
    name = col(row, "name")
    if not name or col(row, "nametype").lower().startswith("relict"):
        continue
    cls = col(row, "recclass")
    try: mass = float(col(row, "mass") or 0)
    except ValueError: mass = 0
    fall = "F" if col(row, "fall").lower().startswith("fell") else "N"
    m = re.search(r"(1[0-9]{3}|20[0-9]{2})", col(row, "year"))
    year = m.group(1) if m else ""
    lat = col(row, "reclat"); lon = col(row, "reclong")
    try:
        la, lo = float(lat), float(lon)
        if abs(la) < 1e-6 and abs(lo) < 1e-6: lat = lon = ""
        else: lat, lon = f"{la:.3f}", f"{lo:.3f}"
    except ValueError:
        lat = lon = ""
    clean = lambda s: s.replace("\t", " ").replace("\n", " ")
    out.append("\t".join([clean(name), clean(cls), f"{mass:g}", fall, year, lat, lon]))
with open(f"{ASSETS}/meteorites.tsv", "w", encoding="utf-8") as f:
    f.write("\n".join(out))
print("meteorites:", len(out))
if len(out) < 20000:
    sys.exit("catalog suspiciously small")

rings = []
try:
    gj = json.loads(get("https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_110m_land.geojson"))
    for ft in gj["features"]:
        g = ft["geometry"]
        polys = [g["coordinates"]] if g["type"] == "Polygon" else g["coordinates"]
        for poly in polys:
            ring = poly[0]
            rings.append(" ".join(f"{p[0]:.1f},{p[1]:.1f}" for p in ring))
except Exception as e:
    print("land outline failed:", e)
with open(f"{ASSETS}/land.txt", "w") as f:
    f.write("\n".join(rings))
print("land rings:", len(rings))
