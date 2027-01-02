# EngChunks

Ứng dụng Android giúp người Việt luyện **IELTS Speaking theo cụm từ (chunk)**: chọn bài học, học 3–6 cụm, chơi 3 trò chơi củng cố, đọc to câu mẫu, sau đó ôn lại các cụm theo lịch lặp lại ngắt quãng.

Đồ án môn SE114. Nhóm: Nguyễn Anh Tú (22521590, `NguyenAnhTuJQK`), Trường Sơn (22521253, `robinson1712`). Đề cương: `docs/22521590_22521253_SE114_EngChunks.pdf`, danh sách việc: [docs/TASKS.md](docs/TASKS.md).

## Tính năng

**Người học**

- Đăng nhập bằng Google hoặc email/mật khẩu (đăng ký, xác minh email, quên mật khẩu); hoặc dùng chế độ khách (không lưu tiến độ).
- Học theo chủ đề: chọn bài học, chọn cụm (nghe ví dụ bằng TextToSpeech, cụm đã học có nhãn "✓ Đã học"), 3 trò chơi (nối nghĩa, điền cụm, ghép câu).
- Luyện nói: đọc to câu mẫu của từng cụm, nhận dạng giọng nói và chấm % từ đúng; bấm micro là ghi âm luôn để nghe lại (nghe lại cần Android 13+).
- Màn Kết quả: điểm từng bài và điểm trung bình.
- Ôn tập 2 nhánh: **App gợi ý** (từ vừa sai và từ, cụm đến hạn; từ hay sai xếp trước, độ nhớ tính theo số lần sai và số ngày chưa ôn; xem đủ danh sách và bỏ tick từ chưa muốn ôn) và **Từ mình chọn** (từ đã học muốn ôn kỹ hơn, hoặc từ mới app gợi ý; danh sách chọn chỉ lưu trên máy). Mỗi nhánh có 4 cách ôn: **Ôn tập toàn diện** (nối từ, điền cụm, gõ chữ, ghép câu, luyện nói), **Nối từ**, **Gõ chữ**, **Lật thẻ**.
- **Mỗi từ một lịch ôn**, dù học ở bài chủ đề, Flash card, Ôn tập hay màn hình khoá ([bộ luật](docs/ac/88-moi-tu-mot-lich-on.md)): nhớ đúng hạn thì 1 → 3 → 7 → 14 ngày rồi "Đã thuộc", 60 ngày sau kiểm tra lại; ôn sớm mà nhớ thì tính lại ngày ôn từ hôm nay; sai một lần thì lùi một mức và ôn lại ngay trong ngày, sai tiếp mới về mức đầu; đúng nhờ gợi ý thì lùi một mức. Bài học chấm riêng từng từ.
- **Flash card**, 2 lựa chọn: **Ôn theo chủ đề** (10 chủ đề × 10 bài, mỗi lượt học 10 từ của một bài) và **Bài học của bạn** (tự thêm bài học, mỗi bài tối đa 50 từ, lưu trên Firestore nên đổi máy chỉ cần đăng nhập là có lại; khách thì mất khi mở lại app; gõ một từ rồi ngừng 1 giây thì Gemini gợi ý các cụm chứa từ đó kèm nghĩa, ví dụ dog → hot dog, bấm để điền; lần đầu phải bấm "✨ Gợi ý cụm" và đồng ý gửi chữ cho Google, mỗi tài khoản 30 lượt mỗi ngày, khách thì tính theo máy); mỗi từ có thể kèm một câu ví dụ (tự gõ, lấy theo cụm gợi ý hoặc bấm "Gợi ý câu"); bài nào cũng bỏ tick được những từ không muốn học (giữ ít nhất 3 từ); luyện bằng nối từ, gõ chữ, lật thẻ (vuốt trái/phải để tới/lui) hoặc **Ôn luyện toàn diện**: chọn 3–6 từ đã có câu rồi nối, điền, ghép câu, luyện nói như bài học theo chủ đề. Học từ trên màn hình khoá bằng trang toàn màn hình (bấm nút nguồn là thấy, vuốt trái/phải để đổi từ, vuốt lên để mở khoá), thông báo hoặc widget (Hiện nghĩa, Đã nhớ, Chưa nhớ, Từ khác); bấm thông báo từ vựng hay nhắc ôn thì mở trang Ôn tập.
- XP, chuỗi ngày học, **Xếp hạng tuần** (top 20 và hạng của mình).
- Nhắc ôn/nhắc giữ chuỗi mỗi ngày (WorkManager), giao diện sáng/tối, bảng màu và phông chữ.
- Học offline: nội dung nằm trong Room, dữ liệu học tập lưu trên máy và tự **đồng bộ** lên Firestore khi có mạng (đổi máy vẫn giữ lịch ôn, XP, lịch sử và bài học tự tạo).

