package com.tienichcs

import com.lagradost.cloudstream3.HomePageList
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.SearchResponseList
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.app
import com.lagradost.cloudstream3.fixUrl
import com.lagradost.cloudstream3.fixUrlNull
import com.lagradost.cloudstream3.mainPageOf
import com.lagradost.cloudstream3.mvvm.logError
import com.lagradost.cloudstream3.newEpisode
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.cloudstream3.newSubtitleFile
import com.lagradost.cloudstream3.newTvSeriesLoadResponse
import com.lagradost.cloudstream3.newTvSeriesSearchResponse
import com.lagradost.cloudstream3.toNewSearchResponseList
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.INFER_TYPE
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.StringUtils.encodeUri
import com.lagradost.cloudstream3.utils.loadExtractor
import com.lagradost.cloudstream3.utils.newExtractorLink
import org.jsoup.nodes.Element

/**
 * Khung Provider mẫu chuẩn CloudStream 3 (Tiếng Việt).
 *
 * Hướng dẫn tùy chỉnh nhanh cho nguồn phim hoặc server cá nhân của bạn:
 * 1. Đổi [mainUrl] thành địa chỉ website/API của bạn.
 * 2. Chỉnh lại danh sách danh mục trong [mainPage] và đường dẫn phân trang trong [getMainPage].
 * 3. Cập nhật các CSS selector trong [Selectors] (hoặc thay bằng parse JSON nếu nguồn dùng REST API).
 * 4. Cập nhật logic lấy link video (m3u8 / mp4 / embed) trong [loadLinks].
 */
class TienichcsProvider : MainAPI() {

    // TODO: Thay đổi URL này thành tên miền nguồn phim của bạn (không có dấu "/" ở cuối)
    override var mainUrl = "https://example.com"

    override var name = "Tienichcs"
    override var lang = "vi"
    override val hasMainPage = true
    override val hasQuickSearch = true
    override val supportedTypes = setOf(
        TvType.Movie,
        TvType.TvSeries
    )

    // Danh mục hiển thị trên màn hình Trang chủ của CloudStream
    override val mainPage = mainPageOf(
        "/phim-moi" to "Phim Mới Cập Nhật",
        "/phim-le" to "Phim Lẻ",
        "/phim-bo" to "Phim Bộ",
        "/hoat-hinh" to "Hoạt Hình"
    )

    /**
     * Tập trung toàn bộ CSS selector tại đây để dễ chỉnh sửa theo cấu trúc HTML của website.
     */
    private object Selectors {
        // Danh sách thẻ phim trên Trang chủ & Tìm kiếm
        const val ITEM_CARD = "article.movie-item, div.movie-item, li.item"
        const val ITEM_TITLE = "h3.title, a.title, .name"
        const val ITEM_LINK = "a[href]"
        const val ITEM_POSTER = "img"
        const val ITEM_BADGE = ".episode, .status, .badge"

        // Trang chi tiết phim
        const val DETAIL_TITLE = "h1.movie-title, h1.title, h1"
        const val DETAIL_POSTER = "meta[property=og:image], .poster img"
        const val DETAIL_PLOT = ".movie-description, .description, meta[name=description]"
        const val DETAIL_YEAR = ".year, .release-year"
        const val DETAIL_GENRES = ".genres a, .category a, .tags a"
        const val DETAIL_EPISODES = ".episode-list a, ul.episodes li a"
        const val DETAIL_PLAY_URL = "a.btn-watch, a.play-now"
        const val DETAIL_RECOMMENDATIONS = ".related-movies article, .recommendations .movie-item"

        // Trang phát video
        const val VIDEO_IFRAME = "iframe[src]"
        const val VIDEO_SOURCE = "video source[src]"
        const val SUBTITLE_TRACK = "track[kind=subtitles][src]"
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        return try {
            val url = "$mainUrl${request.data}?page=$page"
            val document = app.get(url).document
            val items = document.select(Selectors.ITEM_CARD).mapNotNull { it.toSearchResult() }
            newHomePageResponse(
                list = HomePageList(
                    name = request.name,
                    list = items,
                    isHorizontalImages = false
                ),
                hasNext = items.isNotEmpty()
            )
        } catch (e: Exception) {
            logError(e)
            newHomePageResponse(emptyList(), hasNext = false)
        }
    }

    override suspend fun search(query: String, page: Int): SearchResponseList? {
        return try {
            val url = "$mainUrl/tim-kiem?q=${query.encodeUri()}&page=$page"
            val document = app.get(url).document
            document.select(Selectors.ITEM_CARD)
                .mapNotNull { it.toSearchResult() }
                .toNewSearchResponseList()
        } catch (e: Exception) {
            logError(e)
            null
        }
    }

