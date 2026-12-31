// Dùng số nguyên tăng dần mỗi khi phát hành bản cập nhật mới
version = 1

cloudstream {
    description = "Tiện ích mở rộng xem phim Tiếng Việt (Phim lẻ & Phim bộ) cho CloudStream"
    authors = listOf("cuonghcpc04375")

    /**
     * Trạng thái plugin:
     * 0: Ngừng hoạt động (Down)
     * 1: Hoạt động tốt (Ok)
     * 2: Chậm (Slow)
     * 3: Thử nghiệm (Beta-only)
     */
    status = 1

    tvTypes = listOf(
        "Movie",
        "TvSeries"
    )

    language = "vi"
    iconUrl = "https://www.google.com/s2/favicons?domain=github.com&sz=%size%"

    isCrossPlatform = true
}
