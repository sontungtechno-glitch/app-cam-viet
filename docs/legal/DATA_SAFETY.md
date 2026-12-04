# DATA SAFETY – bản nháp trả lời form Google Play

> **Trạng thái: BẢN NHÁP.** Không phải tư vấn pháp lý. Dựa trên code `main` (ac17265) và trang "Play data disclosure" của GMA Next-Gen SDK (truy cập 2026-12-04). AI QA phải đối chiếu lại với **merged manifest** và trang data disclosure **đúng phiên bản SDK phát hành** ở T6-04, rồi PO nhập vào Play Console › App content › Data safety.
> Nguyên tắc của Google: dữ liệu do SDK bên thứ ba gửi đi cũng tính là app thu thập; dữ liệu chỉ xử lý trên máy không phải khai báo; dữ liệu dùng cho quảng cáo không được coi là "ephemeral".

## 1. Câu hỏi tổng quát
| Câu hỏi | Trả lời | Lý do |
|---|---|---|
| App có thu thập hoặc chia sẻ loại dữ liệu người dùng bắt buộc khai báo không? | **Có** | GMA/UMP SDK gửi IP, định danh, tương tác, chẩn đoán |
| Mọi dữ liệu thu thập có được mã hóa khi truyền không? | **Có** | GMA SDK dùng TLS |
| Có cách để người dùng yêu cầu xóa dữ liệu không? | **Không** *(xem §4)* | Nhà phát triển không giữ dữ liệu nào; dữ liệu quảng cáo do Google kiểm soát |
| Tài khoản | App không có đăng nhập | |

## 2. Loại dữ liệu
| Nhóm › Loại | Thu thập | Chia sẻ | Bắt buộc/Tùy chọn | Mục đích | Ghi chú |
|---|---|---|---|---|---|
| Location › **Approximate location** | Có | Có | Bắt buộc | Advertising or marketing; Fraud prevention, security, and compliance; Analytics | Google suy ra từ địa chỉ IP. Đợt chính sách 07/2026 có hướng dẫn mới về vị trí → khai báo thận trọng. App **không** xin quyền vị trí nên không khai Precise location |
| App activity › **App interactions** | Có | Có | Bắt buộc | Advertising or marketing; Analytics; Fraud prevention | Lượt mở app, lượt chạm, xem quảng cáo |
| App info and performance › **Crash logs** | Có | Có | Bắt buộc | Analytics; Fraud prevention | Do GMA SDK (chẩn đoán SDK) |
| App info and performance › **Diagnostics** | Có | Có | Bắt buộc | Analytics; Fraud prevention | Thời gian chạy, hiệu năng, điện năng |
| Device or other IDs › **Device or other IDs** | Có | Có | Bắt buộc | Advertising or marketing; Analytics; Fraud prevention | Advertising ID, App set ID |
| Personal info (tên, email, ID người dùng, địa chỉ, SĐT…) | Không | Không | – | – | Không có tài khoản, không hỏi tuổi |
| Financial info, Health and fitness, Messages, Photos and videos, Audio, Files and docs, Calendar, Contacts, Web browsing | Không | Không | – | – | Không có quyền/tính năng tương ứng (micro để sau, D-014) |
| App activity › Other user-generated content, In-app search, Installed apps | Không | Không | – | – | Tiến độ học chỉ lưu trên máy |

"Bắt buộc" vì người dùng không tắt được việc SDK gửi các dữ liệu này khi app có quảng cáo (form đồng ý chỉ đổi cá nhân hóa). Nếu Google cho phép đánh dấu "tùy chọn" theo UMP, AI QA ghi chú khi đối chiếu.

## 3. Dữ liệu **không** khai báo (và vì sao)
| Dữ liệu | Lý do |
|---|---|
| Tiến độ học, cài đặt | Chỉ lưu trên máy (không rời thiết bị qua app) |
| Android Auto Backup của tiến độ/cài đặt | Do dịch vụ sao lưu hệ thống của Android/Google thực hiện theo cài đặt của người dùng, không gửi tới nhà phát triển. ⚠️ AI QA xác nhận lại hướng dẫn hiện hành của Google ở T6-04; dù thế nào vẫn nêu trong Privacy Policy §3 |
| File xuất `.cvprogress` | Người dùng chủ động xuất qua Storage Access Framework, nơi lưu do người dùng chọn (ngoại lệ "user-initiated action") |
| Bản ghi đồng ý UMP (TC string) | Lưu trên máy; khi gửi đi là một phần của ad request đã khai ở §2 |

## 4. Xóa dữ liệu
- Không có tài khoản → không thuộc yêu cầu "account deletion" của Google Play.
- Câu "Có cách để người dùng yêu cầu xóa dữ liệu?" → trả lời **Không** vì nhà phát triển không lưu dữ liệu; Privacy Policy §7 hướng dẫn xóa dữ liệu trên máy và đặt lại advertising ID. Nếu Play Console cho mô tả thêm, ghi: "No data is stored on developer servers. Users can delete on-device data by clearing app storage and reset their advertising ID in Android settings."

## 5. Huy hiệu và mục khác
- Families policy badge: **Không** (D-013).
- Independent security review: Không (chưa cần).

## 6. Kích hoạt cập nhật
Sửa tệp này và Data safety trên Play Console **trước** khi phát hành bản có: SDK mới (analytics, crash reporting, mediation), nâng GMA/UMP lên phiên bản có thay đổi data disclosure, tải nội dung qua mạng, ghi âm (D-014), đăng nhập, hoặc quyền mới (vị trí, micro…).

## Nguồn
- support.google.com/googleplay/android-developer/answer/10787469 (Data safety)
- developers.google.com/admob/android/next-gen/privacy/play-data-disclosure
- support.google.com/googleplay/android-developer/answer/17134731 (cập nhật chính sách 15/07/2026)
