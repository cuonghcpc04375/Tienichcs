# Tienichcs — CloudStream Extension Repository

Kho tiện ích mở rộng xem phim Tiếng Việt cho ứng dụng **CloudStream 3**, hỗ trợ Phim lẻ (`Movie`), Phim bộ (`TvSeries`), danh mục Trang chủ, Tìm kiếm và tự động build file `.cs3` qua GitHub Actions.

## Cách cài đặt vào CloudStream

1. Mở ứng dụng **CloudStream** trên Android / Android TV.
2. Vào **Cài đặt (Settings)** → **Tiện ích mở rộng (Extensions)** → **Thêm kho lưu trữ (Add repository)**.
3. Nhập đường dẫn kho lưu trữ:
   ```text
   https://raw.githubusercontent.com/cuonghcpc04375/Tienichcs/main/repo.json
   ```
4. Bấm **Thêm kho (Add Repository)**, sau đó chọn tải **Tienichcs**.

> **Lưu ý:** GitHub Actions sẽ tự động build nhánh `builds` (chứa các file `.cs3` và `plugins.json`) mỗi khi bạn push code lên nhánh `main`. Đảm bảo **Settings → Actions → General → Workflow permissions** đang bật **Read and write permissions**.

## Cấu trúc dự án

- `repo.json`: File khai báo kho tiện ích cho CloudStream.
- `build.gradle.kts` & `settings.gradle.kts`: Cấu hình Gradle chuẩn CloudStream 3 (tự động nhận mọi thư mục provider mới).
- `TienichcsProvider/`: Module tiện ích mẫu Tiếng Việt:
  - `TienichcsProvider/build.gradle.kts`: Khai báo phiên bản, mô tả, ngôn ngữ (`vi`) và loại nội dung (`Movie`, `TvSeries`).
  - `TienichcsProvider/src/main/kotlin/com/tienichcs/TienichcsPlugin.kt`: Điểm khởi chạy plugin (`@CloudstreamPlugin`).
  - `TienichcsProvider/src/main/kotlin/com/tienichcs/TienichcsProvider.kt`: Logic lấy danh mục Trang chủ, Tìm kiếm, Chi tiết phim/tập phim và Link phát video (`m3u8` / `mp4` / `embed` + phụ đề).
- `.github/workflows/build.yml`: Tự động biên dịch `.cs3`, tạo `plugins.json` và đẩy lên nhánh `builds`.

## Tùy chỉnh theo nguồn phim của bạn

Mở [TienichcsProvider.kt](TienichcsProvider/src/main/kotlin/com/tienichcs/TienichcsProvider.kt) và chỉnh sửa các phần đã được chú thích sẵn:

1. **`mainUrl`**: Thay `https://example.com` bằng địa chỉ website hoặc media server của bạn.
2. **`mainPage`**: Đổi đường dẫn và tên các danh mục hiển thị ở Trang chủ.
3. **`Selectors`**: Chỉnh các CSS selector cho khớp với HTML của trang nguồn (hoặc đổi sang parse JSON bằng `tryParseJson` nếu nguồn cung cấp REST API).
4. **`loadLinks`**: Điều chỉnh cách lấy link `.m3u8`, `.mp4`, phụ đề hoặc iframe embed.
5. Tăng `version` trong `TienichcsProvider/build.gradle.kts` mỗi khi phát hành bản cập nhật mới để CloudStream tự nhận thông báo cập nhật.

## Build & kiểm thử trên máy cá nhân

```bash
# Build file .cs3 cho TienichcsProvider
./gradlew TienichcsProvider:make

# Build toàn bộ plugin và tạo build/plugins.json
./gradlew make makePluginsJson

# Cài trực tiếp lên thiết bị Android qua ADB (chế độ debug/prerelease)
./gradlew TienichcsProvider:deployWithAdb
```