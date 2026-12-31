# StudyHeros – 30 đầu việc độc lập (2 người)

Căn cứ: `docs/22521590_22521253_SE114_EngChunks.pdf` (mục 5, 6, 9).
Mỗi việc có thể làm riêng (mock dữ liệu/interface khi chưa có phần của người kia). Tick `[x]` khi xong.

- **Tú** (22521590 – `NguyenAnhTuJQK`): nội dung học, trò chơi, admin, xếp hạng, offline, Gemini.
- **Sơn** (22521253 – `robinson1712`): đăng nhập, trang chủ, luyện nói, sổ tay, lịch ôn, XP/streak, nhắc ôn.

## A. Tú – 15 việc

| # | Việc | Kết quả nghiệm thu |
|---|------|--------------------|
| 1 | [x] Thiết kế model `Topic`, `Question`, `Chunk` + dữ liệu mẫu 3 chủ đề × 4 câu × ~20 cụm | Có data class và file JSON seed |
| 2 | [x] `ContentRepository` đọc topics/questions/chunks từ Firestore (chỉ bài Đã xuất bản; admin đọc tất cả) qua `ContentSync`: gộp vào Room theo `updatedAt`, bài bị gỡ khỏi máy chủ thì ẩn trên máy, bài có sẵn trong app vẫn giữ khi máy chủ trống; tải khi mở app, khi có mạng lại, khi vai trò đổi và bằng nút Cập nhật trong Hồ sơ | Unit test `ContentMerge`/`ContentDocs` với fake data; thử trên Firestore Emulator: thêm/ẩn bài trên máy chủ thì app đổi theo |
| 3 | [x] Bật Firestore offline persistence (bộ nhớ đệm trên đĩa 100 MB) + cache bài đã tải trong Room; đọc từ bộ nhớ đệm khi mất mạng thì không ẩn nhầm bài | Tắt mạng (gỡ kết nối emulator) vẫn mở được bài đã tải |
| 4 | [x] Màn **Chọn câu hỏi** (Compose + ViewModel) | Chọn 1 câu trong 3 chủ đề |
| 5 | [x] Màn **Chọn cụm**: xem nghĩa, nghe ví dụ bằng TextToSpeech, tích 1–3 cụm trong 5–7 cụm | Danh sách cụm tích được |
| 6 | [x] Trò chơi 1: nối cụm với nghĩa | Chấm đúng/sai, đếm lần sai |
| 7 | [x] Trò chơi 2: điền từ còn thiếu | Chấm đúng/sai |
| 8 | [x] Trò chơi 3: ghép mảnh thành câu | Chấm đúng/sai |
| 9 | [x] Gợi ý 3 mức (nghĩa, chữ cái đầu, câu mẫu) dùng chung cho 3 trò chơi | Ghi nhận mức gợi ý đã dùng |
| 10 | [x] Lưu/khôi phục phiên đang dở bằng Room (xoay màn hình, tắt app): bảng `lesson_session` (database v3) giữ bước đang làm, kết quả/điểm các bài đã xong và tiến độ trong bài (câu thứ mấy, cặp đã nối, từ đã xếp, lời đã nói); `LessonViewModel` ghi mỗi thay đổi | Mở lại đúng câu đang làm, unit test `LessonSession`/codec, instrumented test migration 2→3 |
| 11 | [x] Màn **Xếp hạng tuần** (mở từ Trang chủ): top 20 XP tuần này và tuần trước từ `leaderboard/{tuần}/entries` sắp theo `xp` (index khai báo trong `firestore.indexes.json`), cùng XP cùng hạng, huy chương top 3; thẻ **hạng của bạn** (ngoài top thì đếm số người hơn điểm bằng truy vấn count), số XP cần để vượt người trên hoặc vào top; gửi điểm mới nhất trước khi xem; mất mạng thì hiện bản đã lưu kèm giờ cập nhật; khách được mời đăng nhập | Hiện dữ liệu gần nhất khi offline; unit test `Leaderboard`, test rules truy vấn top 20 và count |
| 12 | [x] Màn **Quản lý bài học** (admin): danh sách chủ đề/câu hỏi, tìm theo tên, lọc Nháp/Đã xuất bản/Ẩn và chủ đề, đổi trạng thái/xoá nhanh, đẩy toàn bộ bài lên Firestore; vào từ Hồ sơ khi có vai trò admin, bị bỏ quyền thì tự thoát | Chỉ admin vào được (thử đổi role trên Firestore Emulator); unit test `AdminFilter` |
| 13 | [x] Màn **Thêm/sửa bài học**: form câu hỏi, cụm (5–10, thêm/xoá/đổi thứ tự), nghĩa, ví dụ, nghĩa ví dụ, biến thể, đáp án, gợi ý, tạo chủ đề mới; validate tại trường (`LessonForm`, khớp Security Rules); Nháp ↔ Xuất bản ↔ Ẩn; hỏi trước khi bỏ thay đổi; lưu Room rồi gửi Firestore | Bài xuất bản hiện ở người học (thử trên máy ảo + Firestore Emulator); unit test `LessonForm` |
| 14 | [x] Nhận xét câu tự trả lời ở màn Kết quả bằng Gemini (`gemini-3.5-flash-lite`) qua Firebase AI Logic: prompt bọc câu trả lời chống chèn lệnh, JSON schema (câu nói tự nhiên hơn, tối đa 2 lỗi, nhận xét từng cụm, bước tiếp theo), App Check (debug token / Play Integrity), timeout 8 giây; hỏi đồng ý trước khi gửi chữ (không gửi âm thanh), tắt được trong Hồ sơ; luôn có nhận xét **chấm cụm trên máy** khi chưa đồng ý, mất mạng hoặc AI lỗi | Mất mạng vẫn có kết quả chấm máy; AI lỗi thì báo và hiện phần chấm máy; unit test `AiFeedback` |
| 15 | [x] Thanh báo ngoại tuyến + sync khi có mạng; unit test chấm điểm trò chơi và validate dữ liệu bài học | Test pass |

