# Cấu hình đăng nhập Google (Firebase)

App chạy được khi chưa cấu hình: chỉ học ở chế độ khách, nút Google báo "Chưa cấu hình Firebase".

1. Firebase Console → tạo project → thêm app Android `com.example.englishstudyapp` (kèm SHA-1 của khoá debug: `./gradlew signingReport`).
2. Authentication → Sign-in method → bật **Google**.
3. Tải `google-services.json` đặt vào `app/` (repo đã có sẵn tệp của project `studyheros-2a758`; chỉ tải lại khi đổi project hoặc thêm SHA-1).
4. Build lại; plugin tự sinh `default_web_client_id` cho nút đăng nhập.

## Quy tắc dữ liệu

- Đã đăng nhập: lịch ôn từng từ, lịch sử bài nói, XP và streak lưu riêng theo `uid` trên máy và đồng bộ lên Firestore.
- Bài học tự tạo lưu ở Firestore `users/{uid}/lessons`, đổi máy chỉ cần đăng nhập là có lại. Phải đưa `firebase/firestore.rules` lên trước khi cài bản app có phần này.
- Số lượt hỏi Gemini: người đã đăng nhập đếm trên Firestore (`users/{uid}/usage/ai`), khách đếm trên máy. Phần này cũng cần rules mới.
- Khách: học đủ mọi bài, nhưng không ghi lịch sử bài nói, XP, streak; lịch ôn và bài học tự tạo chỉ giữ trong phiên và bị xoá khi mở lại app.
