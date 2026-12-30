# EngChunks

Ứng dụng Android giúp người Việt luyện **IELTS Speaking theo cụm từ (chunk)**: chọn câu hỏi, học 3–6 cụm, chơi 3 trò chơi củng cố, đọc to câu mẫu rồi tự trả lời câu hỏi, sau đó ôn lại các cụm theo lịch lặp lại ngắt quãng.

Đồ án môn SE114. Nhóm: Nguyễn Anh Tú (22521590, `NguyenAnhTuJQK`), Trường Sơn (22521253, `robinson1712`). Đề cương: `docs/22521590_22521253_SE114_EngChunks.pdf`, danh sách việc: [docs/TASKS.md](docs/TASKS.md).

## Tính năng

**Người học**

- Đăng nhập bằng Google hoặc email/mật khẩu (đăng ký, xác minh email, quên mật khẩu); hoặc dùng chế độ khách (không lưu tiến độ).
- Học theo chủ đề: chọn câu hỏi, chọn cụm (nghe ví dụ bằng TextToSpeech), 3 trò chơi (nối nghĩa, điền cụm, ghép câu).
- Luyện nói 2 phần: đọc to câu mẫu (nhận dạng giọng nói, chấm % từ đúng), rồi tự trả lời câu hỏi (≥ 20 từ, ≥ 1 cụm), ghi âm và nghe lại.
- Màn Kết quả có nhận xét câu trả lời: luôn có phần chấm cụm trên máy; nếu đồng ý thì xin thêm nhận xét của Gemini.
- Sổ tay cụm (thêm/sửa/xoá, câu ví dụ, chủ đề, lọc thẻ đến hạn).
- Ôn tập 2 nhánh: **App gợi ý** (từ và cụm đến hạn, xếp theo đường cong lãng quên) và **Từ mình chọn** (từ đã học muốn ôn kỹ hơn, hoặc từ mới app gợi ý; danh sách chọn chỉ lưu trên máy).
- **Bộ thẻ tự tạo** (kiểu Quizlet/Anki): tạo bộ, thêm từng thẻ hoặc dán cả danh sách (`từ - nghĩa` mỗi dòng), học bằng flashcard, nối từ, gõ chữ; lịch ôn 1 → 3 → 7 → 14 ngày, thẻ sắp quên tự vào "Ôn hôm nay".
- Từ vựng: 7.101 từ chia bài, flashcard (vuốt trái/phải để tới/lui thẻ), nối từ, gõ từ; học từ trên màn hình khoá bằng trang toàn màn hình (bấm nút nguồn là thấy, vuốt trái/phải để đổi từ, vuốt lên để mở khoá), thông báo hoặc widget (Hiện nghĩa, Đã nhớ, Chưa nhớ, Từ khác).
- XP, chuỗi ngày học, **Xếp hạng tuần** (top 20 và hạng của mình).
- Nhắc ôn/nhắc giữ chuỗi mỗi ngày (WorkManager), giao diện sáng/tối, bảng màu và phông chữ.
- Học offline: nội dung nằm trong Room, dữ liệu học tập lưu trên máy và tự **đồng bộ** lên Firestore khi có mạng (đổi máy vẫn giữ sổ tay, XP, lịch sử).

**Admin** (tài khoản có `role: "admin"`)

- Quản lý bài học trong app (Hồ sơ → Quản lý bài học): tìm, lọc Nháp/Đã xuất bản/Ẩn, thêm/sửa câu hỏi và cụm, tạo chủ đề, đổi trạng thái, đẩy toàn bộ bài lên máy chủ.

## Công nghệ

Kotlin, Jetpack Compose (Material 3), ViewModel, Room (SQLite, `engchunks.db`), DataStore, WorkManager, Firebase Auth, Cloud Firestore (offline persistence, Security Rules), Firebase AI Logic (Gemini) và App Check, Credential Manager. `minSdk` 26 (Android 8), `targetSdk` 37.

