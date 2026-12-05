# Vbee Audio Factory

Công cụ chạy hàng loạt ở **máy sản xuất** (không chạy trong app) để biến văn bản tiếng Việt **đã duyệt** thành thư viện audio offline (ARCHITECTURE §9, D-003, D-009, D-011).

```
content/units (approved) ─► chuẩn hóa + kiểm tra chính tả ─► Vbee API (giọng Hà Nội PO duyệt)
   ─► bản gốc WAV (kho riêng, ngoài git) ─► cắt lặng, chuẩn hóa -16 LUFS, giới hạn đỉnh -1.5 dBTP
   ─► Opus mono 24 kbps (content/audio, Git LFS) ─► QC tự động ─► audio_registry.csv ─► người nghe duyệt
```

## Cài đặt (một lần)
1. Python 3.11+, `ffmpeg` có libopus, `git lfs install`.
2. `pip install -r requirements.txt`
3. Khóa API: chép `vbee.env.example` thành `~/.config/camviet/vbee.env`, điền `VBEE_APP_ID`, `VBEE_ACCESS_TOKEN`, `chmod 600`. **Không bao giờ commit khóa.** Có thể dùng biến môi trường cùng tên thay cho file.
4. Trong `audio_factory.toml`:
   - `[voices.female]` và `[voices.male]`: `voice_code` (mã giọng Vbee Hà Nội PO duyệt), `voice_id` (nhãn ổn định, vd `vbee_hn_ngochuyen_v1`), `speed` (tốc độ đọc khi tạo, mặc định 0.9 = vừa phải), người duyệt, ngày. `default_voice` là giọng mặc định trong app.
   - `[compliance]` (D-011): tên gói trả phí, đường dẫn ảnh chụp/PDF điều khoản Vbee hôm tạo audio, hóa đơn. Thiếu thì lệnh tạo audio Vbee dừng.
   - `[paths] masters_dir`: kho bản gốc ngoài git (mặc định `~/CamViet/audio_masters`). Sao lưu thư mục này; Vbee chỉ giữ audio 3 ngày.

Chạy mọi lệnh trong `tools/audio-factory`: `python -m audio_factory <lệnh>`.

## Các lệnh
| Lệnh | Việc | Tốn tiền Vbee? |
|---|---|---|
| `check [--out report.md]` | Bước 2–4: chuẩn hóa dấu câu, bắt số viết bằng chữ số, ký tự lạ, âm tiết không phải tiếng Việt (tên riêng), câu > 300 ký tự. Chạy cả bản nháp. | Không |
| `extract --out script.csv` | Xuất danh sách câu cần audio từ `content/units` | Không |
| `plan` | Chạy thử: câu nào sẽ tạo, câu nào bị chặn (chưa duyệt), đã có, xung đột; số lần gọi API và số ký tự | Không |
| `sample [--voice male --voice-code <mã>] [--speeds 0.85,0.9,1.0] --yes` | Nghe thử: 5 câu đầu, mỗi giọng ở vài tốc độ, ra `build/samples/` (không vào registry). Dùng để PO chọn giọng và tốc độ | Có, ít |
| `generate --provider mock [--allow-draft]` | Chạy cả quy trình bằng giọng giả (âm sắc), ghi vào `build/mock-content`, không bao giờ vào `content/` | Không |
| `generate` | In kế hoạch rồi dừng | Không |
| `generate --yes` | Tạo audio thật bằng Vbee cho câu đã duyệt | **Có** |
| `review-sheet --out sheet.csv` | Xuất bảng cho người nghe bản ngữ (đường dẫn file, văn bản) | Không |
| `review --sheet sheet.csv` hoặc `review --ids … --status … --reviewer …` | Ghi kết quả nghe duyệt | Không |
| `verify [--deep]` | Registry khớp file (SHA-256, thời lượng), không có audio mock, một giọng cho mọi clip đã duyệt | Không |

Chọn câu: `--ids aud_vi_000001_v1,aud_vi_000002_v1`, `--limit 10`, `--voice female|male` (mặc định: mọi giọng đã cấu hình), hoặc `--script file.csv` (định dạng `content-handoff/audio_script_*.csv`: `audio_id,text_vi,source_ref,kind,context_track,status`).

