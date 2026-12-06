# Khung chương trình (T2-01) – DRAFT

> Trạng thái: **draft**. Tiếng Việt chờ `reviewed_vi`; toàn bộ tiếng Khmer là bản nháp, **bắt buộc người bản ngữ duyệt** (`reviewed_km`, T2-02) trước khi `approved`.
> Một chương trình chung cho người học 13+. Biến thể `student` / `worker` chỉ ở cấp từ vựng, ví dụ, hội thoại, câu hỏi (P-005). Không nhân đôi bài học.

## Cách đọc thư mục
- `units/unit_*.yaml` – phần content-builder v1 đọc được: unit, bài học, từ vựng (có `context_track`, `audio`, `image`).
- `units/extended/unit_*.yaml` – phần mở rộng theo CONTENT_SCHEMA v2 (đề xuất): mục tiêu, điểm kiến thức + ví dụ theo nhóm, hội thoại, câu hỏi. Builder v1 bỏ qua thư mục con này.

## Phương pháp học (2026-12-05, theo định hướng của chủ dự án)
- Người học là người nước ngoài (người Khmer) **chưa biết gì về tiếng Việt**. Mọi hướng dẫn, giải thích, ghi chú, phản hồi cho người học viết bằng **tiếng Khmer**. Tiếng Việt chỉ là nội dung để học. Các trường `_vi` của giải thích là cho đội làm nội dung.
- Thứ tự: âm, rồi tiếng (âm tiết), rồi từ, rồi câu, rồi hội thoại. Bắt đầu bằng **Unit 0** (chữ và âm). Âm đơn được nối vào từ: mỗi thẻ từ vựng có nút **Đánh vần** (`content/spelling/`, đánh vần kiểu lớp 1, người học bấm Play). Không có màn hình Phát âm riêng (PO quyết định 2026-12-06).
- Mỗi bài theo 4 bước: nghe, nhắc lại, nhận ra, tự dùng. Bài sau dùng lại từ của bài trước. **Cuối mỗi unit có một bài Ôn tập.**
- Âm thanh **không tự phát**: câu nghe chỉ phát khi người học bấm Play. Lời hướng dẫn của câu nghe bắt đầu bằng "ចុចប៊ូតុងចាក់" (bấm nút phát).
- Ghi chú từ (`note`) hiện thẳng trên thẻ từ, nên viết bằng tiếng Khmer, có so sánh với âm Khmer khi giúp được.

## A0 · Nhập môn (đã soạn: 6 unit, 24 bài; bản đầu 5 unit, 12 bài, 84 từ)
| Unit | Bài | Nội dung chính | Biến thể student / worker |
|---|---|---|---|
| 00 Làm quen chữ và âm (học đầu tiên) | 013 Chữ cái tiếng Việt · 014 Một tiếng gồm những gì · 015 Dấu thanh · 016 Âm cuối · 019 Ôn tập | 29 chữ cái, 7 chữ riêng, f/j/w/z chỉ ở từ mượn; âm đầu + vần + thanh, viết cách từng tiếng; c/k/qu, g/gh, ng/ngh; 5 dấu; 8 âm cuối | chung |
| 01 Chào hỏi | 001 Xin chào · 002 Giới thiệu bản thân · 003 Lời lịch sự | chào theo xưng hô, "ạ", tôi tên là…, xin lỗi / cảm ơn và câu đáp | chào bạn, cô giáo / chào đồng nghiệp; "mình" vs "tôi" |
| 02 Phát âm và thanh điệu | 004 Sáu thanh điệu · 005 Những âm khó | 6 thanh, đ/d, nh, ng, ph, ơ, ư (so với âm Khmer) | đi học / đi làm |
| 03 Số đếm | 006 Số 1–10 · 017 Số 11–100 · 007 Hỏi số lượng và giá | 0–100, mươi / lăm / mốt / tư, tuổi, số điện thoại, bao nhiêu / mấy, nghìn, đồng | lớp mấy / mấy giờ đi làm |
| 04 Xưng hô và gia đình | 008 Xưng hô theo tuổi · 009 Gia đình tôi · 018 Gọi người lớn tuổi và họ hàng | anh, chị, em, ông, bà, cô; bác, chú, dì, cháu, con, thầy; có + số + người thân | chào cô giáo / chào anh đồng nghiệp |
| 05 Ở trường, ở chỗ làm | 010 Tôi đi học, tôi đi làm · 011 Đồ vật quanh ta · 012 Câu dùng trong lớp và nơi làm việc | nghề nghiệp, Cái này là gì? / Đây là…, câu cứu nguy khi không hiểu | học sinh, sinh viên, vở / công nhân, nhân viên, máy tính công ty |

