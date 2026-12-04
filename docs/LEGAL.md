# LEGAL – Nghĩa vụ pháp lý và hồ sơ tuân thủ cửa hàng (T0-06, T7-03)

> **Phiên bản cấu hình: V1.2** · 2026-12-04 · Phụ trách: AI MASTER · Trạng thái: **BẢN NHÁP**, các câu hỏi §4 đã có quyết định (2026-12-04)
> ⚠️ **Đây không phải tư vấn pháp lý.** Tài liệu tóm tắt chính sách công khai tại ngày 2026-12-04 để PO ra quyết định. Trước khi phát hành, PO nên nhờ luật sư (ít nhất về luật Việt Nam và GDPR) đọc lại Privacy Policy và các khai báo.
> Liên quan: D-002, D-012, D-013, D-014, P-008 (ACCEPTED), P-010, P-011 (PROPOSED), ADS_CONSENT_REVIEW.md, TECH_DESIGN_PHASE1 §6.

## 0. Bộ hồ sơ
| Tệp | Nội dung | Dùng ở đâu |
|---|---|---|
| `docs/LEGAL.md` (tệp này) | Nghĩa vụ theo thị trường, checklist Play Console, câu hỏi mở | Nội bộ |
| `docs/legal/privacy-policy/` | Privacy Policy để đăng: `en.md` (bản gốc), `vi.md`, `km.md` (nháp, cần người bản ngữ duyệt), hướng dẫn Google Sites | URL công khai + màn Cài đặt › Quyền riêng tư |
| `docs/legal/DATA_SAFETY.md` | Bản nháp trả lời form Data safety | Play Console › App content › Data safety |
| `docs/legal/CONTENT_RATING.md` | Câu trả lời dự kiến cho bảng hỏi IARC, Target audience, Ads, Advertising ID | Play Console › App content |

