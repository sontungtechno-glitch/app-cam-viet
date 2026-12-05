# Khung chương trình (T2-01) – DRAFT

> Trạng thái: **draft**. Tiếng Việt chờ `reviewed_vi`; toàn bộ tiếng Khmer là bản nháp, **bắt buộc người bản ngữ duyệt** (`reviewed_km`, T2-02) trước khi `approved`.
> Một chương trình chung cho người học 13+. Biến thể `student` / `worker` chỉ ở cấp từ vựng, ví dụ, hội thoại, câu hỏi (P-005). Không nhân đôi bài học.

## Cách đọc thư mục
- `units/unit_*.yaml` – phần content-builder v1 đọc được: unit, bài học, từ vựng (có `context_track`, `audio`, `image`).
- `units/extended/unit_*.yaml` – phần mở rộng theo CONTENT_SCHEMA v2 (đề xuất): mục tiêu, điểm kiến thức + ví dụ theo nhóm, hội thoại, câu hỏi. Builder v1 bỏ qua thư mục con này.

## A0 · Nhập môn (đã soạn: 5 unit, 12 bài, 84 từ)
| Unit | Bài | Nội dung chính | Biến thể student / worker |
|---|---|---|---|
| 01 Chào hỏi | 001 Xin chào · 002 Giới thiệu bản thân · 003 Lời lịch sự | chào theo xưng hô, "ạ", tôi tên là…, xin lỗi / cảm ơn và câu đáp | chào bạn, cô giáo / chào đồng nghiệp; "mình" vs "tôi" |
| 02 Phát âm và thanh điệu | 004 Sáu thanh điệu · 005 Những âm khó | 6 thanh, đ/d, nh, ng, ph, ơ, ư (so với âm Khmer) | đi học / đi làm |
| 03 Số đếm | 006 Số 1–10 · 007 Hỏi số lượng và giá | 0–10, bao nhiêu / mấy, nghìn, đồng | lớp mấy / mấy giờ đi làm |
| 04 Xưng hô và gia đình | 008 Xưng hô theo tuổi · 009 Gia đình tôi | anh, chị, em, ông, bà, cô; có + số + người thân | chào cô giáo / chào anh đồng nghiệp |
| 05 Ở trường, ở chỗ làm | 010 Tôi đi học, tôi đi làm · 011 Đồ vật quanh ta · 012 Câu dùng trong lớp và nơi làm việc | nghề nghiệp, Cái này là gì? / Đây là…, câu cứu nguy khi không hiểu | học sinh, sinh viên, vở / công nhân, nhân viên, máy tính công ty |

## A1 · Sơ cấp (đã soạn: 8 unit, 24 bài, 167 từ, 2026-12-05)
Tiếng Việt: AI đã duyệt (PO giao, 2026-12-05) → bài và từ ở `reviewed_vi`, phần mở rộng `review.vi: approved`. Khmer: bản nháp, chờ người bản ngữ.

