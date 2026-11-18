package com.example.tudastar.logic.games

import com.example.tudastar.util.json.JSONArray
import com.example.tudastar.util.json.JSONObject
import kotlin.random.Random

/** Egy pont a térkép síkvetületében (szélesség: 1000 egység). */
data class MapPoint(val x: Float, val y: Float)

data class MapArea(val name: String, val seat: String?, val polygons: List<List<MapPoint>>) {
    fun contains(p: MapPoint): Boolean = polygons.any { MapGeometry.pointInPolygon(p, it) }

    /** A terület nagysága (a vármegyék a körvonalukkal tárolódnak, így Pest Budapestet is lefedi). */
    val area: Float by lazy { polygons.sumOf { MapGeometry.polygonArea(it).toDouble() }.toFloat() }
}

data class MapLine(val name: String, val lines: List<List<MapPoint>>)

data class MapPlace(val name: String, val kind: String, val point: MapPoint, val region: String?)

/** Magyarország térképe (vármegyék, tavak, folyók, nevezetes helyek). Forrás: tools/build_map_data.py. */
data class HungaryMap(
    val width: Float,
    val height: Float,
    val regions: List<String>,
    val counties: List<MapArea>,
    val lakes: List<MapArea>,
    val rivers: List<MapLine>,
    val places: List<MapPlace>,
    val borders: List<MapLine> = emptyList(),
    val kmPerUnit: Float = 0.513f
) {
    /** Két térképpont távolsága kilométerben. */
    fun distanceKm(a: MapPoint, b: MapPoint): Float = kotlin.math.hypot(a.x - b.x, a.y - b.y) * kmPerUnit

    /**
     * A megérintett pont vármegyéje (vagy Budapest), ha van. Ha több terület is tartalmazza
     * (Pest körvonala Budapestet is körülveszi), a legkisebb számít.
     */
    fun countyAt(p: MapPoint): MapArea? = counties.filter { it.contains(p) }.minByOrNull { it.area }

    companion object {
        fun parse(json: String): HungaryMap {
            val root = JSONObject(json)
            fun points(arr: JSONArray) = (0 until arr.length()).map {
                val p = arr.getJSONArray(it)
                MapPoint(p.getDouble(0).toFloat(), p.getDouble(1).toFloat())
            }
            fun polygons(arr: JSONArray) = (0 until arr.length()).map { points(arr.getJSONArray(it)) }
            fun areas(arr: JSONArray) = (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                MapArea(o.getString("name"), o.optString("seat").ifBlank { null }, polygons(o.getJSONArray("polygons")))
            }
            val regions = root.getJSONArray("regions")
            val rivers = root.getJSONArray("rivers")
            val places = root.getJSONArray("points")
            val borders = root.optJSONArray("borders") ?: JSONArray()
            return HungaryMap(
                width = root.getDouble("width").toFloat(),
                height = root.getDouble("height").toFloat(),
                regions = (0 until regions.length()).map { regions.getString(it) },
                counties = areas(root.getJSONArray("counties")),
                lakes = areas(root.getJSONArray("lakes")),
                rivers = (0 until rivers.length()).map {
                    val o = rivers.getJSONObject(it)
                    MapLine(o.getString("name"), polygons(o.getJSONArray("lines")))
                },
                places = (0 until places.length()).map {
                    val o = places.getJSONObject(it)
                    MapPlace(
                        o.getString("name"), o.getString("kind"),
                        MapPoint(o.getDouble("x").toFloat(), o.getDouble("y").toFloat()),
                        if (o.isNull("region")) null else o.getString("region")
                    )
                },
                borders = (0 until borders.length()).map {
                    val o = borders.getJSONObject(it)
                    MapLine(o.getString("name"), polygons(o.getJSONArray("lines")))
                },
                kmPerUnit = root.optDouble("kmPerUnit", 0.513).toFloat()
            )
        }
    }
}

object MapGeometry {
    /** Sokszög területe (cipőfűző-képlet). */
    fun polygonArea(polygon: List<MapPoint>): Float {
        var sum = 0f
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[(i + 1) % polygon.size]
            sum += a.x * b.y - b.x * a.y
        }
        return kotlin.math.abs(sum) / 2f
    }

    /** Sugárkövetéses pont-a-sokszögben vizsgálat. */
    fun pointInPolygon(p: MapPoint, polygon: List<MapPoint>): Boolean {
        var inside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val a = polygon[i]
            val b = polygon[j]
            if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) inside = !inside
            j = i
        }
        return inside
    }
}

