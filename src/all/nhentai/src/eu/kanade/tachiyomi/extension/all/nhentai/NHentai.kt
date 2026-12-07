package eu.kanade.tachiyomi.extension.all.nhentai

import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import keiyoushi.annotation.Source
import keiyoushi.network.Fetch
import keiyoushi.network.get
import keiyoushi.network.rateLimit
import keiyoushi.source.KeiSource
import keiyoushi.utils.firstInstanceOrNull
import keiyoushi.utils.parseAs
import kotlinx.serialization.json.JsonElement
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import kotlin.time.Duration.Companion.minutes

@Source
abstract class NHentai : KeiSource() {

    // The anonymous API allows 10 requests per minute per IP.
    override fun OkHttpClient.Builder.configureClient(): OkHttpClient.Builder = rateLimit(permits = 9, period = 1.minutes) { it.host == baseUrl.toHttpUrl().host }

    private var cdnConfig: CdnDto? = null

    // Language sources pin the gallery language; the multi-language one exposes it as a filter.
    private val fixedLanguage = when (lang) {
        "en" -> "language:english"
        "ja" -> "language:japanese"
        "zh" -> "language:chinese"
        else -> null
    }

    // ========================= Popular =========================

    override suspend fun getPopularManga(page: Int): MangasPage = fetchMangaList(page, query = "", sort = SortFilter.POPULAR, language = fixedLanguage)

    // ========================= Latest =========================

    override suspend fun getLatestUpdates(page: Int): MangasPage = fetchMangaList(page, query = "", sort = SortFilter.DATE, language = fixedLanguage)

    // ========================= Search =========================

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage {
        val sort = filters.firstInstanceOrNull<SortFilter>()?.query ?: SortFilter.DATE
        val language = fixedLanguage ?: filters.firstInstanceOrNull<LanguageFilter>()?.query
        val category = filters.firstInstanceOrNull<CategoryFilter>()?.query
        return fetchMangaList(page, query, sort, language, category)
    }

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        if (url.host != baseUrl.toHttpUrl().host) return null
        if (url.pathSegments.firstOrNull() != "g") return null
        val id = url.pathSegments.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        return fetchGallery(id).toSManga(thumbServer())
    }

    // ========================= Details & Chapters =========================

    override suspend fun fetchMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val gallery = fetchGallery(manga.url)

        val chapter = SChapter.create().apply {
            name = "Gallery"
            url = gallery.id.toString()
            date_upload = gallery.uploadDate * 1000
        }

        return SMangaUpdate(gallery.toSManga(thumbServer()), listOf(chapter))
    }

    // ========================= Pages =========================

    override suspend fun getPageList(chapter: SChapter): List<Page> {
        val gallery = fetchGallery(chapter.url)
        val imageServers = cdn().imageServers
        return gallery.pages.mapIndexed { index, page ->
            Page(index, imageUrl = "${imageServers.random()}/${page.path}")
        }
    }

    // ========================= URLs =========================

    override fun getMangaUrl(manga: SManga): String = "$baseUrl/g/${manga.url}/"

    override fun getChapterUrl(chapter: SChapter): String = "$baseUrl/g/${chapter.url}/1/"

    // ========================= Filters =========================

    override fun getFilterList(data: JsonElement?): FilterList = FilterList(
        buildList {
            add(SortFilter())
            if (fixedLanguage == null) add(LanguageFilter())
            add(CategoryFilter())
        },
    )

    // ========================= Helpers =========================

    private suspend fun fetchMangaList(
        page: Int,
        query: String,
        sort: String,
        language: String? = null,
        category: String? = null,
    ): MangasPage {
        // The search endpoint rejects an empty query, so browsing uses a numeric filter that
        // matches every gallery.
        val searchQuery = buildList {
            if (query.isNotBlank()) add(query)
            language?.let { add(it) }
            category?.let { add(it) }
        }.joinToString(" ").ifBlank { BROWSE_QUERY }

        val url = "$baseUrl/api/v2/search".toHttpUrl().newBuilder()
            .addQueryParameter("query", searchQuery)
            .addQueryParameter("sort", sort)
            .addQueryParameter("page", page.toString())
            .build()

        val result = client.get(url, Fetch.XHR).parseAs<SearchDto>()
        return result.toMangasPage(page, thumbServer())
    }

    private suspend fun fetchGallery(id: String): GalleryDto = client.get("$baseUrl/api/v2/galleries/$id", Fetch.XHR).parseAs<GalleryDto>()

    private suspend fun cdn(): CdnDto = cdnConfig ?: client.get("$baseUrl/api/v2/cdn", Fetch.XHR)
        .parseAs<CdnDto>()
        .also { cdnConfig = it }

    private suspend fun thumbServer(): String = cdn().thumbServers.random()

    private companion object {
        const val BROWSE_QUERY = "pages:>0"
    }
}
