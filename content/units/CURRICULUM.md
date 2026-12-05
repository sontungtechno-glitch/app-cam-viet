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

## A1 · Sơ cấp (dàn ý, chưa soạn)
| Unit | Chủ đề | Mục tiêu | Biến thể student / worker |
|---|---|---|---|
| a1_01 | Thời gian | giờ, ngày, thứ, tháng; lịch hằng ngày | thời khóa biểu / ca làm việc |
| a1_02 | Ăn uống | gọi món, khen, thanh toán | căng tin / quán cơm gần chỗ làm |
| a1_03 | Mua sắm | giá, mặc cả nhẹ, màu sắc, kích cỡ | đồ dùng học tập / chợ, siêu thị |
| a1_04 | Đi lại | hỏi đường, phương tiện, vị trí | đi học bằng xe đạp / xe buýt, xe ôm công nghệ |
| a1_05 | Nơi ở | phòng, đồ đạc, thuê nhà | ký túc xá / phòng trọ |
| a1_06 | Sức khỏe | bộ phận cơ thể, triệu chứng, đi khám | xin phép nghỉ học / xin nghỉ làm |
| a1_07 | Sở thích và thời tiết | thể thao, âm nhạc, mùa | câu lạc bộ ở trường / cuối tuần |
| a1_08 | Ôn tập và giao tiếp tổng hợp | tình huống kết hợp A0–A1 | – |

## A2 (định hướng)
Công việc và học tập chi tiết, dịch vụ công (ngân hàng, bưu điện, giấy tờ), du lịch, kể chuyện quá khứ / kế hoạch tương lai.

## Quy tắc nội dung (nhắc lại)
- Lành mạnh, phù hợp 13+: không bạo lực, hẹn hò, rượu bia, cờ bạc, nội dung người lớn.
- Tên nhân vật trung tính: Sokha, Dara, Vanna (Khmer); Lan, Minh, Hoa, Nam (Việt). Không dùng tên người thật nổi tiếng.
- Giọng chuẩn Hà Nội: bố (không "ba" = cha), nghìn (không "ngàn").
- Ảnh: 2D flat vector, nhân vật teen/người lớn, không phong cách trẻ con.

## Dải ID
- `voc_000001`–`voc_099999`: từ vựng. Audio từ vựng `aud_vi_<cùng số>_v1`.
- `aud_vi_100001`+ : audio câu (ví dụ, hội thoại). Mỗi unit một khối 100: unit_a0_01 → 1000xx, a0_02 → 1001xx, … a0_05 → 1004xx. A1 bắt đầu từ khối `1010xx`.
- `img_000001`+ : ảnh, theo `image_registry.csv`.
- ID con: `kp_<cấp>_<bài>_<nn>`, `dlg_…`, `q_…` (vd `q_a0_001_02`).