## A1 · Sơ cấp (đã soạn: 8 unit, 24 bài, 167 từ, 2026-12-05)
Tiếng Việt: AI đã duyệt (PO giao, 2026-12-05) → bài và từ ở `reviewed_vi`, phần mở rộng `review.vi: approved`. Khmer: bản nháp, chờ người bản ngữ.

| Unit | Bài | Nội dung chính | Biến thể student / worker |
|---|---|---|---|
| a1_01 Thời gian | 001 Mấy giờ rồi? · 002 Ngày và thứ · 025 Ngày tháng và giờ kém · 003 Lịch hằng ngày | giờ, rưỡi, kém, đúng; thứ trong tuần; ngày – tháng – năm, mùng, tháng Tư, sinh nhật; lúc + giờ | vào lớp, thời khóa biểu / hết ca, ca làm |
| a1_02 Ăn uống | 004 Món ăn, đồ uống · 005 Gọi món · 006 Thanh toán | tính từ sau danh từ; Cho tôi + số + đơn vị; tính tiền; lời mời trước bữa ăn | căng tin / quán cơm |
| a1_03 Mua sắm | 026 Tiền Việt Nam · 007 Màu sắc và quần áo · 008 Hỏi giá, mặc cả · 009 Kích cỡ, đổi hàng | tờ tiền, đọc giá (dấu chấm, trăm rưỡi, triệu), tiền mặt, tiền lẻ, tiền thừa, chuyển khoản, quét mã; màu gì?; đắt, rẻ, bớt; … được không? | đồng phục, đồ dùng học tập / áo công ty, hóa đơn |
| a1_04 Đi lại | 010 Phương tiện · 011 Hỏi đường · 012 Vị trí | đi bằng + xe; rẽ trái, rẽ phải; A ở + vị trí + B; đội mũ bảo hiểm | đi học bằng xe đạp, cổng trường / đi làm bằng xe máy, công ty |
| a1_05 Nơi ở | 013 Phòng trong nhà · 014 Đồ đạc · 015 Thuê chỗ ở | có + số + phòng; bật / tắt; có … không? | ký túc xá / phòng trọ, tiền nhà |
| a1_06 Sức khỏe | 016 Cơ thể · 017 Bị ốm · 018 Đi khám, xin nghỉ | đau + bộ phận; bị + điều không tốt; xin phép + việc + vì | xin nghỉ học / xin nghỉ làm |
| a1_07 Sở thích và thời tiết | 019 Sở thích · 020 Thời tiết · 021 Mùa và kế hoạch cuối tuần | thích + V/N; trời + tính từ; sẽ + V | câu lạc bộ, thư viện / đưa gia đình đi chơi |
| a1_08 Ôn tập và giao tiếp tổng hợp | 022 Một ngày của tôi · 023 Hẹn gặp · 024 Gọi điện, nhắn tin | thường, rồi, sau đó, trước khi; từ chối lịch sự; nghe máy | ôn bài với bạn / ăn trưa với đồng nghiệp, gọi xin nghỉ |

Mỗi unit A0 (00–05) và A1 (01–07) có thêm một bài **Ôn tập** ở cuối: A0 019–024, A1 027–033. Unit a1_08 đã là bài tổng hợp.

An toàn nội dung (Unit 6): chỉ triệu chứng nhẹ, luôn khuyên đi khám bác sĩ, không nêu tên hay liều thuốc. "Hẹn gặp" (Unit 8) chỉ là hẹn học nhóm, ăn trưa với đồng nghiệp.

Phần đi kèm A1:
- Câu giao tiếp: `content/phrasebook/phrasebook_a1.json` (8 tình huống, 49 câu, cùng định dạng phrasebook_a0, dùng lại audio của câu trong bài).
- Góc văn hóa: `content/culture/culture_a1.json` (8 cảnh, mỗi unit một cảnh, kèm mô tả hình). Hình: `content/images/culture/<image_key>.webp` (phong cách B, 3:2, cao 480 px).
- Hình từ vựng: 60 từ có `image: img_000101…img_000160`; mô tả để vẽ ở `units/images_a1_briefs.csv`. Đã vẽ (Google Flow, 2026-12-05), chủ dự án duyệt, đăng ký trong `image_registry.csv`, file ở `content/images/` (WebP, 480 px, ~1,5 MB cả bộ).

