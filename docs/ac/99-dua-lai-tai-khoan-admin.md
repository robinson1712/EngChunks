# AC việc 99: Đưa lại tài khoản admin

Gộp từ bản của lead (15 mục) và bản của coder (22 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). Thay toàn bộ [AC việc 91](91-bo-tai-khoan-admin.md).

## Vì sao có việc này
Việc 91 gỡ tài khoản admin vì người học đã tự thêm bài được. Nay cần lại: admin sửa bài học chung cho mọi người, còn Bài học của bạn chỉ mình thấy. Đảo ngược commit của việc 91, giữ nguyên các việc 88–98, và sửa chỗ đảo ngược đơn thuần sẽ hỏng.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Chủ hồ sơ thêm `role: "learner"` vào hồ sơ chưa có `role` | cho phép | từ chối | Lead: không tăng quyền, và luật gọn hơn (thiếu `role` coi như `learner`) |
| 1000 cụm mẫu có qua được form soạn bài không | không nhắc | có | Coder |
| Lỗi hồ sơ cũ khi đổi tài khoản | xoá, giữ từ việc 91 | để như trước việc 91 | Lead: đã sửa rồi thì không đưa lỗi về |

## Giao diện và điều hướng
- **AC-1** Khi người đã đăng nhập mở Hồ sơ thì nhóm Tài khoản có lần lượt: Đồng bộ dữ liệu, "Vai trò: Người học" hoặc "Vai trò: Quản trị viên", "Quản lý bài học" (chỉ admin), Đăng xuất. Khách không thấy hai dòng ở giữa.
- **AC-2** Khi admin bấm "Quản lý bài học" thì tìm, lọc, thêm, sửa, đổi trạng thái, xoá, đẩy tất cả bài chạy như trước việc 91; nút lùi đi Soạn bài → Quản lý → Hồ sơ.
- **AC-3** Khi khôi phục route `Admin`, `AdminEdit|`, `AdminEdit|q-1` thì ra đúng màn; người không phải admin, hoặc bị bỏ quyền khi đang mở, thì về Hồ sơ.

## Hồ sơ và vai trò
- **AC-4** Khi đăng nhập lần đầu thì hồ sơ có `role: "learner"`; đăng nhập lại thì không ghi `role`.
- **AC-5** Khi hồ sơ không có `role` (app việc 91–98 tạo) hoặc `role` lạ thì app coi là Người học.
- **AC-6** Khi `role` đổi trên máy chủ thì app đổi ngay và tải lại bài theo quyền mới; vai trò nhớ theo tài khoản để mất mạng vẫn đúng; đăng xuất thì về Người học.
- **AC-7** Khi ghi hoặc đọc hồ sơ lỗi thì dòng Vai trò hiện lỗi đó; ghi được thì hiện "Hồ sơ đã lưu trên máy chủ"; đổi tài khoản hoặc đăng xuất thì lỗi cũ biến mất.

## Nội dung bài học
- **AC-8** Khi admin tải bài thì nhận mọi trạng thái; người học và khách chỉ truy vấn `PUBLISHED`. Bài Nháp/Ẩn không hiện ở màn học với bất kỳ ai.
- **AC-9** Khi Room đọc trạng thái thì `DRAFT`, `PUBLISHED`, `HIDDEN` giữ nguyên, giá trị lạ thành Nháp. Tài liệu Firestore có trạng thái lạ thì bỏ qua. Room vẫn là phiên bản 11.
- **AC-10** Khi admin mở bất kỳ bài nào trong 100 bài mẫu (10 cụm) rồi lưu mà không đổi gì thì form không báo lỗi, và mọi trường nằm trong giới hạn của rules.
- **AC-11** Khi admin đẩy tất cả bài thì chỉ gửi bài học chung; Bài học của bạn không hiện ở màn Quản lý và không bị gửi.

## Security Rules
- **AC-12** Khi chủ tài khoản tạo hồ sơ không có `role` hoặc có `role: "learner"` thì được; `admin` hay giá trị khác thì bị từ chối.
- **AC-13** Khi chủ tài khoản cập nhật hồ sơ không có `role` (tên, giờ đăng nhập, XP đúng luật) thì được; thêm `role: "learner"` cũng được.
- **AC-14** Khi chủ tài khoản tự đặt `role: "admin"` (hồ sơ đang là `learner` hoặc chưa có `role`, sửa hay ghi đè cả tài liệu) thì bị từ chối.
- **AC-15** Khi tài khoản chưa có `role`, hoặc chưa có hồ sơ, thử quyền admin (đọc hồ sơ người khác, đọc bài Nháp/Ẩn, ghi bài) thì bị từ chối; đọc bài đã xuất bản vẫn được.
- **AC-16** Khi admin đọc hồ sơ người khác, hoặc tạo/sửa/xoá `topics`, `questions`, `chunks` hợp lệ thì được; dữ liệu sai định dạng thì bị từ chối. Admin chỉ đổi được `role`, `updatedAt` của người khác, kể cả hồ sơ chưa có `role`.
- **AC-17** Khi người không phải admin ghi `topics`, `questions`, `chunks` thì bị từ chối. Luật của `cards`, `results`, `vocab`, `days`, `leaderboard` không đổi.

## Mã nguồn, test, tài liệu
- **AC-18** Các việc 88–98 còn nguyên: không có Sổ tay, 1000 cụm mẫu, comment luồng của việc 97, giờ nhắc tự chọn của việc 98.
- **AC-19** File của admin có comment luồng theo quy ước việc 97 và có [luong/quan-ly-bai-hoc.md](../luong/quan-ly-bai-hoc.md).
- **AC-20** README và `firebase/README.md` có cách cấp quyền admin, xem lại tài khoản mang `role: "admin"` lạ, và đưa rules mới lên trước khi cài app.
- **AC-21** Unit test, `assembleDebug`, `compileDebugAndroidTestKotlin` và test rules đều qua.

## Ngoài phạm vi
- Đưa rules lên máy chủ và cấp quyền admin (chủ project làm).
- Hạn chế có từ trước việc 91, giữ nguyên: "Đẩy tất cả bài lên máy chủ" ghi đè bản trên máy chủ dù bản đó mới hơn; máy từng bị bỏ quyền admin rồi được cấp lại có thể thấy bài Nháp thành Ẩn; bài mẫu bị ẩn hoặc xoá trên máy chủ chỉ biến mất ở máy đã từng tải bài đó, máy cài mới vẫn thấy.
