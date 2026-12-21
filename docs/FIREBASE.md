# Bật nhận xét bằng AI

Chưa làm các bước này thì app vẫn build và chạy, chỉ ẩn phần "Nhận xét của AI".

1. Vào https://console.firebase.google.com, tạo dự án (gói miễn phí Spark là đủ).
2. Thêm ứng dụng Android với tên gói `com.example.englishstudyapp`, tải `google-services.json` và đặt vào thư mục `app/`.
3. Trong dự án, mở AI Services → AI Logic → Get started, chọn Gemini Developer API.
4. Chạy bản debug, mở Logcat tìm dòng `DebugAppCheckProvider: Enter this debug secret...`, rồi thêm mã đó ở Security → App Check → Apps → Manage debug tokens. Mỗi máy/máy ảo một mã.
5. Nói một câu, ở màn kết quả bấm "Xin nhận xét".

Ghi chú:

- `google-services.json` không được đưa lên git, mỗi người tự tải về đặt vào `app/`.
- Không chia sẻ mã debug.
- Bản release dùng Play Integrity: cần đăng ký SHA-256 của khoá ký trong App Check.
- Mô hình đang dùng khai báo ở `data/AiCoach.kt`.