Code chia theo lớp (MVVM): **ui** (Screen Compose → ViewModel) → **data** (repository → nguồn dữ liệu) → **domain** (model và luật nghiệp vụ thuần Kotlin). Lớp dưới không biết lớp trên: `domain` không import `data` hay Android, `data` không import `ui`, Screen chỉ gọi ViewModel của nó.

```
app/src/main/java/com/example/studyheros/
  MainActivity.kt, AppStartup.kt   khởi động app (nạp nội dung, hẹn nhắc ôn, đồng bộ)
  ui/                  tầng giao diện, chia theo chức năng
    <chức năng>/         XxxScreen.kt (Compose, chỉ vẽ và gửi sự kiện) + XxxViewModel.kt (trạng thái, gọi repository)
    AppRoot.kt           điều hướng giữa các màn; AppViewModel cho tài khoản, quyền admin, tra câu hỏi
    components/, theme/, common/   thành phần dùng chung, màu/phông, phạm vi ViewModel cho từng màn
  data/                tầng dữ liệu
    repository/          điểm vào cho ViewModel: ContentRepository, AuthRepository, UserRepository, VocabRepository, DeckRepository, ...
    local/               lưu trên máy: CardStore, SessionStore, SettingsStore (DataStore), SeedData, ...
    local/db/            Room: AppDatabase, Dao, Entity (schema xuất ở app/schemas/)
    remote/              Firebase: Cloud (Firestore), ContentDocs, AiCoach (Gemini), App Check
    sync/                đồng bộ hai chiều với Firestore: ContentSync, UserSync, UserSyncMerge
  domain/              luật nghiệp vụ thuần Kotlin, có unit test: XpStreak, SpacedRepetition, LessonForm, AiFeedback, ...
    model/               Topic, Question, Chunk, LessonStatus, ContentSnapshot
  work/                WorkManager và thông báo: ReminderWorker, LockScreenWorker, NotificationPermission
  core/                AppScope (coroutine sống cùng tiến trình app)
firebase/    firestore.rules, firestore.indexes.json, test rules (xem firebase/README.md)
```

## Chạy app

Cần Android Studio (bản mới, có JBR 21) và Android SDK 37.

1. Mở thư mục repo bằng Android Studio, chờ Gradle sync, chạy cấu hình `app` trên máy ảo hoặc điện thoại Android 8+.
2. Hoặc dòng lệnh (Windows, Git Bash):

   ```
   JAVA_HOME="/c/Program Files/Android/Android Studio/jbr" ./gradlew :app:installDebug
   ```

`app/google-services.json` đã có trong repo (project Firebase `studyheros-2a758`). Thiếu tệp này app vẫn build và chạy ở chế độ khách, chỉ tắt đăng nhập, đồng bộ và AI. Đăng nhập Google trên bản debug cần SHA-1 của khoá debug máy mình được thêm vào Firebase Console (Project settings → Your apps).

## Cấu hình Firebase (chủ project làm một lần)

Mọi tính năng trên máy chạy được ngay; các bước sau bật phần cần máy chủ:

| Việc | Ở đâu | Để làm gì |
|------|-------|-----------|
| Bật **Google** và **Email/Password** | Authentication → Sign-in method | Đăng nhập (chưa bật Email/Password thì app báo "Ứng dụng chưa bật đăng nhập bằng email") |
| Tạo **Cloud Firestore** | Firestore Database → Create database | Hồ sơ, vai trò, đồng bộ, bảng xếp hạng, nội dung từ máy chủ |
| Đưa rules và index lên | `cd firebase && npm install && npx firebase login && npm run deploy:rules` (đưa cả rules và index) | Bảo vệ dữ liệu theo vai trò; index truy vấn |
| Cấp quyền admin | Firestore → `users/{uid}` → đổi `role` thành `admin` | Mở màn Quản lý bài học |
| Đẩy bài lên máy chủ | Trong app (admin): Hồ sơ → Quản lý bài học → Đẩy tất cả bài lên máy chủ | Đưa 10 chủ đề mẫu lên Firestore để sửa/ẩn từ xa |
| Bật **Firebase AI Logic** (Gemini Developer API) | Build → AI Logic → Get started | Nhận xét câu trả lời bằng Gemini |
| Đăng ký **App Check** | App Check → Apps: Play Integrity; Manage debug tokens: thêm token bản debug in ra Logcat (thẻ `DebugAppCheckProvider`) | Chỉ app thật gọi được AI |

