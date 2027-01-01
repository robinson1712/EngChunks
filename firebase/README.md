# Firebase của EngChunks

Thư mục này chứa cấu hình Firestore dùng chung cho app:

- `firestore.rules`: Security Rules (vai trò `learner`/`admin`, XP tuần tăng tối đa 100 mỗi lần ghi, chỉ admin sửa nội dung, người học chỉ đọc bài Đã xuất bản; dữ liệu đồng bộ `users/{uid}/cards|results|vocab|days`, bài học tự tạo `users/{uid}/lessons` và số lượt hỏi Gemini `users/{uid}/usage/ai` chỉ chủ tài khoản đọc/ghi; bảng xếp hạng `leaderboard/{tuần}/entries/{uid}`).
- `firestore.indexes.json`: index cho truy vấn câu hỏi theo trạng thái/chủ đề/thứ tự và `xp` của bảng xếp hạng.
- `test/rules.test.mjs`, `test/usage.rules.test.mjs` (số lượt hỏi Gemini): test rules chạy trên Firebase Emulator.

## Chạy test rules

Cần Node.js 20+ và Java 11+ (có thể dùng JBR của Android Studio).

```
cd firebase
npm install
# Windows (Git Bash): export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"; export PATH="$JAVA_HOME/bin:$PATH"
npm test
```

`npm test` bật Firestore Emulator với project giả `demo-engchunks`, chạy `node --test test/` rồi tắt emulator. Không cần đăng nhập Firebase.

## Đưa rules lên Firebase

Chỉ chủ project làm, sau khi đã bật Firestore trong Firebase Console:

```
npx firebase login
npm run deploy:rules   # đưa cả rules và index
```

Đưa lại mỗi khi `firestore.rules` đổi, **trước** khi cài bản app mới. Bản app từ việc 102 lưu bài học tự tạo ở `users/{uid}/lessons`: rules chưa có phần này thì bài không lên được máy chủ. Từ việc 103, chưa đưa rules lên thì người đã đăng nhập không dùng được gợi ý Gemini. Bản app cũ vẫn chạy bình thường với rules mới. Rules của việc 91 chặn mọi người sửa bài học chung, kể cả admin.

## Cấp quyền admin

Người dùng tự tạo hồ sơ `users/{uid}` với `role: "learner"` khi đăng nhập lần đầu. Để cấp quyền admin, vào Firebase Console → Firestore → `users/{uid}` và đặt `role` (chuỗi) thành `admin` (hoặc nhờ một admin khác đổi). Rules chặn người học tự nâng quyền.

Hồ sơ tạo bằng bản app từ việc 91 tới 98 không có trường `role`; rules coi như người học. Muốn cấp quyền cho tài khoản đó thì thêm trường `role`.

Rules của việc 91 không kiểm giá trị `role`, nên nếu đã từng đưa bản đó lên thì xem lại trong Console có tài khoản lạ nào mang `role: "admin"` không trước khi đưa rules này lên.

## Chạy app với Firestore Emulator

Để thử app mà không đụng dữ liệu thật (hoặc khi project chưa bật Firestore):

```
cd firebase && npx firebase emulators:start --only firestore --project studyheros-2a758
# cửa sổ khác, ở thư mục gốc repo:
adb reverse tcp:8080 tcp:8080
./gradlew :app:installDebug -PfirestoreEmulator=127.0.0.1:8080
```

Bản debug cho phép kết nối không mã hoá tới `127.0.0.1`/`10.0.2.2` (`app/src/debug/res/xml/network_security_config.xml`); bản release luôn dùng project thật. Đăng nhập Google bình thường: emulator nhận token của Firebase Auth thật nên rules vẫn kiểm tra đúng `request.auth.uid`. Xem dữ liệu: `curl -H "Authorization: Bearer owner" http://127.0.0.1:8080/v1/projects/studyheros-2a758/databases/(default)/documents/users`.

Cài lại bản debug thường (không có `-PfirestoreEmulator`) để về project thật.
