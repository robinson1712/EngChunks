# Luồng Quản lý bài học (admin)

Admin thêm, sửa, ẩn, xoá bài học chung và đẩy lên Firestore để mọi người học nhận được. Người học thường không vào được các màn này; họ tự thêm bài cho riêng mình ở [Bài học của bạn](flash-card.md).

## Code nằm ở đâu

Đường dẫn tính từ `app/src/main/java/com/example/studyheros/`.

| File | Việc |
|---|---|
| `ui/admin/AdminLessonListScreen.kt` | Danh sách bài học, tìm, lọc, đổi trạng thái, đẩy bài |
| `ui/admin/AdminLessonListViewModel.kt` | Bộ lọc và các thao tác của danh sách |
| `ui/admin/AdminLessonEditScreen.kt` | Form thêm/sửa bài học, hộp thoại chủ đề mới |
| `ui/admin/AdminLessonEditViewModel.kt` | Giữ bản nháp đang soạn, kiểm tra và lưu |
| `ui/admin/LessonAsker.kt`, `domain/LessonSuggest.kt` | Nhờ Gemini gợi ý cả bài, xem [Gợi ý từ bằng Gemini](goi-y-gemini.md) |
| `data/repository/AdminRepository.kt` | Ghi Room rồi gửi lên Firestore |
| `data/repository/UserRepository.kt` | Theo dõi vai trò `role` của tài khoản |
| `domain/AdminFilter.kt` | Luật tìm và lọc danh sách |
| `domain/LessonForm.kt` | Luật kiểm tra từng ô của form, khớp với Security Rules |
| `domain/UserProfile.kt` | `Role`: người học hoặc quản trị viên |
| `firebase/firestore.rules` | Máy chủ chỉ nhận bài từ tài khoản có `role: "admin"` |

## Ai là admin

`users/{uid}` trên Firestore có `role: "admin"`. Vai trò do chủ project đặt trong Firebase Console ; app không có nút nào để đổi vai trò. Thiếu `role` hoặc giá trị lạ thì là người học.

`UserRepository.listen` theo dõi hồ sơ, nên đổi vai trò là app nhận ngay. Vai trò được nhớ trên máy (SharedPreferences `auth`) để mất mạng vẫn đúng. Bị bỏ quyền khi đang mở màn quản lý thì `AppRoot` đưa về Hồ sơ.

## Thao tác → hàm → kết quả

### Danh sách bài học (`AdminLessonListScreen`)

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Dòng "Quản lý bài học" ở Hồ sơ | `onOpenAdmin` | Mở màn này |
| Nút quay lại | `onBack` | Về Hồ sơ |
| Ô "Tìm theo tên bài hoặc chủ đề" | `AdminLessonListViewModel.setQuery` | Lọc danh sách |
| "Tất cả", "Nháp", "Đã xuất bản", "Ẩn" | `setStatus` | Lọc theo trạng thái |
| "Mọi chủ đề", ô từng chủ đề | `setTopic` | Lọc theo chủ đề |
| "Sửa" | `onEdit(id)` | Mở form của bài đó |
| Nút ba chấm → "Xuất bản", "Chuyển về Nháp", "Ẩn khỏi người học" | `setQuestionStatus` | Đổi trạng thái, gửi lên máy chủ |
| Nút ba chấm → "Xoá", rồi "Xoá" trong hộp thoại | `delete` | Xoá bài trên máy và trên máy chủ |
| "Thêm bài học" | `onEdit(null)` | Mở form trống |
| "⬆  Đẩy tất cả bài lên máy chủ", rồi "Đẩy lên" | `uploadAll` | Ghi mọi chủ đề, cụm, bài trên máy lên Firestore |

### Form bài học (`AdminLessonEditScreen`)

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Nút quay lại, Back | `leave` | Có thay đổi thì hỏi "Bỏ thay đổi" hay "Ở lại", không thì về danh sách |
| Ô "Chủ đề" | `update` | Chọn chủ đề |
| "Chủ đề mới…", rồi "Tạo" | `addTopic` | Lưu chủ đề mới và chọn nó |
| Ô tên bài, ba nút trạng thái | `update` | Sửa bản nháp trong bộ nhớ |
| "Gợi ý tên bài và cụm từ" / "Gợi ý cụm từ cho bài này" | `suggestLesson` | Gemini điền tên bài (nếu trống) và các cụm còn trống cho đủ 10; không đụng chữ đã gõ |
| "Thêm cụm", mũi tên lên, xuống và "Xoá" ở từng cụm | `addChunk`, `moveChunk`, `removeChunk` | Sửa danh sách cụm (5–10 cụm) |
| Ô "Cụm từ" | `setChunkText` | Sửa bản nháp; ngừng gõ 1 giây thì Gemini gợi ý cụm (nếu đã đồng ý gửi chữ) |
| Bấm một cụm gợi ý | `pick` | Điền cụm, nghĩa, câu, nghĩa câu; xoá ô biến thể |
| "Gợi ý câu" | `suggestExample` | Gemini viết câu ví dụ và nghĩa câu cho cụm đó |
| Các ô khác của cụm | `updateChunk` | Sửa bản nháp trong bộ nhớ |
| "Lưu bài học" / "Lưu thay đổi" | `save` | Còn lỗi thì tô đỏ từng ô, đủ thì lưu và về danh sách |
| "Xoá bài học này", rồi "Xoá" | `delete` | Xoá bài, về danh sách |

## Sơ đồ: lưu một bài

```mermaid
sequenceDiagram
    actor A as Admin
    participant S as AdminLessonEditScreen
    participant V as AdminLessonEditViewModel
    participant D as LessonForm (domain)
    participant R as AdminRepository
    participant L as Room
    participant F as Firestore
    participant M as AdminLessonListScreen
    A->>S: bấm Lưu
    S->>V: save
    V->>D: validate
    D-->>V: lỗi từng ô (nếu có)
    V->>R: saveQuestion
    R->>L: ghi bài và cụm
    R->>F: gửi chủ đề, cụm và bài (chạy nền)
    F-->>R: đã nhận hoặc bị từ chối
    R-->>M: serverStatus (dòng trạng thái ở danh sách)
```

## Sơ đồ: bài tới tay người học

```mermaid
flowchart LR
    A[Admin xuất bản] --> B[(Firestore: topics, questions, chunks)]
    B --> C[ContentSync.pull trên máy người học]
    C --> D[(Room)]
    D --> E[Bài hiện trong app]
    F[Admin ẩn, chuyển về Nháp hoặc xoá] --> B
    C -->|bài từng tải về, nay không còn trong danh sách| G[Ẩn trên máy người học]
```

Người học nhận bài khi mở app, khi có mạng lại hoặc bấm "Cập nhật" ở Hồ sơ.

Lưu ý: 100 bài mẫu có sẵn trong app. Máy người học chỉ ẩn một bài nếu trước đó đã tải bài ấy từ máy chủ. Vì vậy muốn ẩn hay xoá bài mẫu thì phải "Đẩy tất cả bài lên máy chủ" trước; máy cài mới sau khi bài đã bị ẩn vẫn thấy bài mẫu đó.

## Dữ liệu ở đâu

- Trên máy: bảng `topics`, `questions`, `chunks`. Ghi trước nên mất mạng admin vẫn sửa được.
- Trên Firestore: `topics`, `questions`, `chunks`. Firestore tự xếp hàng khi mất mạng rồi gửi sau.
- Bản nháp đang soạn chỉ nằm trong ViewModel: xoay màn hình thì còn, rời màn thì mất.