Chưa làm các bước này thì app vẫn chạy: dữ liệu lưu trên máy, Hồ sơ hiện "Chưa kết nối được máy chủ", nhận xét dùng phần chấm trên máy.

Thử với **Firestore Emulator** (không đụng dữ liệu thật): xem mục "Chạy app với Firestore Emulator" trong [firebase/README.md](firebase/README.md).

## Dữ liệu mẫu và tài khoản thử

- Lần đầu mở app nạp sẵn **10 chủ đề × 10 câu hỏi**, mỗi câu có các cụm gợi ý kèm nghĩa và câu ví dụ, cùng **7.101 từ vựng** (`app/src/main/assets/vocab.tsv`).
- Không có mật khẩu dùng chung trong repo. Để thử:
  - **Người học**: đăng nhập bằng một tài khoản Google bất kỳ, hoặc chọn Đăng ký trong form email để tạo tài khoản mới.
  - **Admin**: đăng nhập một lần để app tạo `users/{uid}`, rồi đổi `role` thành `admin` như bảng trên; app nhận vai trò mới ngay, không cần đăng nhập lại.
  - **Khách**: bấm "Học với tư cách khách" ở màn đăng nhập.

## Kịch bản demo (khoảng 10 phút)

1. Màn đăng nhập: thử form email (báo lỗi tại ô, quên mật khẩu), rồi đăng nhập Google.
2. Trang chủ: chuỗi ngày học, XP tuần, số thẻ cần ôn, các chủ đề.
3. Chọn chủ đề → câu hỏi → chọn 3 cụm → chơi 3 trò chơi.
4. Luyện nói: đọc to 3 câu mẫu, tự trả lời (thử câu ngắn để thấy nhắc nói thêm), ghi âm và nghe lại, nộp.
5. Màn Kết quả: điểm 4 bài, nhận xét cụm trên máy, bấm "Nhận xét bằng AI" (hộp đồng ý).
6. Sổ tay: thêm thẻ có câu ví dụ và chủ đề, thử thêm trùng, lọc Đến hạn; Ôn tập một lượt.
7. Từ vựng: một bài flashcard/nối từ. Bộ thẻ của tôi: tạo bộ, dán vài dòng `apple - quả táo` (thử một dòng sai để thấy báo lỗi), học bằng gõ chữ.
8. Xếp hạng tuần: hạng của mình, đổi Tuần này/Tuần trước; tắt mạng rồi mở lại vẫn thấy dữ liệu gần nhất.
9. Hồ sơ: giờ nhắc, nhắc giữ chuỗi, nhận xét AI, giao diện tối, Đồng bộ dữ liệu.
10. Tài khoản admin: Quản lý bài học → sửa một câu hỏi, chuyển Ẩn; tài khoản người học bấm Cập nhật bài học thì câu đó biến mất.

## Kiểm thử

```
# unit test + build (Windows, Git Bash)
JAVA_HOME="/c/Program Files/Android/Android Studio/jbr" ./gradlew :app:testDebugUnitTest :app:assembleDebug

# Security Rules trên Firestore Emulator (cần Node.js 20+)
cd firebase && npm install && npm test
```

Instrumented test (migration Room, truy vấn) chạy trên máy ảo bằng `adb shell am instrument -w com.example.englishstudyapp.test/androidx.test.runner.AndroidJUnitRunner` sau khi cài cả hai APK (`:app:installDebug :app:installDebugAndroidTest`). Không dùng `connectedAndroidTest` trên máy đang demo vì lệnh đó gỡ app (mất dữ liệu và đăng nhập).

## Quy trình làm việc của nhóm

Mỗi việc một nhánh `feature/<số>-<tên>`, commit nhỏ, Pull Request vào `main`; chi tiết trong [AGENTS.md](AGENTS.md).
