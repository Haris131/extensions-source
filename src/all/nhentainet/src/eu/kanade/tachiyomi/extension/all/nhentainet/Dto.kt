package eu.kanade.tachiyomi.extension.all.nhentainet

import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.UpdateStrategy
import keiyoushi.utils.MarkdownDescription
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Serializable
class SearchDto(
    private val result: List<GalleryListItem>,
    @SerialName("num_pages") private val numPages: Int,
) {
    fun toMangasPage(page: Int, thumbServer: String) = MangasPage(
        result.map { it.toSManga(thumbServer) },
        page < numPages,
    )
}

@Serializable
class GalleryListItem(
    private val id: Int,
    @SerialName("english_title") private val englishTitle: String? = null,
    @SerialName("japanese_title") private val japaneseTitle: String? = null,
    private val thumbnail: String,
) {
    fun toSManga(thumbServer: String) = SManga.create().apply {
        url = id.toString()
        title = englishTitle?.takeIf { it.isNotBlank() }
            ?: japaneseTitle?.takeIf { it.isNotBlank() }
            ?: throw Exception("Title is mandatory")
        thumbnail_url = "$thumbServer/$thumbnail"
        update_strategy = UpdateStrategy.ONLY_FETCH_ONCE
    }
}

@Serializable
class GalleryDto(
    val id: Int,
    private val title: TitleDto,
    private val thumbnail: ImageDto,
    private val scanlator: String? = null,
    @SerialName("upload_date") val uploadDate: Long,
    private val tags: List<TagDto>,
    @SerialName("num_pages") private val numPages: Int,
    @SerialName("num_favorites") private val numFavorites: Int,
    val pages: List<PageDto>,
) {
    fun toSManga(thumbServer: String) = SManga.create().apply {
        url = id.toString()
        title = this@GalleryDto.title.preferred()
        thumbnail_url = "$thumbServer/${thumbnail.path}"
        status = SManga.COMPLETED
        update_strategy = UpdateStrategy.ONLY_FETCH_ONCE
        genre = tags.filter { it.type == "tag" || it.type == "category" }.joinToString { it.name }
        description = MarkdownDescription.Builder()
            .field("Pages", numPages.toString())
            .field("Favorites", numFavorites.toString())
            .field("Artists", tagsOf("artist"))
            .field("Groups", tagsOf("group"))
            .field("Parodies", tagsOf("parody"))
            .field("Characters", tagsOf("character"))
            .field("Languages", tagsOf("language"))
            .field("Scanlator", scanlator)
            .field("Uploaded", uploadedDate())
            .build()
    }

    private fun tagsOf(type: String) = tags.filter { it.type == type }.joinToString { it.name }

    private fun uploadedDate() = Instant.ofEpochSecond(uploadDate)
        .atZone(ZoneOffset.UTC)
        .format(DateTimeFormatter.ISO_LOCAL_DATE)
}

@Serializable
class TitleDto(
    private val english: String? = null,
    private val pretty: String? = null,
    private val japanese: String? = null,
) {
    fun preferred(): String = english?.takeIf { it.isNotBlank() }
        ?: pretty?.takeIf { it.isNotBlank() }
        ?: japanese?.takeIf { it.isNotBlank() }
        ?: throw Exception("Title is mandatory")
}

@Serializable
class ImageDto(val path: String)

@Serializable
class TagDto(val type: String, val name: String)

@Serializable
class PageDto(val path: String)

@Serializable
class CdnDto(
    @SerialName("image_servers") val imageServers: List<String>,
    @SerialName("thumb_servers") val thumbServers: List<String>,
)
