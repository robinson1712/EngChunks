# Firebase của EngChunks

Thư mục này chứa cấu hình Firestore dùng chung cho app:

- `firestore.rules`: Security Rules (vai trò `learner`/`admin`, XP tuần tăng tối đa 100 mỗi lần ghi, chỉ admin sửa nội dung, người học chỉ đọc bài Đã xuất bản).
- `firestore.indexes.json`: index cho truy vấn câu hỏi theo trạng thái/chủ đề/thứ tự.
- `test/rules.test.mjs`: test rules chạy trên Firebase Emulator.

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
npm run deploy:rules
```

## Cấp quyền admin

Người dùng tự tạo hồ sơ `users/{uid}` với `role: "learner"` khi đăng nhập lần đầu. Để cấp quyền admin, vào Firebase Console → Firestore → `users/{uid}` và đổi `role` thành `admin` (hoặc nhờ một admin khác đổi). Rules chặn người học tự nâng quyền.
