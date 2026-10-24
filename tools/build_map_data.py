"""Magyarország-térkép adatainak előállítása a Térképes kvízhez.

Forrás: Natural Earth (https://www.naturalearthdata.com) – közkincs (public domain).
Letöltés (egyszer, egy külön mappába):
    B=https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson
    curl -O $B/ne_10m_admin_1_states_provinces.geojson
    curl -O $B/ne_10m_lakes.geojson
    curl -O $B/ne_10m_lakes_europe.geojson
    curl -O $B/ne_10m_rivers_lake_centerlines.geojson
    curl -O $B/ne_10m_rivers_europe.geojson

Futtatás (fejlesztői gépen, Shapely kell hozzá: pip install shapely):
    python tools/build_map_data.py <a letöltött fájlok mappája>

Kimenet: app/src/main/assets/map/hungary_map.json
  - 19 vármegye (a megyei jogú városokat visszaolvasztva) + Budapest, székhelyekkel
  - tavak (Balaton, Fertő tó, Tisza-tó) és a fő folyók, az ország határára vágva
  - városok, hegycsúcsok, hegységek és tájak pontként, a nagytájjal együtt
  - a hét szomszédos ország közös határszakasza
A koordináták egy egyszerű, Magyarországra illesztett síkvetületben vannak (szélesség: 1000 egység).
"""

import json
import math
import sys
from pathlib import Path

from shapely.geometry import LineString, MultiLineString, MultiPolygon, Point, Polygon, shape
from shapely.ops import unary_union

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "assets" / "map" / "hungary_map.json"

SIMPLIFY_DEG = 0.004
LAT0 = 47.2
WIDTH = 1000.0

# Vármegye (Natural Earth "name_hu") -> (megjelenített név, székhely)
COUNTIES = {
    "Bács-Kiskun": ("Bács-Kiskun", "Kecskemét"),
    "Baranya": ("Baranya", "Pécs"),
    "Békés": ("Békés", "Békéscsaba"),
    "Borsod-Abaúj-Zemplén": ("Borsod-Abaúj-Zemplén", "Miskolc"),
    "Csongrád-Csanád": ("Csongrád-Csanád", "Szeged"),
    "Fejér": ("Fejér", "Székesfehérvár"),
    "Győr-Moson-Sopron": ("Győr-Moson-Sopron", "Győr"),
    "Hajdú-Bihar": ("Hajdú-Bihar", "Debrecen"),
    "Heves": ("Heves", "Eger"),
    "Jász-Nagykun-Szolnok": ("Jász-Nagykun-Szolnok", "Szolnok"),
    "Komárom-Esztergom": ("Komárom-Esztergom", "Tatabánya"),
    "Nógrád": ("Nógrád", "Salgótarján"),
    "Pest": ("Pest", "Budapest"),
    "Somogy": ("Somogy", "Kaposvár"),
    "Szabolcs-Szatmár-Bereg": ("Szabolcs-Szatmár-Bereg", "Nyíregyháza"),
    "Tolna": ("Tolna", "Szekszárd"),
    "Vas": ("Vas", "Szombathely"),
    "Veszprém": ("Veszprém", "Veszprém"),
    "Zala": ("Zala", "Zalaegerszeg"),
}

# Megyei jogú város (Natural Earth külön egység) -> a vármegye, amelyhez tartozik
URBAN_TO_COUNTY = {
    "Sopron": "Győr-Moson-Sopron", "Győr": "Győr-Moson-Sopron",
    "Szeged": "Csongrád-Csanád", "Hódmezővásárhely": "Csongrád-Csanád",
    "Salgótarján": "Nógrád", "Szolnok": "Jász-Nagykun-Szolnok", "Érd": "Pest",
    "Eger": "Heves", "Miskolc": "Borsod-Abaúj-Zemplén",
    "Dunaújváros": "Fejér", "Székesfehérvár": "Fejér", "Kecskemét": "Bács-Kiskun",
    "Tatabánya": "Komárom-Esztergom", "Szombathely": "Vas",
    "Zalaegerszeg": "Zala", "Nagykanizsa": "Zala", "Veszprém": "Veszprém",
    "Kaposvár": "Somogy", "Pécs": "Baranya", "Szekszárd": "Tolna",
    "Békéscsaba": "Békés", "Debrecen": "Hajdú-Bihar", "Nyíregyháza": "Szabolcs-Szatmár-Bereg",
}