## B. Sơn – 15 việc

| # | Việc | Kết quả nghiệm thu |
|---|------|--------------------|
| 16 | [x] Cấu hình Firebase project, `google-services.json`, Authentication, thêm dependency Firebase (Auth, Firestore)/Room/WorkManager/DataStore | App build được |
| 17 | [x] Màn **Đăng nhập/Đăng ký** email + quên mật khẩu, báo lỗi (sai mật khẩu, email sai, mất mạng): kiểm tra từng ô trước khi gửi (`AuthForm`), đăng ký đặt tên hiển thị và gửi email xác minh, email đặt lại mật khẩu tiếng Việt, mã lỗi Firebase đổi sang câu tiếng Việt. Cần bật **Email/Password** trong Firebase Console → Authentication | Báo lỗi từng ô, gửi được email quên mật khẩu trên máy ảo; unit test `AuthForm` |
| 18 | [x] Đăng nhập Google + tạo `users/{uid}` + đăng xuất: hồ sơ tạo lần đầu với vai trò learner, cập nhật tên/ảnh mỗi lần đăng nhập, theo dõi vai trò trực tiếp (nhớ trên máy khi mất mạng), Hồ sơ hiện vai trò và trạng thái máy chủ; bản debug nối được Firestore Emulator | Có hồ sơ user trên Firestore Emulator; đổi role thành admin thì app nhận ngay; unit test `UserProfile` |
| 19 | [x] Phân quyền learner/admin + Firestore Security Rules (XP tuần tăng tối đa 100/lần ghi): `firebase/firestore.rules` cho hồ sơ, sổ tay, lịch sử, bảng xếp hạng, nội dung bài học (người học chỉ đọc bài Đã xuất bản, chỉ admin sửa, không tự nâng quyền) | Test bằng Firebase Emulator: `cd firebase && npm test` (26 test) |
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