    override suspend fun load(url: String): LoadResponse {
        val document = app.get(url).document

        val title = document.selectFirst(Selectors.DETAIL_TITLE)?.text()?.trim()
            ?: document.title().trim()
        val poster = document.selectFirst(Selectors.DETAIL_POSTER)?.let { el ->
            el.attr("content").ifBlank { el.extractImageUrl() }
        }?.let { fixUrlNull(it) }
        val plotText = document.selectFirst(Selectors.DETAIL_PLOT)?.let { el ->
            el.attr("content").ifBlank { el.text() }
        }?.trim()
        val yearValue = document.selectFirst(Selectors.DETAIL_YEAR)
            ?.text()
            ?.let { Regex("""\d{4}""").find(it)?.value?.toIntOrNull() }
        val genres = document.select(Selectors.DETAIL_GENRES)
            .mapNotNull { it.text().trim().takeIf(String::isNotEmpty) }
        val recommendations = document.select(Selectors.DETAIL_RECOMMENDATIONS)
            .mapNotNull { it.toSearchResult() }

        // Kiểm tra danh sách tập phim để phân biệt Phim bộ (TvSeries) và Phim lẻ (Movie)
        val episodeElements = document.select(Selectors.DETAIL_EPISODES)
        if (episodeElements.size > 1) {
            val episodes = episodeElements.mapIndexedNotNull { index, ep ->
                val epHref = fixUrlNull(ep.attr("href")) ?: return@mapIndexedNotNull null
                val epTitle = ep.text().trim().ifBlank { "Tập ${index + 1}" }
                val epNumber = Regex("""\d+""").find(epTitle)?.value?.toIntOrNull() ?: (index + 1)
                newEpisode(epHref) {
                    name = epTitle
                    episode = epNumber
                }
            }
            return newTvSeriesLoadResponse(title, url, TvType.TvSeries, episodes) {
                posterUrl = poster
                plot = plotText
                year = yearValue
                tags = genres
                this.recommendations = recommendations
            }
        }

        val watchUrl = episodeElements.firstOrNull()?.attr("href")?.let { fixUrl(it) }
            ?: document.selectFirst(Selectors.DETAIL_PLAY_URL)?.attr("href")?.let { fixUrl(it) }
            ?: url

        return newMovieLoadResponse(title, url, TvType.Movie, watchUrl) {
            posterUrl = poster
            plot = plotText
            year = yearValue
            tags = genres
            this.recommendations = recommendations
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val document = app.get(data).document
        var foundLink = false

        // 1. Lấy phụ đề nếu trang có thẻ <track>
        document.select(Selectors.SUBTITLE_TRACK).forEach { track ->
            val subUrl = fixUrlNull(track.attr("src")) ?: return@forEach
            val subLang = track.attr("label").ifBlank { "Tiếng Việt" }
            subtitleCallback(newSubtitleFile(subLang, subUrl))
        }

        // 2. Lấy link phát trực tiếp (.m3u8 hoặc .mp4) từ thẻ <video><source>
        document.select(Selectors.VIDEO_SOURCE).forEach { source ->
            val streamUrl = fixUrlNull(source.attr("src")) ?: return@forEach
            val isHls = streamUrl.contains(".m3u8", ignoreCase = true)
            callback(
                newExtractorLink(
                    source = this.name,
                    name = if (isHls) "${this.name} HLS" else "${this.name} Direct",
                    url = streamUrl,
                    type = if (isHls) ExtractorLinkType.M3U8 else INFER_TYPE
                ) {
                    referer = "$mainUrl/"
                    quality = Qualities.Unknown.value
                }
            )
            foundLink = true
        }

        // 3. Nếu có iframe nhúng (embed), chuyển cho bộ extractor có sẵn của CloudStream xử lý
        document.select(Selectors.VIDEO_IFRAME).forEach { iframe ->
            val embedUrl = fixUrlNull(iframe.attr("src")) ?: return@forEach
            if (loadExtractor(embedUrl, "$mainUrl/", subtitleCallback, callback)) {
                foundLink = true
            }
        }

        return foundLink
    }

    private fun Element.toSearchResult(): SearchResponse? {
        val anchor = selectFirst(Selectors.ITEM_LINK) ?: return null
        val href = fixUrlNull(anchor.attr("href")) ?: return null
        val title = selectFirst(Selectors.ITEM_TITLE)?.text()?.trim()
            ?.takeIf(String::isNotEmpty)
            ?: anchor.attr("title").trim().takeIf(String::isNotEmpty)
            ?: anchor.text().trim().takeIf(String::isNotEmpty)
            ?: return null
        val poster = fixUrlNull(selectFirst(Selectors.ITEM_POSTER)?.extractImageUrl())
        val badge = selectFirst(Selectors.ITEM_BADGE)?.text().orEmpty()
        val isSeries = badge.contains("Tập", ignoreCase = true) ||
            badge.contains("Ep", ignoreCase = true) ||
            href.contains("phim-bo", ignoreCase = true)

        return if (isSeries) {
            newTvSeriesSearchResponse(title, href, TvType.TvSeries) {
                posterUrl = poster
            }
        } else {
            newMovieSearchResponse(title, href, TvType.Movie) {
                posterUrl = poster
            }
        }
    }

    private fun Element.extractImageUrl(): String? {
        return attr("data-src").ifBlank {
            attr("data-original").ifBlank {
                attr("src")
            }
        }.takeIf(String::isNotBlank)
    }
}