LAKES = {"Lake Balaton": "Balaton", "Neusiedlersee": "Fertő tó", "Lake Tisza": "Tisza-tó"}

RIVERS = {
    "Danube": "Duna", "Donau": "Duna", "Tisa": "Tisza", "Drau": "Dráva", "Mures": "Maros",
    "Raab": "Rába", "Zagyva": "Zagyva", "Slana": "Sajó", "Hornád": "Hernád", "Ipel": "Ipoly",
    "Sebes Koros": "Sebes-Körös", "Crisul Alb": "Fehér-Körös", "Zala": "Zala",
    "Mosoni-Duna": "Mosoni-Duna", "Sio": "Sió",
}

ALFOLD = "Alföld"
KISALFOLD = "Kisalföld"
ALPOKALJA = "Alpokalja"
DOMBSAG = "Dunántúli-dombság"
DT_KOZEP = "Dunántúli-középhegység"
ESZAKI = "Északi-középhegység"

# (név, típus, szélesség, hosszúság, nagytáj vagy None)
POINTS = [
    ("Budapest", "city", 47.4979, 19.0402, None),
    ("Kecskemét", "city", 46.9062, 19.6913, ALFOLD),
    ("Pécs", "city", 46.0727, 18.2323, DOMBSAG),
    ("Békéscsaba", "city", 46.6736, 21.0877, ALFOLD),
    ("Miskolc", "city", 48.1035, 20.7784, None),
    ("Szeged", "city", 46.2530, 20.1414, ALFOLD),
    ("Székesfehérvár", "city", 47.1860, 18.4221, None),
    ("Győr", "city", 47.6875, 17.6504, KISALFOLD),
    ("Debrecen", "city", 47.5316, 21.6273, ALFOLD),
    ("Eger", "city", 47.9025, 20.3772, None),
    ("Szolnok", "city", 47.1621, 20.1825, ALFOLD),
    ("Tatabánya", "city", 47.5692, 18.4048, None),
    ("Salgótarján", "city", 48.0935, 19.7999, None),
    ("Kaposvár", "city", 46.3594, 17.7968, None),
    ("Nyíregyháza", "city", 47.9554, 21.7167, ALFOLD),
    ("Szekszárd", "city", 46.3474, 18.7062, None),
    ("Szombathely", "city", 47.2307, 16.6218, None),
    ("Veszprém", "city", 47.0933, 17.9115, None),
    ("Zalaegerszeg", "city", 46.8417, 16.8416, None),
    ("Kékes-tető", "peak", 47.8725, 20.0094, ESZAKI),
    ("Bükk", "mountain", 48.0800, 20.4700, ESZAKI),
    ("Aggteleki-cseppkőbarlang", "landmark", 48.4720, 20.4950, ESZAKI),
    ("Hortobágy", "landmark", 47.5833, 21.1500, ALFOLD),
    ("Bugaci puszta", "landmark", 46.6800, 19.6800, ALFOLD),
    ("Szigetköz", "landmark", 47.8300, 17.4800, KISALFOLD),
    ("Írott-kő", "peak", 47.3528, 16.4333, ALPOKALJA),
    ("Kőszegi-hegység", "mountain", 47.3800, 16.5100, ALPOKALJA),
    ("Zengő (Mecsek)", "peak", 46.1756, 18.4078, DOMBSAG),
    ("Villányi-hegység", "mountain", 45.8550, 18.4170, DOMBSAG),
    ("Badacsony", "peak", 46.7965, 17.4950, DT_KOZEP),
    ("Tihanyi-félsziget", "landmark", 46.9145, 17.8870, DT_KOZEP),
    ("Bakony", "mountain", 47.2867, 17.7542, DT_KOZEP),
    ("Pilis", "mountain", 47.6925, 18.8800, DT_KOZEP),
    ("Mátra", "mountain", 47.8700, 19.9300, ESZAKI),
    ("Zempléni-hegység", "mountain", 48.4000, 21.4300, ESZAKI),
    ("Börzsöny", "mountain", 47.9300, 18.9200, ESZAKI),
    ("Cserhát", "mountain", 47.9200, 19.4800, ESZAKI),
    ("Mecsek", "mountain", 46.1500, 18.2500, DOMBSAG),
    ("Vértes", "mountain", 47.4200, 18.3800, DT_KOZEP),
    ("Gerecse", "mountain", 47.6700, 18.5200, DT_KOZEP),
    ("Budai-hegység", "mountain", 47.5300, 18.9300, DT_KOZEP),
    ("Keszthelyi-hegység", "mountain", 46.8300, 17.3000, DT_KOZEP),
    ("Velencei-tó", "lake", 47.2111, 18.6023, None),
]


