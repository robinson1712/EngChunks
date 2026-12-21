# EngChunks – 30 đầu việc độc lập (2 người)

Căn cứ: `docs/22521590_22521253_SE114_EngChunks.pdf` (mục 5, 6, 9).
Mỗi việc có thể làm riêng (mock dữ liệu/interface khi chưa có phần của người kia). Tick `[x]` khi xong.

- **Tú** (22521590 – `NguyenAnhTuJQK`): nội dung học, trò chơi, admin, xếp hạng, offline, Gemini.
- **Sơn** (22521253 – `robinson1712`): đăng nhập, trang chủ, luyện nói, sổ tay, lịch ôn, XP/streak, nhắc ôn.

## A. Tú – 15 việc

| # | Việc | Kết quả nghiệm thu |
|---|------|--------------------|
| 1 | [x] Thiết kế model `Topic`, `Question`, `Chunk` + dữ liệu mẫu 3 chủ đề × 4 câu × ~20 cụm | Có data class và file JSON seed |
| 2 | [ ] `ContentRepository` đọc topics/questions/chunks từ Firestore (chỉ bài Đã xuất bản) | Unit test với fake data |
| 3 | [ ] Bật Firestore offline persistence + cache bài đã tải | Tắt mạng vẫn mở được bài đã tải |
| 4 | [x] Màn **Chọn câu hỏi** (Compose + ViewModel) | Chọn 1 câu trong 3 chủ đề |
| 5 | [x] Màn **Chọn cụm**: xem nghĩa, nghe ví dụ bằng TextToSpeech, tích 1–3 cụm trong 5–7 cụm | Danh sách cụm tích được |
| 6 | [x] Trò chơi 1: nối cụm với nghĩa | Chấm đúng/sai, đếm lần sai |
| 7 | [x] Trò chơi 2: điền từ còn thiếu | Chấm đúng/sai |
| 8 | [x] Trò chơi 3: ghép mảnh thành câu | Chấm đúng/sai |
| 9 | [x] Gợi ý 3 mức (nghĩa, chữ cái đầu, câu mẫu) dùng chung cho 3 trò chơi | Ghi nhận mức gợi ý đã dùng |
| 10 | [x] Lưu/khôi phục phiên đang dở bằng Room (xoay màn hình, tắt app) | Mở lại đúng câu đang làm |
| 11 | [ ] Màn **Xếp hạng tuần**: top 20 XP + hạng của mình, truy vấn Firestore có index | Hiện dữ liệu gần nhất khi offline |
| 12 | [ ] Màn **Quản lý bài học** (admin): danh sách chủ đề/câu hỏi, tìm theo tên, lọc Nháp/Đã xuất bản/Ẩn | Chỉ admin vào được |
| 13 | [ ] Màn **Thêm/sửa bài học**: form câu hỏi, cụm, nghĩa, ví dụ, đáp án, gợi ý; validate tại trường; Nháp ↔ Xuất bản | Bài xuất bản hiện ở người học |
| 14 | [ ] Nhận xét chunk bằng Gemini qua Firebase AI Logic (prompt, JSON schema, App Check, timeout 8s, dự phòng chấm cụm trên máy) | Mất mạng vẫn có kết quả chấm máy |
| 15 | [x] Thanh báo ngoại tuyến + sync khi có mạng; unit test chấm điểm trò chơi và validate dữ liệu bài học | Test pass |

## B. Sơn – 15 việc

