# Cấu hình đăng nhập Google (Firebase)

App chạy được khi chưa cấu hình: chỉ học ở chế độ khách, nút Google báo "Chưa cấu hình Firebase".

1. Firebase Console → tạo project → thêm app Android `com.example.englishstudyapp` (kèm SHA-1 của khoá debug: `./gradlew signingReport`).
2. Authentication → Sign-in method → bật **Google**.
3. Tải `google-services.json` đặt vào `app/` (repo đã có sẵn tệp của project `studyheros-2a758`; chỉ tải lại khi đổi project hoặc thêm SHA-1).
4. Build lại; plugin tự sinh `default_web_client_id` cho nút đăng nhập.

## Quy tắc dữ liệu

- Đã đăng nhập: thẻ sổ tay, tiến độ từ vựng, lịch sử bài nói, XP và streak lưu riêng theo `uid` trên máy.
- Khách: học đủ mọi bài, nhưng không ghi lịch sử bài nói, XP, streak; thẻ và tiến độ từ vựng chỉ giữ trong phiên và bị xoá khi mở lại app.