## A2 · Sơ cấp (đã soạn: 8 unit, 24 bài + 8 bài Ôn tập, 166 từ, 2026-12-06)
Cùng phương pháp với A1: mỗi bài đi từ âm (bài đầu mỗi unit có một điểm phát âm, `type: pronunciation`) → từ (thẻ từ có nút Đánh vần) → câu ví dụ (all / student / worker) → hội thoại → câu hỏi (ghép từ, nghe chọn nghĩa, ngữ pháp, nghe rồi xếp câu). Mọi hướng dẫn cho người học bằng tiếng Khmer. Bài dễ trước, khó sau: kể việc đã qua và kế hoạch (dùng ở mọi unit sau), rồi học tập, công việc, dịch vụ, giấy tờ, du lịch, cuối cùng so sánh và nêu ý kiến.
Tiếng Việt: AI đã duyệt (PO giao, 2026-12-06). Khmer: bản nháp, chờ người bản ngữ.

| Unit | Bài | Nội dung chính | Biến thể student / worker |
|---|---|---|---|
| a2_01 Chuyện đã qua | 001 Hôm qua bạn làm gì? · 002 Rồi hay chưa? · 003 Kể một chuyến đi · 025 Ôn tập | đã + V; hôm kia, tuần trước, năm ngoái; … chưa? – Rồi / Chưa; bao giờ đầu câu và cuối câu; đầu tiên, sau đó, cuối cùng; phát âm đã / đá | thư viện, bài tập / công ty cũ, báo cáo |
| a2_02 Kế hoạch và ước mơ | 004 Đang, sắp và sẽ · 005 Tôi định… · 006 Ước mơ và mục tiêu · 026 Ôn tập | đã / đang / sắp / sẽ; định, có lẽ, chắc chắn; muốn trở thành; để + mục đích; phát âm sẽ / xe | bài mới, ôn bài / ca làm, chuyển ca |
| a2_03 Học tập | 007 Môn học · 008 Bài kiểm tra và điểm · 009 Hỏi thầy cô, nhờ bạn · 027 Ôn tập | môn học; khó / dễ, không … lắm, hơi …; được + điểm, thi đỗ / trượt, phải; nhờ lịch sự, Từ này nghĩa là gì?; phát âm kh | môn học, điểm / khóa học, giấy khám sức khỏe |
| a2_04 Công việc | 010 Ở nơi làm việc · 011 Nhận việc và báo cáo · 012 Tìm việc làm thêm · 028 Ôn tập | làm ở + nơi, đồng nghiệp, lương; phải / cần / kịp, đến muộn; đã từng / chưa bao giờ, có thể, phỏng vấn; phát âm âm cuối ng | bạn cùng lớp, chưa đi làm thêm / tăng ca, phỏng vấn |
| a2_05 Ngân hàng và bưu điện | 013 Ở ngân hàng · 014 Ở bưu điện · 015 Đặt hàng, nhận hàng · 029 Ôn tập | tài khoản, thẻ, rút / gửi tiền, không nói mật khẩu cho ai; gửi + đồ + cho + người, phí, địa chỉ; khi + việc, giao hàng; phát âm âm đầu ng | bố mẹ gửi tiền, thư cho cô / lương vào tài khoản, người giao hàng |
| a2_06 Giấy tờ và thủ tục | 016 Điền thông tin · 017 Hộ chiếu và thị thực · 018 Xếp hàng và hỏi thủ tục · 030 Ôn tập | các ô trên mẫu đơn (họ và tên, ngày sinh, quốc tịch, nghề nghiệp, chữ ký); còn hạn / hết hạn / gia hạn, mang theo; lấy số, quầy, đến lượt, những + N; phát âm ngh | điền đơn ở trường, học phí / gia hạn thị thực qua công ty |
| a2_07 Du lịch | 019 Đặt phòng khách sạn · 020 Mua vé tàu xe · 021 Tham quan · 031 Ôn tập | phòng đơn / đôi, đêm, nhận / trả phòng; vé khứ hồi / một chiều, ga, bến xe; nổi tiếng về, Đẹp quá!, nhờ chụp ảnh; phát âm âm cuối m / n | đi với lớp, Văn Miếu / công ty đặt phòng, xe khách |
| a2_08 So sánh và nêu ý kiến | 022 So sánh · 023 Nêu ý kiến · 024 Cuộc sống ở Việt Nam · 032 Ôn tập | hơn, nhất, giống / khác; Tôi nghĩ là…, theo tôi, đồng ý, tại sao – vì; trước đây / bây giờ, quen, vẫn; phát âm ơ / ô / o | cao nhất lớp, môn lịch sử / ca sáng đông hơn, ý kiến của anh |

