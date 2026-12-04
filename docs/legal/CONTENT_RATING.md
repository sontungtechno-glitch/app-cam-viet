# CONTENT RATING và các khai báo App content – ghi chú

> **Trạng thái: BẢN NHÁP.** Câu trả lời dự kiến cho Play Console › Policy › App content. Kết quả xếp hạng do IARC tính từ câu trả lời; không tự chọn được. Trả lời trung thực theo nội dung **thực tế** của bản phát hành (sau T6-01). Từ đợt chính sách 07/2026: app chưa có xếp hạng không được có mặt trên Google Play.

## 1. Bảng hỏi IARC
- **Email liên hệ IARC:** [EMAIL QUYỀN RIÊNG TƯ hoặc email nhà phát triển]
- **Hạng mục:** *Reference, News, or Educational*

| Nhóm câu hỏi | Trả lời dự kiến | Căn cứ |
|---|---|---|
| Bạo lực, máu, sợ hãi | Không | PROJECT_BRIEF §3: không bạo lực |
| Nội dung tình dục, khỏa thân, hẹn hò | Không | Không hẹn hò, không nội dung người lớn |
| Ngôn ngữ thô tục | Không | Kiểm duyệt nội dung T2-02, T6-01 |
| Ma túy, rượu bia, thuốc lá | Không | Không rượu bia. ⚠️ Kiểm tra từ vựng chủ đề "mua bán", "dịch vụ": nếu có từ như "bia", "rượu" chỉ để học từ vựng, hỏi lại PO vì có thể phải trả lời "có nhắc tới" |
| Cờ bạc (thật hoặc mô phỏng) | Không | Không cờ bạc; phần thưởng Rewarded không phải cờ bạc |
| Nội dung gây tranh cãi, thù ghét, phân biệt đối xử | Không | |
| Người dùng tương tác / giao tiếp với nhau | Không | Không chat, không mạng xã hội |
| Chia sẻ thông tin cá nhân của người dùng với bên khác | Không (người dùng không chia sẻ được gì trong app) | Dữ liệu SDK quảng cáo khai ở Data safety, không phải ở đây |
| Chia sẻ vị trí của người dùng với người dùng khác | Không | |
| Mua hàng kỹ thuật số trong app | Không | Không có Play Billing ở bản đầu |
| Trình duyệt web / truy cập Internet không giới hạn | Không | Chỉ mở Privacy Policy bằng trình duyệt ngoài |

**Kết quả dự kiến:** mức thấp nhất (ví dụ ESRB Everyone, PEGI 3, USK 0, IARC 3+). ⚠️ Xem LEGAL.md **Q1**: quảng cáo phải phù hợp xếp hạng của app, trong khi code đang đặt `max_ad_content_rating = T`. Đề xuất PG/G, chờ PO.

## 2. Target audience and content
| Mục | Trả lời |
|---|---|
| Nhóm tuổi | **13–15, 16–17, 18+** (D-013); không chọn 12 tuổi trở xuống |
| App có thể hấp dẫn trẻ em không? | **Không** – kèm giải thích: "Vietnamese course for Khmer-speaking teens and adults; topics are school, work, shopping, travel, services and daily life; no child characters; store listing targets teens and adults." Chỉ đúng khi T3-01 và store listing (T7-02) tuân thủ PROJECT_BRIEF §3 |
| Families program | Không tham gia |
| Hệ quả | App có người dùng 13–17 → Google áp dụng yêu cầu bảo vệ thanh thiếu niên; giữ `max_ad_content_rating` không vượt quá mức phù hợp (Q1) |

## 3. Ads
- **App có chứa quảng cáo:** Có (P-008). Store listing hiện nhãn "Có quảng cáo".

## 4. Advertising ID
- **App có dùng Advertising ID:** Có, qua GMA SDK.
- Mục đích: Advertising or marketing; Analytics; Fraud prevention, security, and compliance.
- Ghi chú kỹ thuật: quyền `com.google.android.gms.permission.AD_ID` do SDK gộp vào manifest; AI QA xác nhận trong merged manifest (T6-04). Không gỡ quyền này nếu khai "Có".

## 5. Các khai báo khác
| Mục | Trả lời |
|---|---|
| App access | Tất cả tính năng dùng được không cần đăng nhập hay mã truy cập |
| Government app | Không |
| Financial features | Không có |
| Health | Không có tính năng sức khỏe |
| News app | Không |
| COVID-19 / contact tracing | Không |
| Data safety | Xem DATA_SAFETY.md |

## 6. Khi nào phải làm lại bảng hỏi
Thêm tính năng tương tác giữa người dùng, mua trong app, nội dung mới chạm chủ đề nhạy cảm, hoặc khi Google/IARC ghi đè xếp hạng.

## Nguồn
- support.google.com/googleplay/android-developer/answer/188189 (Content ratings)
- support.google.com/googleplay/android-developer/answer/17134731 (cập nhật 15/07/2026)
