# AC 97: comment và tài liệu luồng cho toàn app

Mục tiêu: người mới đọc code thấy ngay màn hình có nút gì, bấm thì gọi hàm nào, dữ liệu đi qua đâu. Mẫu và quy tắc: [../luong/PROMPT.md](../luong/PROMPT.md).

- AC-1. Khi mở file một màn hình thì đầu file có bảng: ai mở màn, thao tác, hàm chạy, kết quả; mọi chỗ bấm của màn đều có trong bảng.
- AC-2. Khi đọc tới một chỗ bấm trong code thì ngay trên nó có comment ghi chữ trên nút (đúng như trong code) và hàm được gọi.
- AC-3. Khi mở một ViewModel, Repository hoặc Store thì đầu class ghi ai gọi và đọc/ghi bảng hay collection nào; tên người gọi lấy từ kết quả search cả project.
- AC-4. Khi so code trước và sau, bỏ comment ra, thì giống hệt nhau: không đổi hành vi.
- AC-5. Khi một comment cũ sai so với code thì được sửa cho đúng.
- AC-6. Khi tìm tài liệu một luồng thì có `docs/luong/<luồng>.md` đủ ba phần: code nằm ở đâu, thao tác → hàm → kết quả, sơ đồ; ghi rõ dữ liệu nào chỉ ở trên máy, dữ liệu nào lên Firestore.
- AC-7. Khi người mới mở `docs/HuongDanDocCode.docx` thì đọc được: app làm gì, code chia lớp thế nào, nên đọc theo thứ tự nào, bảng dữ liệu, và từng luồng.

Không viết test mới vì không đổi hành vi; AC-4 kiểm bằng cách so code đã bỏ comment, build và chạy lại unit test có sẵn.