| # | Việc | Kết quả nghiệm thu |
|---|------|--------------------|
| 16 | [ ] Cấu hình Firebase project, `google-services.json`, Authentication, thêm dependency Firebase/Room/WorkManager | App build được |
| 17 | [ ] Màn **Đăng nhập/Đăng ký** email + quên mật khẩu, báo lỗi (sai mật khẩu, email sai, mất mạng) | Đăng nhập đúng |
| 18 | [ ] Đăng nhập Google + tạo `users/{uid}` + đăng xuất | Có hồ sơ user trên Firestore |
| 19 | [ ] Phân quyền learner/admin + Firestore Security Rules (XP tuần tăng tối đa 100/lần ghi) | Test bằng Firebase Emulator |
| 20 | [x] Màn **Trang chủ**: streak, XP tuần, số cụm cần ôn, 3 chủ đề, nút tiếp tục bài | Dữ liệu đúng theo user |
| 21 | [x] Màn **Luyện nói**: xin quyền micro, ghi âm, nghe lại | Ghi và phát lại được |
| 22 | [x] SpeechRecognizer chuyển lời nói thành chữ + chế độ gõ khi không có micro | Ra văn bản 2–4 câu |
| 23 | [x] Khớp cụm đã dùng theo danh sách biến thể (stay/stayed/staying) + kiểm tra độ dài 2–4 câu | Unit test khớp cụm |
| 24 | [x] Quy tắc hoàn thành lượt học (≥ ~20 từ và ≥ 1 cụm, hoặc người học tự xác nhận) + lưu `SessionResult` | Chưa đủ thì gợi ý nói lại |
| 25 | [x] Thuật toán lịch ôn 1→3→7→14 ngày (sai/dùng gợi ý → về 1; 14 ngày → Đã thuộc) | Unit test lịch ôn |
| 26 | [x] Màn **Sổ tay**: danh sách thẻ, tự thêm/sửa/xóa, tìm kiếm + lọc chủ đề/trạng thái, trạng thái rỗng | CRUD đầy đủ |
| 27 | [x] Màn **Ôn hôm nay**: ôn thẻ đến hạn, cập nhật lịch, báo khi không có thẻ | Thẻ đến hạn đúng ngày |
| 28 | [x] Tính XP (+10 / +5 / +5 mỗi cụm / +2 mỗi thẻ ôn) và streak theo giờ Việt Nam; ghi điểm tuần lên Firestore | Streak đúng qua nửa đêm |
| 29 | [x] Nhắc ôn hằng ngày bằng WorkManager + quyền thông báo Android 13+, bấm mở thẳng Ôn hôm nay | Thông báo đúng giờ |
| 30 | [x] Màn **Hồ sơ & cài đặt**: tên, streak, tổng XP, bật/tắt + chọn giờ nhắc (DataStore), đăng xuất | Cài đặt lưu được |

## C. Từ vựng (từ `data/So_tay_tu_vung.html`, 9.843 từ)

| # | Việc | Kết quả nghiệm thu |
|---|------|--------------------|
| 31 | [x] Chuyển HTML thành `assets/vocab.tsv`, Flashcard từ vựng (lật thẻ, nghe TTS, nhớ/chưa nhớ, lịch ôn) | Học được 10 thẻ/phiên |
| 32 | [x] Trò chơi nối từ với nghĩa cho từ vựng | Nối 5 cặp/vòng |
| 33 | [x] Trò chơi gõ chữ: thấy nghĩa, gõ từ tiếng Anh | Chấm đúng/sai, có gợi ý |
| 34 | [x] Chia 9.843 từ thành 492 bài × ~20 từ, chữ cái đầu rải đều | Unit test độ đều theo chữ cái |
| 35 | [x] Màn danh sách bài học từ vựng + học từng bài bằng 3 chế độ | Mở bài, học flashcard/nối/gõ theo bài |
| 36 | [x] Thiết kế lại giao diện theo thư mục `mãu giao diện` (theme, header, thanh điều hướng, Trang chủ, Từ vựng) | Build được, đúng phong cách mẫu |

## D. Giao diện mới và luyện nói