## C. Từ vựng (từ TDict, 7.101 từ; trước đây là `data/So_tay_tu_vung.html`)

| # | Việc | Kết quả nghiệm thu |
|---|------|--------------------|
| 31 | [x] Chuyển HTML thành `assets/vocab.tsv`, Flashcard từ vựng (lật thẻ, nghe TTS, nhớ/chưa nhớ, lịch ôn) | Học được 10 thẻ/phiên |
| 32 | [x] Trò chơi nối từ với nghĩa cho từ vựng | Nối 5 cặp/vòng |
| 33 | [x] Trò chơi gõ chữ: thấy nghĩa, gõ từ tiếng Anh | Chấm đúng/sai, có gợi ý |
| 34 | [x] Chia 9.843 từ thành 492 bài × ~20 từ, chữ cái đầu rải đều | Unit test độ đều theo chữ cái |
| 35 | [x] Màn danh sách bài học từ vựng + học từng bài bằng 3 chế độ | Mở bài, học flashcard/nối/gõ theo bài |
| 36 | [x] Thiết kế lại giao diện theo thư mục `mãu giao diện` (theme, header, thanh điều hướng, Trang chủ, Từ vựng) | Build được, đúng phong cách mẫu |
| 38 | [x] Từ vựng trên màn hình khoá: thông báo công khai hiện từ, phiên âm, nghĩa; nút "Từ khác"; tự đổi từ mỗi 15 phút–3 giờ; bật/tắt trong Hồ sơ | Hiện trên màn hình khoá, unit test chọn từ |
| 39 | [x] Luyện nói: mở rộng từ 3 lên 10 chủ đề (Gia đình, Du lịch, Ăn uống, Sức khoẻ, Công nghệ, Mua sắm, Thời tiết và môi trường), mỗi chủ đề 4 câu hỏi, 12 cụm từ | Trang chủ hiện 10 chủ đề, unit test dữ liệu mẫu |
| 40 | [x] Luyện nói: mỗi chủ đề 10 câu hỏi (thêm 6 câu cho mỗi chủ đề, dùng lại cụm từ sẵn có) | Mỗi chủ đề hiện 10 câu, unit test dữ liệu mẫu |
| 41 | [x] Luyện nói: mỗi câu hỏi gợi ý 10 cụm (mỗi chủ đề tăng lên 20 cụm); kiểm tra dữ liệu cho phép 5–10 cụm | Màn chọn cụm hiện 10 cụm, unit test dữ liệu mẫu |
| 42 | [x] Điền cụm còn thiếu: gợi ý bằng bản dịch tiếng Việt của cả câu thay vì nghĩa của cụm | Màn chơi hiện nghĩa cả câu |
| 43 | [x] Chọn cụm muốn học: phải chọn ít nhất 3, tối đa 6 cụm mới bắt đầu luyện được | Nút "Bắt đầu luyện" chỉ bật khi đủ 3–6 cụm, unit test chọn cụm |
| 44 | [x] Chấm điểm bài học: bài chơi đúng hết 100, sai 1 lần 87, 2 lần 73, 3 lần 50, sai 4 lần trượt và tự chuyển bài; luyện nói tính theo % từ đúng; màn tổng kết điểm và lưu điểm vào lịch sử | Unit test cách tính điểm, màn kết quả sau bài nói |
| 45 | [x] Điểm bài học: ghép câu 2 lần chạm sai tính 1 lỗi; ô chọn sai tô nền đỏ ở cả 3 bài; bỏ dòng "Sai x/4 · Điểm"; xong mỗi bài hiện cửa sổ báo điểm | Cửa sổ điểm sau mỗi bài, unit test quy đổi lỗi ghép câu |
| 46 | [x] Luyện nói: chọn bao nhiêu cụm thì nói bấy nhiêu câu (mỗi cụm 1 câu ví dụ, nói lần lượt); điểm luyện nói là trung bình các câu | Màn nói hiện "Câu x/n", unit test điểm nhiều câu |
| 47 | [x] Rà lại giao diện: bộ thành phần dùng chung (thẻ phẳng, nút 52dp, thanh tiến độ, ô lựa chọn, trạng thái rỗng), áp cho mọi màn; bỏ màu cứng ở màn bài từ vựng; tab "Từ vựng"; hỏi trước khi xoá thẻ | Build được, đúng cả chế độ sáng/tối và mọi bảng màu |
| 48 | [x] Ghép câu: bỏ nhãn gợi ý cụm cần dùng (cụm · nghĩa) dưới câu tiếng Việt | Màn ghép câu chỉ còn câu tiếng Việt |
| 49 | [x] Hồ sơ & cài đặt phong cách vui nhiều màu: phần đầu màu có ảnh lớn, 3 ô số liệu, hành trình 21 ngày màu cam gọn hơn, cài đặt chia nhóm có biểu tượng màu | Build được, đúng chế độ sáng/tối |
| 50 | [x] Hồ sơ: thay hành trình 21 ngày bằng lịch học theo tháng kiểu ô xanh (đậm dần theo XP trong ngày), mũi tên sang tháng trước/sau; lưu XP từng ngày | Lịch hiện tháng hiện tại, unit test lưới tháng và mức màu |
| 51 | [x] Giao diện vui nhiều màu cho mọi màn: đầu màn khối màu bo góc chữ trắng, nút chính/phụ dạng 3D lún khi bấm, ô biểu tượng màu đặc riêng cho từng chủ đề và chế độ học | Build được, đúng chế độ sáng/tối |
| 52 | [x] Bảng từ của bài học: chia 3 cột Tiếng Anh / Loại / Nghĩa, hàng tiêu đề màu, dòng xen kẽ màu nền, nhãn loại từ có màu riêng | Build được, bảng hiển thị đúng |
| 53 | [x] Thanh điều hướng dưới dạng nổi bo tròn có bóng, mỗi tab một màu, tab đang chọn có ô màu đặc biểu tượng trắng nhô lên | Build được, đúng chế độ sáng/tối |
| 54 | [x] Chế độ sáng/tối: chọn Theo máy / Sáng / Tối trong Hồ sơ → Giao diện, lưu lại, áp dụng ngay cho cả app và icon thanh trạng thái | Build được, unit test ThemeMode |
| 55 | [x] Lưu từ vựng vào Sổ tay: nút "Lưu vào sổ tay" ở Flashcard và Gõ chữ, cột "Lưu" trong bảng từ của bài, bấm lại để bỏ; Sổ tay có ô lọc "📚 Từ vựng" | Từ đã lưu hiện trong Sổ tay và vào lịch ôn, unit test thẻ từ vựng |