## Quy tắc
- **Chỉ văn bản đã duyệt mới gửi Vbee**: từ vựng `review_status: approved`; câu ví dụ và hội thoại khi file `units/extended/*.yaml` có `review.vi: approved`. Audio chỉ là tiếng Việt nên không chờ duyệt Khmer.
- **Không sửa văn bản hiển thị.** Văn bản gửi Vbee (`text_spoken`) được suy ra: NFC, bỏ ngoặc kép, ` – ` giữa hai lượt nói thành ngắt câu, giữa các từ thành dấu phẩy, thêm dấu chấm cuối. Cách đọc tên riêng nằm ở `lexicon.csv` (vd Sokha → Xô-kha), người nghe bản ngữ xác nhận.
- **ID không bao giờ dùng lại.** Sửa văn bản của clip đã `approved` thì phải đổi ID sang `_v2` trong nội dung; công cụ báo `conflict` thay vì ghi đè.
- **Cache theo hàm băm** (văn bản đọc + giọng + tốc độ + tần số mẫu + lượt): không gọi lại API cho câu trùng hoặc khi chỉ đổi cài đặt âm lượng (`generate --force` xử lý lại từ bản gốc, không tốn tiền). Muốn Vbee đọc lại câu bị loại mà không đổi văn bản: `--ids … --take 2`.
- Registry được lưu sau **mỗi** clip, nên dừng giữa chừng không mất phần đã trả tiền.
- Mỗi lần chạy ghi `masters_dir/batches/<thời điểm>-vbee.json`: giọng, cài đặt, gói, SHA-256 ảnh chụp điều khoản, hóa đơn, kết quả từng clip. Báo cáo dễ đọc ở `build/reports/`.

## Hai giọng (nam, nữ)
Người học chọn giọng trong app; mỗi câu được tạo bằng cả hai giọng. Định dạng đã thống nhất với `tools/content-builder`:
- Registry: cột `voice` = `female` | `male`, một dòng cho mỗi (audio_id, voice), cùng `audio_id` và `text_vi`. Dòng không có cột `voice` được coi là `female`.
- File: `content/audio/<voice>/<2 số cuối>/<audio_id>_<voice>.opus`, vd `female/23/aud_vi_000123_v1_female.opus`. Mỗi giọng một thư mục để có thể đóng gói thành asset pack riêng.
- Duyệt riêng từng giọng (`review --ids … --voice male …`); bỏ `--voice` thì áp dụng cho cả hai.
- Dung lượng audio gấp đôi (A0 + A1 ≈ 54 MB → ≈ 108 MB), vượt mức 100 MB của `pack_core`: giọng thứ hai cần pack riêng (chờ PO chọn cách).

## Tốc độ đọc
Tốc độ "vừa phải" được đặt **khi tạo** bằng tham số `speed` của Vbee cho từng giọng (`[voices.*] speed`, mặc định 0.9). App phát file ở 1.0× và 0.75× khi nghe chậm. Đổi tốc độ thì đổi luôn `voice_id` (vd `_v2`) để biết clip nào tạo ở tốc độ nào; công cụ tự tạo lại vì khóa cache có tốc độ.

## Trạng thái duyệt (`review_status`)
`planned` → `generated` (QC tự động đạt) → `pron_checked` (người nghe bản ngữ, thanh điệu) → `qa_passed` (nghe trên máy thật, offline) → `approved`. Bất kỳ bước nào → `rejected` (bắt buộc ghi lý do). QC tự động không đạt cũng ghi `rejected` với ghi chú `auto-qc`. Chỉ `approved` vào bản phát hành (content-builder).

QC tự động: mono, ≥ 250 ms, độ to −16 ± 1 LUFS (±2.5 cho từ đơn < 1 s, vì R128 không đo chính xác clip quá ngắn), true peak ≤ −1 dBTP, không có khoảng lặng ≥ 1.5 s giữa clip, tốc độ 0.8–7 âm tiết/giây (bắt audio bị cắt hoặc đọc sai câu), cảnh báo nếu bản gốc chạm 0 dBFS.

## Nghe chậm
Theo P-007, app phát chậm bằng tốc độ trình phát (0.75×, đã có ở PR #4), không cần file riêng. Nếu nghe thử thấy kém, bật `[slow] enabled = true`: công cụ tạo thêm `<audio_id>_<voice>.slow.opus` bằng Vbee ở tốc độ giọng × 0.75 và ghi cột `file_slow` (content-builder cần đọc cột này trước khi app dùng).

## Vbee API (api-docs.vbee.vn, kiểm tra 2026-12-04)
- `POST https://api.vbee.vn/v1/tts`, header `Authorization: Bearer <token>`, `App-Id`.
- `mode: async` (Batch API, **mặc định**: gói Vbee hiện tại không có Realtime): Vbee bắt buộc `webhook_url` (để `https://example.com/…`, công cụ không dùng callback); công cụ hỏi trạng thái `GET /v1/tts/requests/{id}` rồi tải `audioLink` trên `vbee.vn` (link hết hạn sau ~3 phút). Máy chạy cần mở `api.vbee.vn`, `vbee.vn`, `*.vbee.vn`.
- `mode: sync` (Realtime API, cần gói có Realtime) cho câu ≤ 300 ký tự, trả luồng audio `wav` ngay.
- Lỗi 429 (quá nhiều yêu cầu đồng thời) được thử lại; 401, hết credit hoặc "not supported in user package" thì dừng cả lô.
- Chạy trong phiên cloud: lưu token làm network secret cho `api.vbee.vn` (Bearer) và đặt `VBEE_APP_ID`, `VBEE_AUTH=proxy` trong biến môi trường; token không bao giờ nằm trên máy chạy.

## Test
`python -m unittest discover -s tests` (cần ffmpeg). Chạy trên CI ở `.github/workflows/audio-factory.yml`, cùng `check` và `verify` trên `content/`.