def load(folder: Path, name: str):
    return json.loads((folder / f"{name}.geojson").read_text(encoding="utf-8"))["features"]


def project(lon, lat, bounds):
    min_lon, min_lat, max_lon, max_lat = bounds
    k = math.cos(math.radians(LAT0))
    scale = WIDTH / ((max_lon - min_lon) * k)
    return round((lon - min_lon) * k * scale, 1), round((max_lat - lat) * scale, 1)


def rings(geom):
    """Egy (Multi)Polygon külső gyűrűi (a lyukak a vármegyéknél az összeolvasztás után nem maradnak)."""
    polys = geom.geoms if isinstance(geom, MultiPolygon) else [geom]
    return [list(p.exterior.coords) for p in polys if p.area > 1e-5]


def lines(geom):
    if isinstance(geom, LineString):
        return [list(geom.coords)]
    if isinstance(geom, MultiLineString):
        return [list(g.coords) for g in geom.geoms]
    if hasattr(geom, "geoms"):
        return [c for g in geom.geoms for c in lines(g)]
    return []


# Szomszédos országok (Natural Earth adm0_a3 kód -> magyar név)
NEIGHBOURS = {"AUT": "Ausztria", "SVK": "Szlovákia", "UKR": "Ukrajna", "ROU": "Románia",
              "SRB": "Szerbia", "HRV": "Horvátország", "SVN": "Szlovénia"}