enum class MapQuizMode(val label: String) {
    COUNTIES("🗺️ Vármegyék"),
    SEATS("🏙️ Székhelyek"),
    WATERS("💧 Vizek"),
    REGIONS("🏞️ Tájak"),
    MOUNTAINS("⛰️ Hegységek"),
    NEIGHBOURS("🧭 Szomszédaink"),
    WHERE("📍 Hol van?"),
    MIXED("🌟 Vegyes")
}

/** Egy térképes kérdés. A kiemelt elem (terület, vízfolyás vagy hely) a térképen látszik. */
sealed interface MapQuestion {
    val prompt: String
    val answer: String

    /** Feleletválasztós kérdés négy lehetőséggel. */
    data class Choice(
        override val prompt: String,
        override val answer: String,
        val options: List<String>,
        val highlightArea: String? = null,
        val highlightRiver: String? = null,
        val highlightPlace: String? = null,
        val explanation: String? = null,
        val highlightBorder: String? = null
    ) : MapQuestion

    /** "Koppints a térképen erre a vármegyére!" */
    data class Tap(override val prompt: String, override val answer: String) : MapQuestion

    /** "Hol van?": koppints oda, ahol a hely van; a távolság számít. */
    data class TapPoint(override val prompt: String, override val answer: String, val target: MapPoint) : MapQuestion {
        companion object {
            /** Ennyi kilométeren belül helyes a koppintás. */
            const val GOOD_KM = 30f
        }
    }
}

object MapQuizGenerator {

    // A pici, kevésbé ismert vízfolyások nem kerülnek kérdésbe (de a térképen látszanak)
    private val QUIZ_RIVERS = setOf("Duna", "Tisza", "Dráva", "Maros", "Rába", "Zagyva", "Sajó", "Hernád", "Ipoly", "Sió", "Zala")

    fun generate(map: HungaryMap, mode: MapQuizMode, count: Int = 10, random: Random = Random.Default): List<MapQuestion> {
        val makers: List<() -> MapQuestion?> = when (mode) {
            MapQuizMode.COUNTIES -> listOf({ countyName(map, random) }, { countyTap(map, random) })
            MapQuizMode.SEATS -> listOf({ seat(map, random) }, { cityName(map, random) })
            MapQuizMode.WATERS -> listOf({ water(map, random) })
            MapQuizMode.REGIONS -> listOf({ region(map, random) })
            MapQuizMode.MOUNTAINS -> listOf({ mountain(map, random) }, { mountainRegion(map, random) })
            MapQuizMode.NEIGHBOURS -> listOf({ neighbour(map, random) }, { notNeighbour(map, random) })
            MapQuizMode.WHERE -> listOf({ where(map, random) })
            MapQuizMode.MIXED -> listOf(
                { countyName(map, random) }, { countyTap(map, random) }, { seat(map, random) },
                { water(map, random) }, { region(map, random) }, { mountain(map, random) },
                { neighbour(map, random) }, { where(map, random) }
            )
        }
        val result = mutableListOf<MapQuestion>()
        var guard = 0
        while (result.size < count && guard++ < count * 20) {
            val q = makers.random(random)() ?: continue
            // ugyanaz a kérdés egy körben ne ismétlődjön
            if (result.none { it.prompt == q.prompt && it.answer == q.answer }) result += q
        }
        return result
    }

    private fun options(answer: String, pool: Collection<String>, random: Random): List<String> =
        (pool.filter { it != answer }.distinct().shuffled(random).take(3) + answer).shuffled(random)

    private fun realCounties(map: HungaryMap) = map.counties.filter { it.name != "Budapest" }

    private fun countyName(map: HungaryMap, random: Random): MapQuestion {
        val c = realCounties(map).random(random)
        return MapQuestion.Choice(
            prompt = "Melyik vármegye van kiemelve?",
            answer = c.name,
            options = options(c.name, realCounties(map).map { it.name }, random),
            highlightArea = c.name,
            explanation = "${c.name} vármegye székhelye: ${c.seat}."
        )
    }

    private fun countyTap(map: HungaryMap, random: Random): MapQuestion {
        val c = realCounties(map).random(random)
        return MapQuestion.Tap(prompt = "Koppints a térképen: ${c.name} vármegye!", answer = c.name)
    }

    private fun seat(map: HungaryMap, random: Random): MapQuestion {
        val c = realCounties(map).random(random)
        val seat = c.seat ?: return countyName(map, random)
        return MapQuestion.Choice(
            prompt = "Mi a kiemelt vármegye (${c.name}) székhelye?",
            answer = seat,
            options = options(seat, realCounties(map).mapNotNull { it.seat }, random),
            highlightArea = c.name,
            highlightPlace = seat
        )
    }

