# AC việc 91: Bỏ tài khoản admin

> Hết hiệu lực: tài khoản admin đã được đưa lại ở việc 99, xem [99-dua-lai-tai-khoan-admin.md](99-dua-lai-tai-khoan-admin.md).

Gộp từ bản của lead (13 mục) và bản của coder (32 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). Phần nói về admin ở AC 84 và 89 hết hiệu lực.

## Vì sao có việc này
Admin trước đây dùng để thêm từ và bài học mới. Nay người học tự thêm được ở Bài học của bạn, nên app chỉ còn một loại người dùng. Bỏ hết code, quyền, test và tài liệu chỉ phục vụ admin.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Trạng thái Nháp (`DRAFT`) | không nhắc | giữ để đọc dữ liệu cũ | Bỏ: chỉ admin tạo ra. Dữ liệu cũ đọc thành Ẩn, người học vẫn không thấy |
| Lắng nghe `users/{uid}` | không nhắc | bỏ | Coder: chỉ dùng để theo dõi vai trò |
| Lỗi hồ sơ khi đổi tài khoản | không nhắc | xoá lỗi của tài khoản trước | Coder |

## Giao diện và điều hướng
- **AC-1** Khi người đã đăng nhập mở Hồ sơ (kể cả tài khoản còn `role: "admin"` trên Firestore) thì không có dòng "Vai trò" và "Quản lý bài học"; nhóm Tài khoản chỉ còn Đồng bộ dữ liệu và Đăng xuất, giữa hai dòng đúng một đường kẻ. Khách thì như cũ.
- **AC-2** Khi khôi phục route đã lưu `Admin`, `AdminEdit|` hoặc `AdminEdit|q-1` thì về Trang chủ, không crash.
- **AC-3** Khi đang dùng app thì không còn đường nào mở màn quản lý hay soạn bài chung.

## Lỗi máy chủ (trước đây hiện dưới dòng Vai trò)
- **AC-4** Khi tạo hoặc cập nhật `users/{uid}` bị lỗi thì dòng "Đồng bộ dữ liệu" hiện lỗi đó, kể cả khi chưa lượt đồng bộ nào chạy.
- **AC-5** Khi dòng "Đồng bộ dữ liệu" chọn chữ thì theo thứ tự: đang đồng bộ, lỗi đồng bộ, lỗi hồ sơ, giờ đồng bộ gần nhất, chữ mặc định.
- **AC-6** Khi ghi hồ sơ lại thành công, đăng xuất hoặc đổi tài khoản thì lỗi hồ sơ cũ biến mất.

## Hồ sơ người dùng
- **AC-7** Khi đăng nhập lần đầu thì hồ sơ được tạo với đúng các trường `displayName`, `email`, `photoUrl`, `createdAt`, `lastLoginAt`, `updatedAt`, không có `role`; tài khoản thiếu email hay ảnh thì trường đó vẫn có, giá trị `null`, như cũ.
- **AC-8** Khi đăng nhập lại thì cập nhật như cũ và không đụng `role` có sẵn trên máy chủ. App không đọc `role`, không lắng nghe `users/{uid}`, không đọc hay ghi khoá `role_<uid>` trên máy; dữ liệu học vẫn đồng bộ ngay sau khi hồ sơ ghi xong.

## Nội dung bài học
- **AC-9** Khi tải bài thì mọi tài khoản và khách chỉ truy vấn `topics`, `questions` có `status == PUBLISHED` (cùng `chunks`), gộp như cũ; hai lần tự tải cách nhau dưới 1 phút vẫn gộp làm một, nút Cập nhật vẫn tải ngay.
- **AC-10** Khi đọc trạng thái trong Room thì `PUBLISHED`, `HIDDEN` giữ nguyên, mọi giá trị khác (gồm `DRAFT` cũ) thành `HIDDEN`: bài không hiện, không crash. Room không đổi phiên bản.
- **AC-11** Khi tài liệu Firestore có trạng thái lạ (gồm `DRAFT`) thì bỏ qua tài liệu đó.
- **AC-12** Khi máy của admin cũ còn bài đã xuất bản tự soạn thì bài vẫn còn trên máy. Máy chủ trống hoặc mất mạng thì vẫn giữ bài có sẵn, như cũ.

## Security Rules
- **AC-13** Khi bất kỳ ai (kể cả tài khoản có `role: "admin"`) tạo, sửa, xoá `topics`, `questions`, `chunks` thì bị từ chối.
- **AC-14** Khi đọc `topics`, `questions` thì chỉ tài liệu `PUBLISHED` đọc được, với mọi tài khoản và khách; truy vấn không lọc bị từ chối; `chunks` ai cũng đọc được.
- **AC-15** Khi đọc, sửa hoặc xoá `users/{uid}` của người khác thì bị từ chối, với mọi tài khoản.
- **AC-16** Khi chủ tài khoản tạo hồ sơ không có `role` (app mới) hoặc có `role: "learner"` (app cũ) thì được.
- **AC-17** Khi chủ tài khoản cập nhật hồ sơ, dù tài liệu không có `role`, có `learner` hay `admin`, thì được, miễn đúng luật XP và trường hợp lệ như cũ.
- **AC-18** `role` chỉ còn trong danh sách trường được phép, có comment ghi là trường cũ; không quyền nào dựa vào nó, nên rules không cần kiểm giá trị (đặt `role` thành gì cũng không được thêm quyền). Luật của `cards`, `results`, `vocab`, `days`, `leaderboard` không đổi.

## Mã nguồn, test, tài liệu
- **AC-19** Không còn: thư mục `ui/admin`, `AdminRepository`, `AdminFilter`, file `LessonForm.kt`, enum `Role`, `isAdmin`, `profileStatus`, `ContentDocs.toMap`, `ContentDao.saveQuestion/setQuestionStatus/deleteQuestion/countByStatus`, `LessonStatus.DRAFT` và `LessonStatus.label`.
- **AC-20** Khi tìm "admin", "quản trị", "vai trò" trong `app/src`, `README.md`, `firebase/` (trừ `package-lock.json`, `node_modules`) thì chỉ còn test rules và ghi chú cho trường cũ ở AC-18, test AC-2, và chữ trùng ("badminton", "đóng vai trò"). Comment được viết lại thì vẫn giữ lý do kỹ thuật.
- **AC-21** Unit test, `assembleDebug`, `compileDebugAndroidTestKotlin` và test rules đều qua.
- **AC-22** README, `firebase/README.md` không còn hướng dẫn cấp quyền, đẩy bài, tài khoản thử admin; có ghi phải đưa rules mới lên trước khi dùng bản app mới. `docs/TASKS.md` có việc 91.

## Phải giữ lại
- `'role'` trong danh sách trường của `validUser`: hồ sơ cũ đã có trường này và bản app cũ vẫn ghi nó; bỏ thì người dùng cũ không cập nhật được hồ sơ.
- `ContentSync`, `ContentMerge`, `LessonStatus.PUBLISHED/HIDDEN`, nút Cập nhật bài học: đường người học nhận bài chung, không riêng của admin.

## Ngoài phạm vi
Xoá trường `role` trên Firestore; xoá nội dung đã đưa lên Firestore; đưa rules lên máy chủ (chủ project chạy `npm run deploy:rules`); chia sẻ Bài học của bạn giữa các máy; sửa ghi chép việc cũ và file seminar.
