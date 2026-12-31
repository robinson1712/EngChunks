# EngChunks

Ứng dụng Android giúp người Việt luyện **IELTS Speaking theo cụm từ (chunk)**: chọn bài học, học 3–6 cụm, chơi 3 trò chơi củng cố, đọc to câu mẫu, sau đó ôn lại các cụm theo lịch lặp lại ngắt quãng.

Đồ án môn SE114. Nhóm: Nguyễn Anh Tú (22521590, `NguyenAnhTuJQK`), Trường Sơn (22521253, `robinson1712`). Đề cương: `docs/22521590_22521253_SE114_EngChunks.pdf`, danh sách việc: [docs/TASKS.md](docs/TASKS.md).

## Tính năng

**Người học**

- Đăng nhập bằng Google hoặc email/mật khẩu (đăng ký, xác minh email, quên mật khẩu); hoặc dùng chế độ khách (không lưu tiến độ).
- Học theo chủ đề: chọn bài học, chọn cụm (nghe ví dụ bằng TextToSpeech, cụm đã học có nhãn "✓ Đã học"), 3 trò chơi (nối nghĩa, điền cụm, ghép câu).
- Luyện nói: đọc to câu mẫu của từng cụm, nhận dạng giọng nói và chấm % từ đúng; bấm micro là ghi âm luôn để nghe lại (nghe lại cần Android 13+).
- Màn Kết quả: điểm từng bài và điểm trung bình.
- Sổ tay cụm (thêm/sửa/xoá, câu ví dụ, chủ đề, lọc thẻ đến hạn; thêm thẻ thì gõ một từ, Gemini gợi ý các cụm kèm nghĩa, bấm để điền, cần khoá Gemini).
  - **🎯 Học thẻ**: chọn 4–6 thẻ rồi **Gõ chữ**, **Nối từ** hoặc **Ôn luyện toàn diện** (nối, điền, ghép câu, luyện nói), không phải chờ đến hạn; kết quả ghi thẳng vào lịch ôn của thẻ, sai thì hiện ngay trong Ôn tập. Thẻ chưa có câu ví dụ thì nhờ Gemini viết hoặc tự viết trước khi vào Ôn luyện toàn diện.
- Ôn tập 2 nhánh: **App gợi ý** (từ vừa sai trong Flash card và từ, cụm đến hạn; từ hay sai xếp trước, độ nhớ tính theo số lần sai và số ngày chưa ôn) và **Từ mình chọn** (từ đã học muốn ôn kỹ hơn, hoặc từ mới app gợi ý; danh sách chọn chỉ lưu trên máy).
- **Flash card**, 2 lựa chọn: **Ôn theo chủ đề** (cụm của 10 chủ đề) và **Bài học của bạn** (tự thêm bài học, mỗi bài tối đa 50 từ, chỉ lưu trên máy; gõ một từ thì Gemini gợi ý các cụm chứa từ đó kèm nghĩa, ví dụ dog → hot dog, bấm để điền; cần dán khoá Gemini trong Hồ sơ → Gợi ý AI); mỗi từ có thể kèm một câu ví dụ (tự gõ, lấy theo cụm gợi ý hoặc bấm "Gợi ý câu"); luyện bằng nối từ, gõ chữ, lật thẻ (vuốt trái/phải để tới/lui) hoặc **Ôn luyện toàn diện**: chọn 3–6 từ đã có câu rồi nối, điền, ghép câu, luyện nói như bài học theo chủ đề. Học từ trên màn hình khoá bằng trang toàn màn hình (bấm nút nguồn là thấy, vuốt trái/phải để đổi từ, vuốt lên để mở khoá), thông báo hoặc widget (Hiện nghĩa, Đã nhớ, Chưa nhớ, Từ khác).
- XP, chuỗi ngày học, **Xếp hạng tuần** (top 20 và hạng của mình).
- Nhắc ôn/nhắc giữ chuỗi mỗi ngày (WorkManager), giao diện sáng/tối, bảng màu và phông chữ.
- Học offline: nội dung nằm trong Room, dữ liệu học tập lưu trên máy và tự **đồng bộ** lên Firestore khi có mạng (đổi máy vẫn giữ sổ tay, XP, lịch sử).