| # | Việc | Phụ trách | Kết quả nghiệm thu |
|---|------|-----------|--------------------|
| 37 | [x] Bảng màu xanh mới, font Baloo 2 + Nunito, chỉ giao diện sáng | Sơn | Build được, máy bật chế độ tối vẫn sáng |
| 38 | [x] Thanh điều hướng IELTS · Từ vựng · Ôn tập · Sổ tay; Trang chủ gộp vào tab IELTS | Tú | Hồ sơ mở từ góc trên, không còn Trang chủ |
| 39 | [x] Nội dung bài học IELTS đầy đủ: 6 chủ đề × 4 câu hỏi (Part 1–3), kho cụm theo chủ đề | Sơn | Học được khi không có mạng, test dữ liệu pass |
| 40 | [x] Bản đồ hành trình leo núi ở tab IELTS: 6 chặng, 24 trạm, gợi ý trạm tiếp theo | Tú | Chạm trạm mở câu hỏi, trạm đã học có dấu ✓ |
| 41 | [x] Chuỗi ngày, XP và bài đang học dở tính từ tiến độ thật trên máy | Sơn | Ôn thẻ, ôn từ và luyện nói đều được tính |
| 42 | [x] Màn kết quả sau khi nói: XP, cụm đã dùng, bài vừa nói, bài mẫu nghe được | Tú | Xong về bản đồ, Nói lại mở lại màn luyện nói |
| 43 | [x] Gợi ý 3 nấc trong lúc nói: ý tưởng, cụm từ, khung câu | Sơn | Mở dần từng nấc, cụm đã nói thì ẩn |
| 44 | [x] Lối Nói ngay: trả lời luôn theo ý mình, không qua trò chơi | Tú | Đủ 20 từ là xong, cụm tự dùng được tính và lưu vào sổ tay |
| 45 | [x] Logic luyện cụm: nhận ra, phân biệt, điền, ghép câu, tự đặt câu; câu sai quay lại một lần | Sơn | Test mọi cụm tạo được lượt luyện hợp lệ |
| 46 | [x] Màn luyện cụm một bài một màn, thay nối cụm / điền cụm / ghép câu trong đường IELTS | Tú | Luyện xong vào luyện nói, XP tính theo cụm đúng ngay |
| 47 | [x] Nội dung giao tiếp hằng ngày: 6 chủ đề, 12 bài, mỗi bài 3 cụm và một tình huống | Sơn | Test dữ liệu pass |
| 48 | [x] Tab Giao tiếp: bản đồ dòng sông, bài luyện cụm kết thúc bằng câu đáp lời | Tú | Học xong có ✓, cụm vào sổ tay, được cộng XP |
| 49 | [x] Ôn tập kiểu lật thẻ: thấy nghĩa, nói cụm, xem ví dụ, số hộp | Sơn | Lật thẻ rồi mới chấm, lịch ôn cập nhật |
| 50 | [x] Sổ tay thêm mục Bài đã nói: câu hỏi, bài của mình, cụm đã dùng, bài mẫu | Sơn | Nói xong là thấy trong danh sách |
| 51 | [x] Hồ sơ: số liệu học, mục tiêu tuần 3/5/7 ngày, xoá dữ liệu có hỏi lại | Sơn | Xoá xong số liệu về 0 |
| 52 | [x] Màn chào lần đầu: trình độ và mục tiêu tuần, đổi lại được trong Hồ sơ | Sơn | Mở app lần đầu thấy màn chào, lần sau vào thẳng |
| 53 | [x] Nội dung Học cùng Giọt: ý gợi sẵn và bài mẫu cho 24 câu, chấm nhắc câu theo từ | Tú | Test dữ liệu pass |
| 54 | [x] Linh vật Giọt: phản ứng khi luyện cụm, chúc mừng kèm pháo giấy khi xong | Tú | Làm đúng một câu thấy Giọt cười |
| 55 | [x] Học cùng Giọt: chạm chọn ý, nghe rồi nhắc câu, trả lời cả câu hỏi với từ khoá | Tú | Chạm hai lần có câu để nói |
| 56 | [x] Học cùng Giọt: bài mẫu nghe rồi nhắc từng câu, tổng kết, cộng XP nhưng không đánh dấu xong trạm | Tú | Nhắc thiếu từ thấy chỗ còn thiếu |

## Quy ước

- Mỗi việc 1 branch `feature/<số>-<tên-ngắn>`, xong thì tự tạo PR và tự merge vào `main` (xem [AGENTS.md](../AGENTS.md)). Không bắt buộc review chéo.
- Commit/push theo quy tắc trong [AGENTS.md](../AGENTS.md).