## D. Hoàn thiện theo đề cương

| # | Việc | Kết quả nghiệm thu |
|---|------|--------------------|
| 56 | [x] Sửa cộng dư XP: kết quả và điểm mỗi bài ghi theo vị trí bài (`LessonRun`), quay lại làm lại bài chỉ ghi đè | Làm lại trò chơi không cộng thêm XP, unit test `LessonRun` |
| 57 | [x] Trang chủ hiện thẻ "Tiếp tục bài đang học" (giữ bài dở khi rời về Trang chủ, xoá khi học xong); bài dở lưu riêng theo tài khoản; Hồ sơ ghi đúng "Lưu trên máy này" thay vì "Đang đồng bộ" | Rời bài về Trang chủ thấy thẻ tiếp tục, unit test `SessionStore` |
| 58 | [x] Cài được từ Android 8 (`minSdk` 36 → 26): thông báo dùng `NotificationPermission` (Android 13+ mới xin quyền lúc chạy, máy cũ kiểm tra thông báo đã bật); tên app hiển thị **EngChunks** theo đề cương | Lint không còn lỗi API, app hiện tên EngChunks |
| 59 | [x] Database Room (SQLite) `engchunks.db`: bảng `topics`, `questions` (trạng thái Nháp/Đã xuất bản/Ẩn, thứ tự, gợi ý, câu trả lời mẫu), `chunks`, `vocab` (7.101 từ), `meta`; lần đầu mở app nạp `SeedData` và `vocab.tsv` vào database (không ghi đè bài đã sửa); `ContentRepository`/`VocabRepository` đọc từ database, màn hình vẽ lại khi nội dung đổi | Unit test `ContentSnapshot`, instrumented test `ContentDatabaseTest` trên máy ảo |
| 60 | [x] Dữ liệu người học vào Room (database v2, migration tự động từ v1): bảng `cards` (thêm cột ví dụ, đánh dấu xoá để đồng bộ), `session_results`, `vocab_progress`, `progress`, `day_xp` theo tài khoản; thẻ đến hạn truy vấn bằng SQL; chép dữ liệu JSON cũ trong SharedPreferences sang database một lần rồi xoá; ViewModel cho Trang chủ, Sổ tay, Ôn tập, Hồ sơ (mỗi lần mở màn một phạm vi ViewModel); xoay màn hình giữ đúng màn đang mở | Cài đè bản cũ vẫn còn sổ tay/XP/từ đã học; unit test đọc JSON cũ, instrumented test migration và truy vấn |
| 61 | [x] Cài đặt (nhắc ôn, giờ nhắc, giao diện, từ vựng màn hình khoá) lưu bằng **Jetpack DataStore** thay SharedPreferences; tự chép cài đặt cũ (`SharedPreferencesMigration`); Hồ sơ đọc cài đặt dạng Flow qua `ProfileViewModel` | Cài đè bản cũ vẫn giữ giờ nhắc và chế độ tối, unit test `SettingsStore` |
| 62 | [x] Luyện nói 2 phần: đọc to câu mẫu của từng cụm, rồi **tự trả lời câu hỏi** bằng lời của mình (nói nhiều lượt hoặc gõ), hiện gợi ý ý trả lời, câu trả lời mẫu, cụm đã dùng; chưa đủ ≥ 20 từ và ≥ 1 cụm thì nhắc nói thêm hoặc cho tự xác nhận đã xong; **ghi âm và nghe lại** giọng mình (`AnswerRecorder`); lịch sử lưu câu tự trả lời | Gõ câu 6 từ thì hiện nhắc, đủ 23 từ thì nộp được; ghi âm 3 giây rồi nghe lại trên máy ảo; unit test `SessionRules.appendSpoken` |
| 63 | [x] Sổ tay: form thêm/sửa thẻ có **câu ví dụ** và **chủ đề** (chọn từ danh sách), báo lỗi ngay dưới từng ô (bắt buộc, quá dài, trùng cụm đã có, ví dụ không chứa cụm); bộ lọc **Đến hạn** (đếm số thẻ cần ôn hôm nay); mỗi thẻ hiện câu ví dụ, chủ đề và ngày ôn tiếp theo; tìm cả trong câu ví dụ | Thêm thẻ trùng bị chặn, lưu thẻ có ví dụ và chủ đề trên máy ảo; unit test `Notebook.validate` và lọc đến hạn |
| 64 | [x] Nhắc học khi **hôm nay chưa học**: đến giờ nhắc mà chưa học thì báo "Chuỗi N ngày sắp mất" (bấm mở Trang chủ), có thẻ đến hạn thì nhắc ôn và nói thêm về chuỗi (bấm mở Ôn tập); khách chỉ được nhắc ôn thẻ; công tắc **Nhắc giữ chuỗi** trong Hồ sơ (lưu DataStore); sửa lỗi worker tự huỷ chính nó khi hẹn lần sau (`APPEND_OR_REPLACE`) | Chạy ngay tác vụ nhắc trên máy ảo khi hôm qua có học, hôm nay chưa: hiện thông báo giữ chuỗi; tắt công tắc thì không báo; unit test `DailyReminder` |
| 65 | [x] **Đồng bộ dữ liệu học tập** lên Firestore cho tài khoản đã đăng nhập (`UserSync`): sổ tay (cả thẻ đã xoá), lịch sử lượt học, tiến độ từ vựng, XP theo ngày, streak/XP trên `users/{uid}` và điểm tuần `leaderboard/{tuần}/entries/{uid}`; gộp hai phía theo `UserSyncMerge` (bản sửa sau thắng, lượt học gộp theo id, XP ngày lấy lớn hơn, streak theo ngày học gần nhất); tự chạy khi đăng nhập, khi có mạng lại và 8 giây sau khi dữ liệu trên máy đổi; mất mạng thì chỉ lưu máy và gửi lần sau; Hồ sơ hiện trạng thái và nút **Đồng bộ**; Security Rules cho `vocab`, `days` (XP chỉ tăng) | Trên Firestore Emulator: dữ liệu máy lên đủ, thẻ thêm từ máy chủ về sổ tay, xoá thẻ trên máy thì máy chủ ghi `deleted`; unit test `UserSyncMerge`, 29 test Security Rules |
| 66 | [x] **README** ở thư mục gốc: tính năng người học/admin, công nghệ và cấu trúc thư mục, cách chạy app, các bước cấu hình Firebase (Auth, Firestore, rules/index, quyền admin, đẩy bài, AI Logic, App Check), dữ liệu mẫu và cách có tài khoản thử, kịch bản demo, cách chạy test | Người mới đọc README chạy được app và test |
| 67 | [x] **Chia code theo lớp chuẩn (MVVM)**: model lõi sang `domain/model` (domain không còn phụ thuộc data); `data` chia `repository`, `local` (+ `local/db` Room, đổi thư mục schema theo), `remote`, `sync`; worker/thông báo sang `work`, `AppStartup` ra package gốc (data không import ui); màn Đăng nhập, Từ vựng, Chọn câu hỏi/cụm, Hồ sơ, Admin, Sổ tay, Trang chủ, AppRoot chỉ làm việc qua ViewModel (thêm `AuthViewModel`, `VocabViewModel`, `QuestionPickerViewModel`, `AppViewModel`); README mô tả cấu trúc mới | Build + unit test pass; không Screen nào import `data`; `domain` không import `data`/Android |
| 69 | [x] Thêm SHA-1 khoá debug của máy thứ hai vào Firebase, cập nhật `google-services.json` để đăng nhập Google chạy được trên máy đó | Build pass; đăng nhập Google không còn quay về màn đăng nhập |
| 70 | [x] **Giữ dữ liệu khi xoay màn hình**: flashcard, nối từ, gõ từ, trò chơi nối nghĩa, form sổ tay, luyện nói (ghi âm chuyển sang `RecordingViewModel`), hộp thoại quên mật khẩu, form admin | Xoay máy giữa chừng không mất tiến độ, nội dung đang nhập hay bản ghi âm |
| 71 | [x] **Ôn tập 2 nhánh và widget từ vựng**: nhánh App gợi ý xếp theo đường cong lãng quên (`ForgettingCurve`, `ReviewPlan`), nhánh Từ mình chọn (bảng `vocab_picks`, Room v4); widget màn hình khoá/màn hình chính (`VocabWidget`) và nút trả lời trên thông báo màn hình khoá | Unit test `ReviewPlan`; test migration 3→4; trả lời trên widget và thông báo thì đổi sang từ khác |
| 72 | [x] **Trang từ vựng khi bật màn hình**: bấm nút nguồn thì trang từ vựng toàn màn hình (`LockPageActivity`, đặt sẵn bởi `LockPageService` lúc tắt màn hình) nằm trên màn hình khoá, vuốt sang phải lộ hình nền và màn hình khoá của máy; bật trong Hồ sơ, cần quyền "Hiển thị trên ứng dụng khác" | Có mã PIN vẫn phải mở khoá như thường; đang gọi điện thì không hiện; mở khoá thì trang tự đóng |
| 73 | [x] **Bộ thẻ tự tạo** kiểu Quizlet/Anki: tạo/đổi tên/xoá bộ, thêm/sửa/xoá thẻ, dán danh sách có xem trước (tối đa 500 thẻ); học bằng flashcard, nối từ, gõ chữ dùng chung màn với Từ vựng (`StudySource`); thẻ lưu trong bảng `cards`, bộ trong bảng `decks` (Room v5), áp lịch ôn và đường cong lãng quên sẵn có; đồng bộ `users/{uid}/decks` kèm rules; thêm quy trình lead/coder/tester ([AI_WORKFLOW.md](AI_WORKFLOW.md)), AC ở [ac/73-bo-the-tu-tao.md](ac/73-bo-the-tu-tao.md) | Unit test, test database + repository trên máy ảo, test Security Rules; chỉnh giờ máy ảo thêm 3 ngày thì thẻ tự vào "Cần ôn hôm nay" |
| 74 | [x] **Vuốt để tới/lui thẻ trong Flashcard** (từ vựng và bộ thẻ): vuốt trái sang thẻ sau, vuốt phải về thẻ trước, kể cả thẻ đã chấm hay chưa; thẻ đã chấm chỉ xem lại, không chấm lần hai; thanh tiến độ đếm số thẻ đã chấm; màn tổng kết báo số thẻ còn chưa chấm (`FlashRun`) | Vuốt tới/lui và xoay màn hình trên máy ảo giữ đúng thẻ và kết quả chấm; unit test `FlashRun` |
| 75 | [x] **Vuốt trên trang từ vựng màn hình khoá**: vuốt trái tới từ sau, vuốt phải về từ trước (`WordTrail`, chưa có từ ở phía đó thì lấy từ mới); vuốt lên thì trang trượt đi và mở thẳng màn nhập mật khẩu của máy (`requestDismissKeyguard`), bỏ ngang thì về màn hình khoá; thay cho vuốt sang phải để đóng trang ở việc 72 | Thử trên máy ảo có PIN, khoá vuốt và không khoá: nhập đúng PIN thì vào máy, Back thì về màn hình khoá, tắt/bật màn hình lúc đang hỏi PIN thì trang hiện lại; unit test `WordTrail` |
| 76 | [x] **Trang từ vựng trên máy OPPO/realme/OnePlus**: ColorOS chặn app nền mở màn hình bằng công tắc riêng, dù đã có quyền "Hiển thị trên ứng dụng khác"; app tự nhận ra lần mở bị chặn (`LockPageService.blocked`), Hồ sơ báo "Điện thoại đang chặn trang từ vựng" kèm đường đi: Cài đặt → Ứng dụng → Quyền truy cập ứng dụng đặc biệt → Hiển thị ứng dụng bật lên trong khi ở dưới nền | Trên OPPO A6 Pro (ColorOS 16) chưa bật công tắc: tắt/bật màn hình khi app ở nền thì Hồ sơ hiện cảnh báo |
| 77 | [x] **Gọn màn Từ vựng**: chỉ còn "Bộ thẻ của tôi" và "Học theo bài"; bỏ 3 ô Flashcard, Nối từ, Gõ chữ vì chúng mở 10 từ không thuộc bài nào (3 cách học vẫn có trong từng bài và từng bộ thẻ) | Màn Từ vựng còn 2 ô; mở một bài vẫn học được bằng flashcard, nối từ, gõ chữ |
| 78 | [x] **Flash card thay cho Từ vựng**: bỏ bộ 7.101 từ (bảng `vocab`, `vocab.tsv`), dùng cụm của 10 chủ đề; màn Flash card có 3 lựa chọn: Bộ thẻ của tôi (việc 73), Ôn theo chủ đề và Bài học của bạn (thêm/sửa/xoá bài, nhiều từ mỗi bài, bảng `my_lessons`/`my_words`, Room v6); luyện bằng nối từ, gõ chữ, lật thẻ | Unit test form bài học và bộ cụm; test migration 5→6 từ cả hai bản v5; phần học 10 chủ đề ở Trang chủ không đổi |
| 79 | [x] **Luyện nói gọn lại**: chỉ còn đọc to câu mẫu (bỏ phần tự trả lời và nhận xét Gemini của việc 14, 62), XP cụm tính theo cụm đọc đúng; một nút micro vừa chấm vừa ghi âm (app thu một lần rồi đưa luồng cho bộ nhận dạng, Android 13+), nghe lại ngay dưới micro, sang câu thì xoá; tên 100 bài đổi từ câu hỏi sang câu khẳng định (dữ liệu mẫu v2, máy đã cài tự đổi) | Đọc câu mẫu rồi nghe lại đúng lượt vừa đọc; unit test `SessionRules`, `SeedData`, `WavHeader`; test nâng cấp dữ liệu mẫu 1→2 |
| 80 | [ ] **Gợi ý cụm từ bằng Gemini** khi thêm từ vào Bài học của bạn: ngừng gõ 1 giây thì hỏi Gemini, hiện tối đa 6 cụm kèm nghĩa, bấm để điền cả hai ô; bỏ cụm đã có trong 10 chủ đề hoặc trong bài; nhớ kết quả từ đã hỏi. Gọi thẳng Gemini API (`GeminiApi`) bằng khoá người dùng dán trong Hồ sơ → Gợi ý AI (`GeminiKeyStore`: nhiều khoá, thử, xoá, chỉ lưu trên máy, không sao lưu; khoá hỏng thì dùng khoá kế tiếp). Không có khoá, mất mạng, hết lượt hoặc lỗi thì báo và vẫn tự nhập | Gõ "dog" ra "hot dog" bằng khoá thật (chưa thử); unit test `PhraseSuggest`, `Gemini`; UI test `MyLessonEditScreenTest` |
| 81 | [x] **Bỏ "Bộ thẻ của tôi"** (việc 73) vì trùng với "Bài học của bạn": gỡ màn, bảng `decks` (Room v7), phần đồng bộ và rules của bộ thẻ; thẻ đã tạo trước đó chuyển sang Sổ tay, giữ nguyên lịch ôn | Màn Flash card còn 2 ô; test migration 6→7 vẫn còn thẻ; unit test pass |
| 82 | [x] **Đánh dấu cụm đã học** ở màn Chọn cụm muốn học: cụm đã có trong sổ tay (học xong bài thì app tự thêm) hoặc đã luyện ở phần Flash card thì có nhãn xanh "✓ Đã học" (`Notebook.learnedChunks`), tách khỏi vòng tròn đang chọn; AC ở [ac/82-danh-dau-cum-da-hoc.md](ac/82-danh-dau-cum-da-hoc.md) | Unit test `LearnedChunksTest`; xem trên máy ảo ở chế độ sáng và tối |
| 85 | [x] **Giới hạn số lần sai trong Flash card**: Nối từ được sai 3 lần mỗi vòng, từ lần thứ 4 mỗi lần sai phải nối lại từ đầu vòng (`MatchState.RESET_FROM`); Gõ chữ mỗi từ chỉ trả lời một lần, sai thì hiện đáp án 2 giây rồi tự sang từ tiếp theo (`TypingResult`); trò nối cụm trong bài học chủ đề giữ luật cũ; AC ở [ac/85-gioi-han-sai-flash-card.md](ac/85-gioi-han-sai-flash-card.md) | Nối sai 4, 5 lần thì mất các cặp đã nối; gõ sai thì sang từ tiếp theo; unit test `MatchReset`, `TypingResult` |

## Quy ước

- Mỗi việc 1 branch `feature/<số>-<tên-ngắn>`, xong thì tự tạo PR và tự merge vào `main` (xem [AGENTS.md](../AGENTS.md)). Không bắt buộc review chéo.
- Commit/push theo quy tắc trong [AGENTS.md](../AGENTS.md).
