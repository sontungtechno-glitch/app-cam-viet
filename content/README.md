# Nguồn nội dung

Nguồn duy nhất cho Content DB. `tools/content-builder` đọc thư mục này và tạo `content.db` + manifest.

- `levels.yaml` – cấp độ
- `units/*.yaml` – mỗi file một unit: bài học + từ vựng
- `audio_registry.csv` – audio_id ↔ văn bản ↔ voice_id ↔ trạng thái duyệt; do `tools/audio-factory` ghi, không sửa tay (ARCHITECTURE §9)
- `image_registry.csv` – ảnh
- `audio/`, `images/` – file phát hành (Opus mono, WebP). `audio/` lưu bằng Git LFS (`git lfs install` trước khi clone/pull).
- `id_history.yaml` – ID đã đổi (`redirects`) hoặc đã xóa (`tombstones`). Không bao giờ dùng lại ID.
- `release/previous_ids.txt` – ID của bản phát hành trước, để builder bắt lỗi xóa ID mà không khai báo.

⚠️ Nội dung mẫu hiện tại là **draft**, bản dịch Khmer chưa được người bản ngữ duyệt. Builder chỉ đưa vào bản phát hành nội dung `approved` + `safety_checked: true`; chế độ `--dev` cho phép draft để phát triển.