**Admin** (tài khoản có `role: "admin"`)

- Quản lý bài học trong app (Hồ sơ → Quản lý bài học): tìm, lọc Nháp/Đã xuất bản/Ẩn, thêm/sửa bài học và cụm, tạo chủ đề, đổi trạng thái, đẩy toàn bộ bài lên máy chủ. Khi soạn bài, Gemini gợi ý được tên bài, các cụm và câu ví dụ. Khác với Bài học của bạn (chỉ mình thấy), bài admin xuất bản thì mọi người học đều thấy.

## Công nghệ

Kotlin, Jetpack Compose (Material 3), ViewModel, Room (SQLite, `engchunks.db`), DataStore, WorkManager, Firebase Auth, Cloud Firestore (offline persistence, Security Rules), App Check, Gemini qua Firebase AI Logic (app không chứa khoá), Credential Manager. `minSdk` 26 (Android 8), `targetSdk` 37.

Code chia theo lớp (MVVM): **ui** (Screen Compose → ViewModel) → **data** (repository → nguồn dữ liệu) → **domain** (model và luật nghiệp vụ thuần Kotlin). Lớp dưới không biết lớp trên: `domain` không import `data` hay Android, `data` không import `ui`, Screen chỉ gọi ViewModel của nó.

```
app/src/main/java/com/example/studyheros/
  MainActivity.kt, AppStartup.kt   khởi động app (nạp nội dung, hẹn nhắc ôn, đồng bộ)
  ui/                  tầng giao diện, chia theo chức năng
    <chức năng>/         XxxScreen.kt (Compose, chỉ vẽ và gửi sự kiện) + XxxViewModel.kt (trạng thái, gọi repository)
    AppRoot.kt           điều hướng giữa các màn; AppViewModel cho tài khoản, quyền admin
    components/, theme/, common/   thành phần dùng chung, màu/phông, phạm vi ViewModel cho từng màn
  data/                tầng dữ liệu
    repository/          điểm vào cho ViewModel: ContentRepository, AuthRepository, UserRepository, VocabRepository, MyLessonRepository, ...
    local/               lưu trên máy: CardStore, SessionStore, SettingsStore (DataStore), SeedData, ...
    local/db/            Room: AppDatabase, Dao, Entity (schema xuất ở app/schemas/)
    remote/              Firebase: Cloud (Firestore), ContentDocs, App Check; GeminiApi (gợi ý cụm và câu qua AI Logic)
    sync/                đồng bộ hai chiều với Firestore: ContentSync, UserSync, UserSyncMerge
  domain/              luật nghiệp vụ thuần Kotlin, có unit test: XpStreak, SpacedRepetition, LessonForm, MyLessonForm, ...
    model/               Topic, Question, Chunk, LessonStatus, ContentSnapshot
  work/                WorkManager và thông báo: ReminderWorker, LockScreenWorker, OpenApp, SoloNotification, NotificationPermission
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
| Đưa rules và index lên | `cd firebase && npm install && npx firebase login && npm run deploy:rules` (đưa cả rules và index) | Bảo vệ dữ liệu theo vai trò (mỗi người chỉ đọc/ghi dữ liệu của mình, chỉ admin sửa bài học chung); index truy vấn. Làm lại mỗi khi `firestore.rules` đổi, trước khi cài bản app mới |
| Cấp quyền admin | Firestore → `users/{uid}` → đặt trường `role` (chuỗi) thành `admin` | Mở màn Quản lý bài học |
| Đẩy bài lên máy chủ | Trong app (admin): Hồ sơ → Quản lý bài học → Đẩy tất cả bài lên máy chủ | Đưa 10 chủ đề mẫu lên Firestore để sửa/ẩn từ xa |
| Đăng ký **App Check** | App Check → Apps: Play Integrity; Manage debug tokens: thêm token bản debug in ra Logcat (thẻ `DebugAppCheckProvider`) | Chỉ app thật gọi được Firebase |
| Bật **AI Logic** | Firebase Console → AI Services → AI Logic → Get started → Gemini Developer API (chạy được trên gói Spark miễn phí; project gói Blaze thì mỗi lượt gọi đều tính tiền) | Gợi ý cụm từ và viết câu ví dụ bằng Gemini |

Chưa làm các bước này thì app vẫn chạy: dữ liệu lưu trên máy, Hồ sơ hiện "Chưa kết nối được máy chủ".

**Gợi ý bằng Gemini** đi qua Firebase AI Logic nên người dùng không phải tạo khoá và app không chứa khoá Gemini nào. Cả app dùng chung một hạn mức, nên mỗi tài khoản chỉ được 30 lượt mỗi ngày (tính theo giờ Việt Nam; khách thì tính theo máy), và gợi ý cụm đã lấy được lưu trên máy để dùng lại.

- **App Check**: từ 2/11/2026 AI Logic bắt buộc App Check. Máy chạy bản debug chưa đăng ký debug token thì bị từ chối, app báo "Máy này chưa được xác nhận": lấy token trong Logcat (thẻ `DebugAppCheckProvider`) rồi thêm ở App Check → Apps → Manage debug tokens.
- **APK release gửi ngoài Google Play**: phải nới cài đặt Play Integrity của app trong App Check, không thì máy cài tay bị từ chối.
- **Dữ liệu gửi tới Google**: chữ ở ô Tiếng Anh (ô Cụm từ trong form của admin), tự gửi khi ngừng gõ 1 giây nếu đã đồng ý; từ và nghĩa trong bài khi nhờ viết câu ví dụ; tên chủ đề, tên các bài và các cụm của chủ đề khi admin nhờ gợi ý cả bài. Google có thể dùng để cải thiện sản phẩm và có người đọc, nên đừng nhập thông tin riêng tư. Trước lần gửi đầu app hỏi đồng ý; tắt lại ở Hồ sơ → Gợi ý AI. Chưa đồng ý thì vẫn tự nhập từ như thường.

### Project riêng cho Gemini (khi cần)

Cần khi project chính bị Google từ chối với lỗi "The Gemini API free tier is not available for this project" (xem Logcat thẻ `GeminiApi`). Khi đó chỉ Gemini đi qua project thứ hai; đăng nhập, Firestore và đồng bộ vẫn ở project chính.

1. Trong Firebase Console, tạo project và chọn gắn Firebase vào một project Google Cloud đang gọi Gemini miễn phí được.
2. Thêm app Android với package `com.example.englishstudyapp`, **để trống SHA-1** (cặp package + SHA-1 đã thuộc project chính).
3. Tải tệp cấu hình của app đó, đổi tên thành `app/google-services-ai.json` (đã nằm trong `.gitignore`, không commit) rồi build lại. Tệp thiếu trường hoặc sai package thì build dừng và báo rõ.
4. Ở project mới: bật **AI Logic** và đăng ký **App Check** như bảng trên. Vào Google Cloud Console → APIs & Services → Credentials, chắc rằng khoá API trong tệp cấu hình **không** được phép gọi Generative Language API: khoá này nằm trong APK, gọi thẳng được thì bỏ qua được App Check.
5. Bản debug: mỗi project có một debug token riêng, Logcat (thẻ `DebugAppCheckProvider`) in cả hai. Đường dẫn Console in kèm token ghi mã project; đăng ký token nào ở đúng project đó. Bản release dùng Play Integrity thì project mới cũng cần SHA-256 của khoá ký.

### APK demo dùng được Gemini trên mọi máy

Bản debug thường phải đăng ký token cho từng máy. Để gửi APK cho người chấm tự cài, build với một token chung:

1. Tạo một token dạng UUID, thêm vào App Check → Apps → ⋮ → Manage debug tokens của project gọi Gemini.
2. `./gradlew :app:assembleDebug -PaiDebugToken=<token>`, lấy APK ở `app/build/outputs/apk/debug/`.
3. Demo xong thì xoá token đó trong Console; các APK đã gửi hết gọi được Gemini, phần khác vẫn chạy.

Ai có APK này đều dùng được hạn mức Gemini của project: chỉ gửi riêng, không đăng công khai, không commit APK hay token. Build không có `-PaiDebugToken` thì APK không mang token.

Thử với **Firestore Emulator** (không đụng dữ liệu thật): xem mục "Chạy app với Firestore Emulator" trong [firebase/README.md](firebase/README.md).

## Dữ liệu mẫu và tài khoản thử

- Lần đầu mở app nạp sẵn **10 chủ đề × 10 bài học**, mỗi bài 10 cụm riêng (tổng 1000 cụm) kèm nghĩa và câu ví dụ. Phần Flash card dùng chính các cụm này, chia theo chủ đề → bài → 10 từ.
- Người học muốn thêm từ hay bài học cho riêng mình thì dùng Flash card → Bài học của bạn; bài học chung do admin sửa trong màn Quản lý bài học.
- Không có mật khẩu dùng chung trong repo. Để thử:
  - **Người học**: đăng nhập bằng một tài khoản Google bất kỳ, hoặc chọn Đăng ký trong form email để tạo tài khoản mới.
  - **Admin**: đăng nhập một lần để app tạo `users/{uid}`, rồi đặt `role` thành `admin` như bảng trên; app nhận vai trò mới ngay, không cần đăng nhập lại.
  - **Khách**: bấm "Học với tư cách khách" ở màn đăng nhập.

## Kịch bản demo (khoảng 10 phút)

1. Màn đăng nhập: thử form email (báo lỗi tại ô, quên mật khẩu), rồi đăng nhập Google.
2. Trang chủ: chuỗi ngày học, XP tuần, số thẻ cần ôn, các chủ đề.
3. Chọn chủ đề → bài học → chọn 3 cụm → chơi 3 trò chơi.
4. Luyện nói: đọc to 3 câu mẫu, xem điểm và chữ đọc sai, bấm Nghe lại.
5. Màn Kết quả: điểm 4 bài.
6. Flash card: ôn một chủ đề bằng nối từ; thêm một bài học của bạn (gõ "dog", chọn "hot dog" trong gợi ý) rồi luyện gõ chữ, cố ý gõ sai một từ.
7. Ôn tập: từ vừa gõ sai đã nằm trong App gợi ý; ôn một lượt, rồi thử Từ mình chọn.
8. Xếp hạng tuần: hạng của mình, đổi Tuần này/Tuần trước; tắt mạng rồi mở lại vẫn thấy dữ liệu gần nhất.
9. Hồ sơ: giờ nhắc, nhắc giữ chuỗi, giao diện tối, Đồng bộ dữ liệu.
10. Tài khoản admin: Quản lý bài học → sửa một bài, chuyển Ẩn; tài khoản người học bấm Cập nhật ở Hồ sơ thì bài đó biến mất (hai máy đều phải tải bài từ máy chủ trước đó, tức là admin đã đẩy bài lên và người học đã bấm Cập nhật một lần).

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
