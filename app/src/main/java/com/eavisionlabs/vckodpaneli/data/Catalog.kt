package com.eavisionlabs.vckodpaneli.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class TestStatus(val label: String) {
    TEST_BEKLIYOR("Test bekliyor"),
    DOGRULANDI("Oyunda test edildi"),
    CALISMIYOR("Cihazda çalışmadı");

    companion object {
        fun from(raw: String?): TestStatus =
            entries.firstOrNull { it.name == raw } ?: TEST_BEKLIYOR
    }
}

/** Katalog durumu + kullanıcının oyunda onayladığı kodlar. */
fun Cheat.effectiveStatus(verifiedCodes: Set<String>): TestStatus =
    if (code in verifiedCodes) TestStatus.DOGRULANDI else testStatus

data class Category(val id: String, val name: String)

data class Source(val id: String, val title: String, val url: String)

data class Cheat(
    val id: String,
    val name: String,
    val code: String,
    val aliases: List<String>,
    val description: String,
    val categoryId: String,
    val sourceIds: List<String>,
    val testStatus: TestStatus,
    val versionNote: String?,
) {
    /** Arama için önceden hazırlanmış, aksansız küçük harf metin. */
    val searchKey: String = normalize(
        listOf(name, code, description, aliases.joinToString(" "), versionNote.orEmpty()).joinToString(" ")
    )
}

data class ExcludedCode(val code: String, val reason: String)

data class Catalog(
    val game: String,
    val targetPackage: String,
    val categories: List<Category>,
    val sources: List<Source>,
    val cheats: List<Cheat>,
    val excluded: List<ExcludedCode>,
) {
    private val byId = cheats.associateBy { it.id }
    private val categoryById = categories.associateBy { it.id }
    private val sourceById = sources.associateBy { it.id }

    fun cheat(id: String): Cheat? = byId[id]
    fun categoryName(id: String): String = categoryById[id]?.name ?: id
    fun source(id: String): Source? = sourceById[id]

    fun filter(query: String, categoryId: String?): List<Cheat> {
        val q = normalize(query).trim()
        val words = if (q.isEmpty()) emptyList() else q.split(Regex("\\s+"))
        return cheats.filter { c ->
            (categoryId == null || c.categoryId == categoryId) &&
                words.all { w -> c.searchKey.contains(w) }
        }
    }
}

/** Türkçe harfleri sadeleştirir: "Çağır" -> "cagir". */
fun normalize(s: String): String {
    val lower = s.lowercase(Locale.forLanguageTag("tr"))
    val sb = StringBuilder(lower.length)
    for (ch in lower) {
        if (ch == '̇') continue // "İ".lowercase() sonrası kalan birleşik nokta
        sb.append(FOLD[ch] ?: ch)
    }
    return sb.toString()
}

private val FOLD: Map<Char, Char> = mapOf(
    'ç' to 'c', 'ğ' to 'g', 'ı' to 'i', 'ö' to 'o', 'ş' to 's', 'ü' to 'u',
    'â' to 'a', 'î' to 'i', 'û' to 'u',
)

object CatalogRepository {
    @Volatile
    private var cached: Catalog? = null

    fun get(context: Context): Catalog {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val text = context.applicationContext.assets.open("catalog.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val parsed = parse(JSONObject(text))
            cached = parsed
            return parsed
        }
    }

    private fun parse(root: JSONObject): Catalog {
        val categories = root.getJSONArray("categories").objects().map {
            Category(it.getString("id"), it.getString("name"))
        }
        val sources = root.getJSONArray("sources").objects().map {
            Source(it.getString("id"), it.getString("title"), it.getString("url"))
        }
        val cheats = root.getJSONArray("cheats").objects().map {
            Cheat(
                id = it.getString("id"),
                name = it.getString("name"),
                code = it.getString("code"),
                aliases = it.optJSONArray("aliases")?.strings().orEmpty(),
                description = it.getString("description"),
                categoryId = it.getString("category"),
                sourceIds = it.optJSONArray("sources")?.strings().orEmpty(),
                testStatus = TestStatus.from(it.optString("testStatus")),
                versionNote = if (it.isNull("versionNote")) null else it.optString("versionNote").ifBlank { null },
            )
        }
        val excluded = root.optJSONArray("excluded")?.objects()?.map {
            ExcludedCode(it.getString("code"), it.getString("reason"))
        }.orEmpty()
        return Catalog(
            game = root.optString("game"),
            targetPackage = root.optString("targetPackage", "com.rockstargames.gtavc"),
            categories = categories,
            sources = sources,
            cheats = cheats,
            excluded = excluded,
        )
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
}