    private fun cityName(map: HungaryMap, random: Random): MapQuestion {
        val cities = map.places.filter { it.kind == "city" }
        val city = cities.random(random)
        return MapQuestion.Choice(
            prompt = "Melyik város van megjelölve?",
            answer = city.name,
            options = options(city.name, cities.map { it.name }, random),
            highlightPlace = city.name
        )
    }

    private fun water(map: HungaryMap, random: Random): MapQuestion {
        val rivers = map.rivers.filter { it.name in QUIZ_RIVERS }
        val lakes = map.lakes.map { it.name } + map.places.filter { it.kind == "lake" }.map { it.name }
        return if (random.nextInt(3) < 2 && rivers.isNotEmpty()) {
            val r = rivers.random(random)
            MapQuestion.Choice(
                prompt = "Melyik folyó van kiemelve?",
                answer = r.name,
                options = options(r.name, rivers.map { it.name }, random),
                highlightRiver = r.name
            )
        } else {
            val lake = lakes.random(random)
            val isPoint = map.lakes.none { it.name == lake }
            MapQuestion.Choice(
                prompt = "Melyik tó van megjelölve?",
                answer = lake,
                options = options(lake, lakes, random),
                highlightArea = if (isPoint) null else lake,
                highlightPlace = if (isPoint) lake else null
            )
        }
    }

    private fun mountains(map: HungaryMap) = map.places.filter { it.kind == "mountain" }

    private fun mountain(map: HungaryMap, random: Random): MapQuestion? {
        val all = mountains(map).ifEmpty { return null }
        val m = all.random(random)
        return MapQuestion.Choice(
            prompt = "Melyik hegység van megjelölve?",
            answer = m.name,
            options = options(m.name, all.map { it.name }, random),
            highlightPlace = m.name,
            explanation = m.region?.let { "${m.name}: $it" }
        )
    }

    private fun mountainRegion(map: HungaryMap, random: Random): MapQuestion? {
        val m = mountains(map).filter { it.region != null }.ifEmpty { return null }.random(random)
        val region = m.region!!
        return MapQuestion.Choice(
            prompt = "${m.name} – melyik nagytájhoz tartozik?",
            answer = region,
            options = options(region, map.regions, random),
            highlightPlace = m.name
        )
    }

    private fun neighbour(map: HungaryMap, random: Random): MapQuestion? {
        val b = map.borders.ifEmpty { return null }.random(random)
        return MapQuestion.Choice(
            prompt = "Melyik szomszédos országgal közös a kiemelt határszakasz?",
            answer = b.name,
            options = options(b.name, map.borders.map { it.name }, random),
            highlightBorder = b.name,
            explanation = "Magyarország hét országgal határos: ${map.borders.joinToString(", ") { it.name }}."
        )
    }

    private val NOT_NEIGHBOURS = listOf("Lengyelország", "Csehország", "Németország", "Bulgária", "Olaszország", "Bosznia-Hercegovina", "Montenegró")

    private fun notNeighbour(map: HungaryMap, random: Random): MapQuestion? {
        if (map.borders.size < 3) return null
        val odd = NOT_NEIGHBOURS.random(random)
        val opts = (map.borders.map { it.name }.shuffled(random).take(3) + odd).shuffled(random)
        return MapQuestion.Choice(
            prompt = "Melyik ország NEM szomszédos Magyarországgal?",
            answer = odd,
            options = opts,
            explanation = "$odd nem határos velünk. Szomszédaink: ${map.borders.joinToString(", ") { it.name }}."
        )
    }

    private fun where(map: HungaryMap, random: Random): MapQuestion {
        val place = map.places.filter { it.kind != "lake" }.random(random)
        val what = when (place.kind) {
            "city" -> "a város"
            "peak" -> "a csúcs"
            "mountain" -> "a hegység"
            else -> "ez a hely"
        }
        return MapQuestion.TapPoint(prompt = "Hol van ${place.name}? Koppints oda, ahol $what van!", answer = place.name, target = place.point)
    }

    private fun region(map: HungaryMap, random: Random): MapQuestion {
        val place = map.places.filter { it.region != null && it.kind != "city" }.random(random)
        val region = place.region!!
        return MapQuestion.Choice(
            prompt = "${place.name} – melyik nagytájon van?",
            answer = region,
            options = options(region, map.regions, random),
            highlightPlace = place.name,
            explanation = "${place.name}: $region"
        )
    }
}