## 1. Dữ liệu app thực sự xử lý (cơ sở cho mọi khai báo)
Đối chiếu code `main` (commit ac17265): `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, `core/ads`.

| Dữ liệu | Ở đâu | Rời khỏi máy? | Ghi chú |
|---|---|---|---|
| Tiến độ học (bài đã học, điểm, thời điểm học) | `progress/progress.db` | Chỉ qua Android Auto Backup (bản sao lưu Google của người dùng) hoặc khi người dùng tự xuất file `.cvprogress` | Không có máy chủ của nhà phát triển |
| Cài đặt (ngôn ngữ, âm thanh…) | DataStore `settings.preferences_pb` | Như trên | |
| Trạng thái đồng ý quảng cáo (TC string) | SharedPreferences của UMP/GMA | Không sao lưu (theo thiết bị) | Gửi kèm ad request |
| IP, định danh thiết bị (Advertising ID, App set ID), tương tác với quảng cáo, chẩn đoán | GMA Next-Gen SDK, UMP SDK | **Có**, gửi tới Google | Mục đích: quảng cáo, phân tích, chống gian lận (trang data disclosure của Google) |
| Tuổi, ngày sinh, tên, email, số điện thoại, danh bạ, vị trí chính xác, micro, ảnh | – | – | **Không thu thập** (D-013, D-014, ARCHITECTURE §7) |

Quyền Android: chỉ `INTERNET`, `ACCESS_NETWORK_STATE` (khai báo trong app) và `com.google.android.gms.permission.AD_ID` (do SDK quảng cáo gộp vào manifest; cần xác nhận trong merged manifest ở T6-04). Không có tài khoản, không có analytics, không có crash reporting bên thứ ba (TECH_DESIGN_PHASE1: "Analytics: chưa có").

**Hệ quả:** nếu sau này thêm analytics, crash reporting, tải gói bài qua mạng, đăng nhập hoặc ghi âm (D-014), phải cập nhật cả 3 tệp trong `docs/legal/` **trước** khi phát hành bản đó.

## 2. Nghĩa vụ theo thị trường (T0-06)
| Thị trường | Luật áp dụng | Hiện trạng (2026-12-04) | Việc phải làm cho app này |
|---|---|---|---|
| **Campuchia** (ưu tiên, D-012) | Chưa có luật bảo vệ dữ liệu cá nhân chung. Dự thảo Luật Bảo vệ Dữ liệu Cá nhân (MPTC) đang lấy ý kiến, có hội thảo thẩm định tháng 8/2026, chưa ban hành. Hiện có Luật Thương mại điện tử 2019 (Điều 32: biện pháp bảo mật hợp lý cho dữ liệu người tiêu dùng) | Chưa có nghĩa vụ đăng ký | Privacy Policy có bản **tiếng Khmer**; bảo mật hợp lý (TLS do SDK lo); theo dõi dự thảo, xem lại khi luật được thông qua |
| **Việt Nam** | Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15 và Nghị định 356/2025/NĐ-CP, hiệu lực 01/01/2026. Áp dụng cả với tổ chức/cá nhân nước ngoài xử lý dữ liệu của công dân Việt Nam | Có hiệu lực | App gần như không tự xử lý dữ liệu cá nhân; dữ liệu đi qua SDK quảng cáo Google. Cần: Privacy Policy tiếng Việt; đồng ý quảng cáo rõ ràng, chủ động (UMP); ⚠️ trẻ em từ 7 tuổi cần đồng ý của cả trẻ và người đại diện, nhóm 13–15 thuộc diện này nếu app bị coi là bên kiểm soát dữ liệu quảng cáo → đã quyết Q3: luôn không cá nhân hóa tại Việt Nam. Ghi nhận: doanh nghiệp siêu nhỏ, nhỏ và khởi nghiệp có miễn trừ hoặc ân hạn 5 năm về DPO và đánh giá tác động (điều kiện: không xử lý dữ liệu nhạy cảm, ≤ 100.000 chủ thể). PO là cá nhân hay doanh nghiệp quyết định áp dụng khoản nào → luật sư xác nhận |
| **EEA / UK / Thụy Sĩ** | GDPR, UK GDPR, ePrivacy | Có hiệu lực | **Không phát hành ở khu vực này (D-016).** Play Console bỏ chọn 27 nước EU, Iceland, Liechtenstein, Na Uy, Vương quốc Anh, Thụy Sĩ → không cần đại diện Điều 27. Lưới an toàn cho người dùng vẫn tải được (VPN, đi du lịch, cài ngoài Play): giữ form đồng ý UMP, giữ quảng cáo không cá nhân hóa ở vùng GDPR (P-010) và giữ các mục GDPR trong Privacy Policy. Muốn mở lại: luật sư xác nhận + đại diện EU/UK nếu cần, PO duyệt |
| **Hoa Kỳ** | COPPA (FTC); luật bảo mật bang (CCPA/CPRA…); luật "App Store Accountability" (Texas, Utah, Louisiana) | COPPA có hiệu lực. CCPA có ngưỡng doanh thu (> 25 triệu USD…) nên khó áp dụng giai đoạn đầu. Texas SB 2420 (01/01/2026) bị tòa tạm đình chỉ 12/2025; Utah: nghĩa vụ nhà phát triển từ 06/05/2027; Louisiana: 01/07/2026 hoặc 2027 (nguồn mâu thuẫn, cần xác nhận) | App không hướng tới trẻ dưới 13 (D-013), không hỏi tuổi → COPPA áp dụng theo "biết thực tế". Nếu biết một người dùng dưới 13: không có dữ liệu để xóa trên máy chủ; Privacy Policy nêu cách liên hệ. Thông báo luật bang Mỹ đã có trong UMP. Play Age Signals API: Google không bắt buộc; app không có tài khoản, không mua trong app → xem quyết định Q5 |
| **Toàn cầu – Google Play** | Developer Program Policies: User Data, Data safety, Ads, Content Ratings, Target audience; AdMob policies | Đợt cập nhật 15/07/2026: app chưa có content rating không được có mặt trên Play; Data safety bổ sung hướng dẫn vị trí gần đúng/chính xác; yêu cầu đăng ký app (developer verification) | Xem §3 |

## 3. Checklist Play Console (T7-03)
| # | Mục Play Console | Việc cần làm | Nguồn trong bộ hồ sơ | Ai |
|---|---|---|---|---|
| 1 | Privacy policy | Đăng Privacy Policy lên **URL công khai, không phải PDF, không chặn theo vùng**, có bản Khmer/Việt/Anh; dán URL vào Play Console. Gợi ý: Google Sites hoặc GitHub Pages của repo công khai riêng (repo app đang private) | PRIVACY_POLICY.md | PO |
| 2 | Privacy Policy trong app | Liên kết "Chính sách quyền riêng tư" trong Cài đặt › Quyền riêng tư, cạnh nút "Tùy chọn quyền riêng tư" của UMP (ADS_CONSENT_REVIEW §3). Mở bằng trình duyệt ngoài; khi offline hiện thông báo kèm URL | – | AI Android Engineer (Phase 5) |
| 3 | Ads | Khai báo **Có quảng cáo** | CONTENT_RATING.md §3 | PO |
| 4 | App access | Mọi tính năng truy cập được, không cần đăng nhập | CONTENT_RATING.md §5 | PO |
| 5 | Content rating | Trả lời bảng hỏi IARC, hạng mục "Reference, News, or Educational" | CONTENT_RATING.md §1 | PO |
| 6 | Target audience and content | 13–15, 16–17, 18+; không chọn dưới 13; app không hấp dẫn chủ yếu trẻ em; không tham gia Families (D-013) | CONTENT_RATING.md §2 | PO |
| 7 | Data safety | Theo bản nháp; đối chiếu lại trang data disclosure của GMA Next-Gen đúng phiên bản phát hành | DATA_SAFETY.md | PO + AI QA (T6-04) |
| 8 | Advertising ID | Khai báo **Có dùng Advertising ID**, mục đích Quảng cáo/Phân tích | CONTENT_RATING.md §4 | PO |
| 9 | Government apps, Financial features, Health, News | Không | CONTENT_RATING.md §5 | PO |
| 10 | Đăng ký app / xác minh nhà phát triển | Kiểm tra trang Home của Play Console | – | PO |
| 10b | Countries / regions | Chọn mọi nước **trừ** 27 nước EU (Áo, Bỉ, Bulgaria, Croatia, Síp, Séc, Đan Mạch, Estonia, Phần Lan, Pháp, Đức, Hy Lạp, Hungary, Ireland, Ý, Latvia, Litva, Luxembourg, Malta, Hà Lan, Ba Lan, Bồ Đào Nha, Romania, Slovakia, Slovenia, Tây Ban Nha, Thụy Điển), Iceland, Liechtenstein, Na Uy, Vương quốc Anh, Thụy Sĩ (D-016). Kiểm tra lại danh sách trước khi phát hành | – | PO |
| 11 | Store listing | Tiếng Khmer trước (D-012); hình ảnh, ngôn ngữ hướng teen/người lớn, không nhân vật trẻ con (PROJECT_BRIEF §3); không hứa "không quảng cáo"; ghi rõ "Có quảng cáo" | – | T7-02, PO |
| 12 | Account deletion | Không áp dụng (app không có tài khoản) | DATA_SAFETY.md §4 | – |

## 4. Quyết định (đóng 2026-12-04)
PO duyệt phần quảng cáo, bỏ thị trường EEA/UK/Thụy Sĩ (11:51, D-016), cung cấp thông tin nhà phát triển và giao các mục còn lại cho AI chọn phương án an toàn nhất (tin nhắn PO 11:43). Thay đổi code quảng cáo do luồng Phase 1 thực hiện, không nằm trong PR tài liệu này.

| # | Câu hỏi | Quyết định | Ai quyết |
|---|---|---|---|
| Q1 | `max_ad_content_rating = T` mâu thuẫn xếp hạng app dự kiến 3+/Everyone | **Hạ xuống G** cho mọi request (sửa P-008) | PO |
| Q2 | Thông tin bên kiểm soát dữ liệu | **Shan Song VN**, email liên hệ `sontung.techno@gmail.com`. Không ghi địa chỉ (email đủ làm kênh liên hệ). **Số điện thoại không đưa vào trang công khai** (PO xác nhận 2026-12-04 11:45); nếu Play Console bắt buộc số điện thoại cho hồ sơ nhà phát triển thì nhập ở đó (Google chỉ hiển thị theo quy định của Play) | PO (thông tin); AI (không công khai SĐT) |
| Q3 | Việt Nam: đồng ý quảng cáo cá nhân hóa của người dùng 13–15 | **Luôn quảng cáo không cá nhân hóa tại Việt Nam** | PO |
| P-010 | EEA/UK/Thụy Sĩ: luôn không cá nhân hóa | **Áp dụng** như lưới an toàn (khu vực này không được phát hành, D-016) | PO (11:43) |
| Q4 | Đại diện tại EU/UK (GDPR Điều 27) | **Không cần: không phát hành ở EEA/UK/Thụy Sĩ** (D-016, PO 11:51: "nếu phức tạp thì bỏ thị trường châu Âu"). Xem lại khi PO muốn mở thị trường này | PO |
| Q5 | Hoa Kỳ và luật App Store Accountability | Phát hành như D-012. App không tài khoản, không mua trong app, không chat. Chưa tích hợp Play Age Signals API (Google không bắt buộc, đang beta). **Rà lại trước 01/04/2027** (trước hạn Utah 06/05/2027) và khi Louisiana/Texas có hiệu lực chắc chắn | AI |
| Q6 | Nơi đăng Privacy Policy | **Google Sites** (miễn phí, URL công khai, không chặn vùng, không cần repo công khai). Một trang, ba ngôn ngữ (Khmer, Việt, Anh) | AI; PO tạo trang bằng tài khoản Google của mình |

## 5. Bảo trì
- Xem lại tệp này và `docs/legal/` khi: thêm/bớt SDK, nâng phiên bản GMA/UMP, thêm tính năng mạng, đổi đối tượng, mỗi đợt cập nhật chính sách Google Play (thường tháng 4, 7, 10), và trước mỗi lần phát hành lớn.
- Mỗi lần sửa Privacy Policy: cập nhật "Ngày hiệu lực", lưu bản cũ.

## Nguồn (truy cập 2026-12-04)
- Google Play – Data safety: support.google.com/googleplay/android-developer/answer/10787469
- Google Play – User Data policy: support.google.com/googleplay/android-developer/answer/10144311
- Google Play – Policy announcement 15/07/2026: support.google.com/googleplay/android-developer/answer/17134731
- Google Play – Content ratings: support.google.com/googleplay/android-developer/answer/188189
- Google Play – Play Age Signals API: support.google.com/googleplay/android-developer/answer/16569691
- AdMob GMA Next-Gen – Play data disclosure: developers.google.com/admob/android/next-gen/privacy/play-data-disclosure
- Việt Nam: CMS, "Demystifying Vietnam's New Laws Regulating Data" (cms.law); Vietnam Briefing, "Decree 356" (vietnam-briefing.com/news/vietnam-personal-data-protection-regulation-decree-356.html)
- Campuchia: DLA Piper Data Protection Laws of the World – Cambodia; MPTC, hội thảo thẩm định dự thảo Luật Bảo vệ Dữ liệu Cá nhân (mptc.gov.kh, 08/2026)
- Hoa Kỳ: FPF, "TX/UT/LA App Store Accountability Act Comparison Chart" (06/2026)
