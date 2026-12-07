import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "NHentai"
    versionCode = 3
    contentWarning = ContentWarning.NSFW
    libVersion = "1.6"

    // Source IDs are kept from the original NHentai extension so existing library entries keep working.
    listOf(
        "all" to 7309872737163460316L,
        "en" to 3122156392225024195L,
        "ja" to 4726175775739752699L,
        "zh" to 2203215402871965477L,
    ).forEach { (language, sourceId) ->
        source {
            lang = language
            baseUrl = "https://nhentai.net"
            id = sourceId
        }
    }

    deeplink {
        path("/g/..*")
    }
}