| Unit | Bài | Nội dung chính | Biến thể student / worker |
|---|---|---|---|
| a1_01 Thời gian | 001 Mấy giờ rồi? · 002 Ngày và thứ · 003 Lịch hằng ngày | giờ, rưỡi, kém; thứ trong tuần; lúc + giờ | vào lớp, thời khóa biểu / hết ca, ca làm |
| a1_02 Ăn uống | 004 Món ăn, đồ uống · 005 Gọi món · 006 Thanh toán | tính từ sau danh từ; Cho tôi + số + đơn vị; tính tiền; lời mời trước bữa ăn | căng tin / quán cơm |
| a1_03 Mua sắm | 007 Màu sắc và quần áo · 008 Hỏi giá, mặc cả · 009 Kích cỡ, đổi hàng | màu gì?; đắt, rẻ, bớt; … được không? | đồng phục, đồ dùng học tập / áo công ty, hóa đơn |
| a1_04 Đi lại | 010 Phương tiện · 011 Hỏi đường · 012 Vị trí | đi bằng + xe; rẽ trái, rẽ phải; A ở + vị trí + B; đội mũ bảo hiểm | đi học bằng xe đạp, cổng trường / đi làm bằng xe máy, công ty |
| a1_05 Nơi ở | 013 Phòng trong nhà · 014 Đồ đạc · 015 Thuê chỗ ở | có + số + phòng; bật / tắt; có … không? | ký túc xá / phòng trọ, tiền nhà |
| a1_06 Sức khỏe | 016 Cơ thể · 017 Bị ốm · 018 Đi khám, xin nghỉ | đau + bộ phận; bị + điều không tốt; xin phép + việc + vì | xin nghỉ học / xin nghỉ làm |
| a1_07 Sở thích và thời tiết | 019 Sở thích · 020 Thời tiết · 021 Mùa và kế hoạch cuối tuần | thích + V/N; trời + tính từ; sẽ + V | câu lạc bộ, thư viện / đưa gia đình đi chơi |
| a1_08 Ôn tập và giao tiếp tổng hợp | 022 Một ngày của tôi · 023 Hẹn gặp · 024 Gọi điện, nhắn tin | thường, rồi, sau đó, trước khi; từ chối lịch sự; nghe máy | ôn bài với bạn / ăn trưa với đồng nghiệp, gọi xin nghỉ |

An toàn nội dung (Unit 6): chỉ triệu chứng nhẹ, luôn khuyên đi khám bác sĩ, không nêu tên hay liều thuốc. "Hẹn gặp" (Unit 8) chỉ là hẹn học nhóm, ăn trưa với đồng nghiệp.

Phần đi kèm A1:
- Câu giao tiếp: `content/phrasebook/phrasebook_a1.json` (8 tình huống, 49 câu, cùng định dạng phrasebook_a0, dùng lại audio của câu trong bài).
- Góc văn hóa: `content/culture/culture_a1.json` (8 cảnh, mỗi unit một cảnh, kèm mô tả hình). Hình: `content/images/culture/<image_key>.webp` (phong cách B, 3:2, cao 480 px).
- Hình từ vựng: 60 từ có `image: img_000101…img_000160`; mô tả để vẽ ở `units/images_a1_briefs.csv`. Đã vẽ (Google Flow, 2026-12-05), chủ dự án duyệt, đăng ký trong `image_registry.csv`, file ở `content/images/` (WebP, 480 px, ~1,5 MB cả bộ).

## A2 (định hướng)
Công việc và học tập chi tiết, dịch vụ công (ngân hàng, bưu điện, giấy tờ), du lịch, kể chuyện quá khứ / kế hoạch tương lai.

## Quy tắc nội dung (nhắc lại)
- Lành mạnh, phù hợp 13+: không bạo lực, hẹn hò, rượu bia, cờ bạc, nội dung người lớn.
- Tên nhân vật trung tính: Sokha, Dara, Vanna (Khmer); Lan, Minh, Hoa, Nam (Việt). Không dùng tên người thật nổi tiếng.
- Giọng chuẩn Hà Nội: bố (không "ba" = cha), nghìn (không "ngàn").
- Ảnh: 2D flat vector, nhân vật teen/người lớn, không phong cách trẻ con.

## Dải ID
- `voc_000001`–`voc_099999`: từ vựng (A0: 000001–000100, A1: 000101–000300). Audio từ vựng `aud_vi_<cùng số>_v1`.
- `aud_vi_100001`+ : audio câu (ví dụ, hội thoại). Mỗi unit một khối 100: unit_a0_01 → 1000xx, a0_02 → 1001xx, … a0_05 → 1004xx. A1: mỗi BÀI một khối 100, les_a1_001 → `1010xx`, les_a1_002 → `1011xx` … les_a1_024 → `1034xx`.
- `img_000001`–`img_000100`: ảnh A0; `img_000101`+ : ảnh A1 (theo `image_registry.csv` / `images_a1_briefs.csv`).
- `phr_000001`–`phr_000100`: câu giao tiếp A0; `phr_000101`+ : A1.
- ID con: `kp_<cấp>_<bài>_<nn>`, `dlg_…`, `q_…` (vd `q_a0_001_02`).