An toàn nội dung: ngân hàng nhắc không bao giờ nói mật khẩu cho ai (có câu hỏi riêng); "việc làm thêm" chỉ ở quán ăn, quán cà phê; không có hẹn hò, rượu bia. Địa danh (Hạ Long, Huế, Hồ Gươm, Văn Miếu) giữ chữ Việt trong câu Khmer.
Phần đi kèm A2 (2026-12-06):
- Câu giao tiếp: `content/phrasebook/phrasebook_a2.json` (8 tình huống, mỗi unit một tình huống, 68 câu). 52 câu dùng lại audio của bài; 16 câu mới hay dùng ngoài đời (rút tiền, trả phòng, xin nghỉ, không đồng ý lịch sự…) có audio riêng `aud_vi_1064xx`, tiếng Việt AI duyệt (`tools/audio-factory/approvals/vi_phrasebook_a2.csv`).
- Góc văn hóa: `content/culture/culture_a2.json` (8 cảnh: "Ăn cơm chưa?", kỳ nghỉ hè, Văn Miếu, giờ nghỉ trưa, trả tiền bằng mã QR, họ tên người Việt, vịnh Hạ Long, ba miền). Hình đang vẽ bằng Google Flow.
- Luyện nghe: tự lấy từ, câu ví dụ và hội thoại của các bài A2 đã học (không cần dữ liệu riêng); vẫn chỉ phát khi người học bấm Play.
- Tranh cảnh hội thoại: mô tả 24 cảnh ở `units/images_a2_dialogue_briefs.csv` (`img_000801`–`img_000824`), gắn vào hội thoại khi trường `image` của hội thoại (PR 21) đã vào main.
- App: nhãn "Sơ cấp · A2" cho câu giao tiếp và văn hóa, huy hiệu "Về đích A2".

## Quy tắc nội dung (nhắc lại)
- Lành mạnh, phù hợp 13+: không bạo lực, hẹn hò, rượu bia, cờ bạc, nội dung người lớn.
- Tên nhân vật trung tính: Sokha, Dara, Vanna (Khmer); Lan, Minh, Hoa, Nam (Việt). Không dùng tên người thật nổi tiếng.
- Giọng chuẩn Hà Nội: bố (không "ba" = cha), nghìn (không "ngàn").
- Ảnh: 2D flat vector, nhân vật teen/người lớn, không phong cách trẻ con.

## Dải ID
- `voc_000001`–`voc_099999`: từ vựng (A0: 000001–000100, A1: 000101–000300; từ 2026-12-05 A0 bổ sung dùng 000301+ vì dải A0 đã hết; A2: 000501–000800). Audio từ vựng `aud_vi_<cùng số>_v1`.
- `aud_vi_100001`+ : audio câu (ví dụ, hội thoại). Mỗi unit một khối 100: unit_a0_01 → 1000xx, a0_02 → 1001xx, … a0_05 → 1004xx. A1: mỗi BÀI một khối 100, les_a1_001 → `1010xx`, les_a1_002 → `1011xx` … les_a1_024 → `1034xx`. Bổ sung 2026-12-05: unit_a0_00 → `1006xx`, les_a0_017 → `1007xx`, les_a0_018 → `1008xx`, les_a1_025 → `1035xx`, les_a1_026 → `1036xx`. A2: mỗi BÀI một khối 100, les_a2_001 → `1040xx` … les_a2_024 → `1063xx`. Bài Ôn tập chỉ dùng lại audio sẵn có.
- `aud_vi_200001`+ : clip đánh vần của mục Phát âm (`content/pronunciation/`). Mục này có ID riêng: `prg_nn` (nhóm), `prn_nnnnnn` (từ).
- `aud_vi_200176`+ : clip đánh vần của từ vựng (`content/spelling/spelling.json`, tạo bằng `python -m audio_factory.spelling`). Chuỗi đọc giống nhau dùng chung một clip, kể cả clip 2000xx và clip từ vựng.
- `img_000001`–`img_000100`: ảnh A0; `img_000101`+ : ảnh A1 (theo `image_registry.csv` / `images_a1_briefs.csv`).
- `phr_000001`–`phr_000100`: câu giao tiếp A0; `phr_000101`–`phr_000200`: A1; `phr_000201`–`phr_000300`: A2. Câu giao tiếp mới (không có trong bài) của A0 dùng audio `aud_vi_1005xx`, của A2 dùng `aud_vi_1064xx`.
- `img_000801`–`img_000824`: tranh cảnh hội thoại A2 (`images_a2_dialogue_briefs.csv`, mỗi bài một cảnh). Tranh Góc văn hóa đặt tên theo `image_key` (`content/images/culture/<key>.webp`).
- ID con: `kp_<cấp>_<bài>_<nn>`, `dlg_…`, `q_…` (vd `q_a0_001_02`).
