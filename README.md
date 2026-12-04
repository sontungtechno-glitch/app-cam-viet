# App Cam Viet

Ứng dụng Android giúp người nói tiếng Khmer học tiếng Việt (chuẩn Hà Nội), **offline-first**, đối tượng 13+.
Tài liệu dự án (quyết định, kiến trúc, schema): thư mục `app-cam-viet/docs/` trong file dự án (PROJECT_BRIEF, DECISIONS, ARCHITECTURE, TECH_DESIGN_PHASE1, ADS_CONSENT_REVIEW…).

## Cấu trúc
| Module | Vai trò | Cần Android SDK |
|---|---|---|
| `core:domain` | Logic thuần Kotlin: manifest, SHA-256, cài nội dung nguyên tử + rollback, ánh xạ ID, chính sách tần suất quảng cáo | Không |
| `tools:content-builder` | CLI: `content/` → `content.db` + manifest + pack_core, chặn build nội dung chưa duyệt | Không |
| `core:content` | Content DB (Room, chỉ đọc) | Có |
| `core:progress` | Progress DB (Room), migration, backup trước migration, xuất/nhập tiến độ, đối soát ID | Có |
| `core:assets` | Đọc install-time / fast-follow pack, kiểm tra toàn vẹn | Có |
| `core:ads` | UMP consent + GMA Next-Gen (P-008); định dạng quảng cáo thêm ở Phase 5 | Có |
| `core:designsystem` | Theme, token, AdContainer | Có |
| `app` | Application, Home tạm | Có |
| `asset_packs:pack_core` | Install-time asset pack (audio/ảnh A0 + A1) | Có |
| `content/` | Nguồn nội dung (YAML/CSV) | – |

Không có Android SDK, Gradle chỉ nạp hai module JVM (vẫn cần truy cập Google Maven để tải plugin Android).

## Lệnh
```bash
./gradlew :core:domain:test :tools:content-builder:test          # mọi máy
./gradlew :tools:content-builder:buildContent                      # build nội dung mẫu (dev)
./gradlew testDebugUnitTest assembleDebug bundleDebug              # cần Android SDK
```
Build nội dung phát hành (không `--dev`) chỉ nhận nội dung `approved` + `safety_checked`.

## Phiên bản chính
AGP 9.5.3 (Kotlin tích hợp), Kotlin 2.4.21, Gradle 9.9.3, compileSdk 37, targetSdk 36, minSdk 24, Room 2.8.5, Compose 1.12, GMA Next-Gen 1.7.0, UMP 4.0.0. Xem `gradle/libs.versions.toml`.