def main(folder: Path) -> int:
    adm = [f for f in load(folder, "ne_10m_admin_1_states_provinces") if f["properties"].get("adm0_a3") == "HUN"]
    parts = {name: [] for name in COUNTIES}
    budapest = None
    for f in adm:
        hu_name = f["properties"]["name_hu"]
        geom = shape(f["geometry"]).buffer(0)
        if hu_name in COUNTIES:
            parts[hu_name].append(geom)
        elif hu_name in URBAN_TO_COUNTY:
            parts[URBAN_TO_COUNTY[hu_name]].append(geom)
        elif hu_name == "Budapest":
            budapest = geom
        else:
            raise SystemExit(f"Ismeretlen közigazgatási egység: {hu_name}")

    counties = {name: unary_union(geoms).buffer(0.0005).buffer(-0.0005) for name, geoms in parts.items()}
    country = unary_union(list(counties.values()) + [budapest])
    bounds = country.bounds

    def proj_ring(coords):
        return [list(project(x, y, bounds)) for x, y in coords]

    out_counties = []
    for hu_name, geom in counties.items():
        display, seat = COUNTIES[hu_name]
        simple = geom.simplify(SIMPLIFY_DEG, preserve_topology=True)
        out_counties.append({"name": display, "seat": seat, "polygons": [proj_ring(r) for r in rings(simple)]})
    out_counties.append({
        "name": "Budapest", "seat": "Budapest",
        "polygons": [proj_ring(r) for r in rings(budapest.simplify(SIMPLIFY_DEG / 2, preserve_topology=True))]
    })

    out_lakes = []
    for fn in ("ne_10m_lakes", "ne_10m_lakes_europe"):
        for f in load(folder, fn):
            name = LAKES.get(f["properties"].get("name"))
            if name and not any(l["name"] == name for l in out_lakes):
                geom = shape(f["geometry"]).buffer(0).simplify(SIMPLIFY_DEG / 2, preserve_topology=True)
                out_lakes.append({"name": name, "polygons": [proj_ring(r) for r in rings(geom)]})

    river_geoms = {}
    border = country.buffer(0.01)
    for fn in ("ne_10m_rivers_lake_centerlines", "ne_10m_rivers_europe"):
        for f in load(folder, fn):
            name = RIVERS.get(f["properties"].get("name"))
            if not name:
                continue
            clipped = shape(f["geometry"]).intersection(border)
            if not clipped.is_empty:
                river_geoms.setdefault(name, []).append(clipped)
    out_rivers = []
    for name, geoms in sorted(river_geoms.items()):
        merged = unary_union(geoms).simplify(SIMPLIFY_DEG / 2)
        ls = [proj_ring(l) for l in lines(merged) if len(l) >= 2]
        if ls:
            out_rivers.append({"name": name, "lines": ls})

    # A határ szakaszai szomszédonként (a szomszéd ország tartományaiból)
    neighbour_geoms = {}
    for f in load(folder, "ne_10m_admin_1_states_provinces"):
        code = f["properties"].get("adm0_a3")
        if code in NEIGHBOURS:
            neighbour_geoms.setdefault(code, []).append(shape(f["geometry"]).buffer(0))
    outline = country.boundary
    out_borders = []
    for code, name in NEIGHBOURS.items():
        shared = outline.intersection(unary_union(neighbour_geoms[code]).buffer(0.02))
        ls = [proj_ring(l) for l in lines(shared.simplify(SIMPLIFY_DEG / 2)) if len(l) >= 2]
        if not ls:
            raise SystemExit(f"Nincs közös határszakasz: {name}")
        out_borders.append({"name": name, "lines": ls})

    out_points = []
    for name, kind, lat, lon, region in POINTS:
        if not country.buffer(0.02).contains(Point(lon, lat)):
            raise SystemExit(f"A pont az országhatáron kívül esik: {name}")
        x, y = project(lon, lat, bounds)
        out_points.append({"name": name, "kind": kind, "x": x, "y": y, "region": region})

    width, height = project(bounds[2], bounds[1], bounds)
    km_per_unit = round((bounds[2] - bounds[0]) * math.cos(math.radians(LAT0)) * 111.32 / WIDTH, 4)
    data = {
        "source": "Natural Earth (public domain), tools/build_map_data.py",
        "width": width, "height": height, "kmPerUnit": km_per_unit,
        "regions": [ALFOLD, KISALFOLD, ALPOKALJA, DOMBSAG, DT_KOZEP, ESZAKI],
        "counties": out_counties, "lakes": out_lakes, "rivers": out_rivers, "points": out_points,
        "borders": out_borders,
    }
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8", newline="\n")
    n_pts = sum(len(r) for c in out_counties for r in c["polygons"])
    print(f"Kész: {OUT.relative_to(ROOT)} – {len(out_counties)} terület ({n_pts} pont), {len(out_lakes)} tó, "
          f"{len(out_rivers)} folyó ({', '.join(r['name'] for r in out_rivers)}), {len(out_points)} pont, "
          f"{OUT.stat().st_size // 1024} KB, {width}×{height}")
    return 0


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    sys.exit(main(Path(sys.argv[1])))