**Admin** (tài khoản có `role: "admin"`)

- Quản lý bài học trong app (Hồ sơ → Quản lý bài học): tìm, lọc Nháp/Đã xuất bản/Ẩn, thêm/sửa bài học và cụm, tạo chủ đề, đổi trạng thái, đẩy toàn bộ bài lên máy chủ.

## Công nghệ

Kotlin, Jetpack Compose (Material 3), ViewModel, Room (SQLite, `engchunks.db`), DataStore, WorkManager, Firebase Auth, Cloud Firestore (offline persistence, Security Rules), App Check, Gemini API (khoá người dùng tự dán), Credential Manager. `minSdk` 26 (Android 8), `targetSdk` 37.

Code chia theo lớp (MVVM): **ui** (Screen Compose → ViewModel) → **data** (repository → nguồn dữ liệu) → **domain** (model và luật nghiệp vụ thuần Kotlin). Lớp dưới không biết lớp trên: `domain` không import `data` hay Android, `data` không import `ui`, Screen chỉ gọi ViewModel của nó.

```
app/src/main/java/com/example/studyheros/
  MainActivity.kt, AppStartup.kt   khởi động app (nạp nội dung, hẹn nhắc ôn, đồng bộ)
  ui/                  tầng giao diện, chia theo chức năng
    <chức năng>/         XxxScreen.kt (Compose, chỉ vẽ và gửi sự kiện) + XxxViewModel.kt (trạng thái, gọi repository)
    AppRoot.kt           điều hướng giữa các màn; AppViewModel cho tài khoản, quyền admin, tra bài học
    components/, theme/, common/   thành phần dùng chung, màu/phông, phạm vi ViewModel cho từng màn
  data/                tầng dữ liệu
    repository/          điểm vào cho ViewModel: ContentRepository, AuthRepository, UserRepository, VocabRepository, ...
    local/               lưu trên máy: CardStore, SessionStore, SettingsStore (DataStore), SeedData, ...
    local/db/            Room: AppDatabase, Dao, Entity (schema xuất ở app/schemas/)
    remote/              Firebase: Cloud (Firestore), ContentDocs, App Check; GeminiApi (gợi ý cụm từ)
    sync/                đồng bộ hai chiều với Firestore: ContentSync, UserSync, UserSyncMerge
  domain/              luật nghiệp vụ thuần Kotlin, có unit test: XpStreak, SpacedRepetition, LessonForm, ...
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

`app/google-services.json` đã có trong repo (project Firebase `studyheros-2a758`). Thiếu tệp này app vẫn build và chạy ở chế độ khách, chỉ tắt đăng nhập và đồng bộ. Đăng nhập Google trên bản debug cần SHA-1 của khoá debug máy mình được thêm vào Firebase Console (Project settings → Your apps).

## Cấu hình Firebase (chủ project làm một lần)

Mọi tính năng trên máy chạy được ngay; các bước sau bật phần cần máy chủ:

| Việc | Ở đâu | Để làm gì |
|------|-------|-----------|
| Bật **Google** và **Email/Password** | Authentication → Sign-in method | Đăng nhập (chưa bật Email/Password thì app báo "Ứng dụng chưa bật đăng nhập bằng email") |
| Tạo **Cloud Firestore** | Firestore Database → Create database | Hồ sơ, vai trò, đồng bộ, bảng xếp hạng, nội dung từ máy chủ |
| Đưa rules và index lên | `cd firebase && npm install && npx firebase login && npm run deploy:rules` (đưa cả rules và index) | Bảo vệ dữ liệu theo vai trò; index truy vấn |
| Cấp quyền admin | Firestore → `users/{uid}` → đổi `role` thành `admin` | Mở màn Quản lý bài học |
| Đẩy bài lên máy chủ | Trong app (admin): Hồ sơ → Quản lý bài học → Đẩy tất cả bài lên máy chủ | Đưa 10 chủ đề mẫu lên Firestore để sửa/ẩn từ xa |
| Đăng ký **App Check** | App Check → Apps: Play Integrity; Manage debug tokens: thêm token bản debug in ra Logcat (thẻ `DebugAppCheckProvider`) | Chỉ app thật gọi được Firebase |

Chưa làm các bước này thì app vẫn chạy: dữ liệu lưu trên máy, Hồ sơ hiện "Chưa kết nối được máy chủ".

**Gợi ý cụm từ bằng Gemini** không cần Firebase: tạo khoá ở [Google AI Studio](https://aistudio.google.com/api-keys) trong project có Free tier, rồi dán vào Hồ sơ → Gợi ý AI → Thêm (dán được nhiều khoá; khoá hỏng thì app dùng khoá kế tiếp, hết hạn mức thì phải chờ). Khoá chỉ lưu trên máy đã dán, không nằm trong repo hay APK và không vào bản sao lưu Google; không commit khoá. Từ đang gõ khi thêm bài học hoặc thêm thẻ Sổ tay được gửi tới Google; khi nhờ viết câu ví dụ thì từ và nghĩa trong bài học hoặc của thẻ Sổ tay cũng được gửi. Chưa có khoá thì vẫn tự nhập từ như thường.

Thử với **Firestore Emulator** (không đụng dữ liệu thật): xem mục "Chạy app với Firestore Emulator" trong [firebase/README.md](firebase/README.md).

## Dữ liệu mẫu và tài khoản thử

- Lần đầu mở app nạp sẵn **10 chủ đề × 10 bài học**, mỗi chủ đề 20 cụm (tổng 200 cụm) kèm nghĩa và câu ví dụ; mỗi bài gợi ý 10 cụm trong số đó. Phần Flash card dùng chính các cụm này.
- Không có mật khẩu dùng chung trong repo. Để thử:
  - **Người học**: đăng nhập bằng một tài khoản Google bất kỳ, hoặc chọn Đăng ký trong form email để tạo tài khoản mới.
  - **Admin**: đăng nhập một lần để app tạo `users/{uid}`, rồi đổi `role` thành `admin` như bảng trên; app nhận vai trò mới ngay, không cần đăng nhập lại.
  - **Khách**: bấm "Học với tư cách khách" ở màn đăng nhập.

## Kịch bản demo (khoảng 10 phút)

1. Màn đăng nhập: thử form email (báo lỗi tại ô, quên mật khẩu), rồi đăng nhập Google.
2. Trang chủ: chuỗi ngày học, XP tuần, số thẻ cần ôn, các chủ đề.
3. Chọn chủ đề → bài học → chọn 3 cụm → chơi 3 trò chơi.
4. Luyện nói: đọc to 3 câu mẫu, xem điểm và chữ đọc sai, bấm Nghe lại.
5. Màn Kết quả: điểm 4 bài.
6. Sổ tay: thêm thẻ có câu ví dụ và chủ đề, thử thêm trùng, lọc Đến hạn; Học thẻ với 4 thẻ, cố ý gõ sai một từ rồi mở Ôn tập xem từ đó; Ôn tập một lượt.
7. Flash card: ôn một chủ đề bằng nối từ; thêm một bài học của bạn (gõ "dog", chọn "hot dog" trong gợi ý) rồi luyện gõ chữ.
8. Xếp hạng tuần: hạng của mình, đổi Tuần này/Tuần trước; tắt mạng rồi mở lại vẫn thấy dữ liệu gần nhất.
9. Hồ sơ: giờ nhắc, nhắc giữ chuỗi, giao diện tối, Đồng bộ dữ liệu.
10. Tài khoản admin: Quản lý bài học → sửa một bài, chuyển Ẩn; tài khoản người học bấm Cập nhật bài học thì bài đó biến mất.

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
