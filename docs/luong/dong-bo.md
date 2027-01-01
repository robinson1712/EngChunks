# Luồng đồng bộ

App tự tải bài học mới và giữ tiến độ của tài khoản giống nhau giữa máy và Firestore. Luồng này không có màn riêng.

## Code nằm ở đâu

| File | Việc |
|---|---|
| `data/sync/ContentSync.kt` | Tải bài học từ Firestore về Room (một chiều) |
| `data/remote/ContentDocs.kt` | Đổi tài liệu Firestore sang model; luật gộp nội dung `ContentMerge` |
| `data/sync/UserSync.kt` | Đồng bộ dữ liệu học tập (hai chiều) |
| `data/sync/UserSyncMerge.kt` | Luật gộp dữ liệu học tập |
| `data/remote/Cloud.kt` | Điểm vào Firestore, kiểm tra mạng |
| `data/local/OldCardImport.kt` | Lấy lại lịch ôn từ thẻ của Sổ tay cũ, chỉ một lần |
| `firebase/firestore.rules` | Máy chủ chỉ nhận đúng các trường cho phép |

## Khi nào chạy → hàm → kết quả

| Khi nào chạy | Hàm | Kết quả |
|---|---|---|
| Mở app đang có mạng, hoặc có mạng lại | `ContentSync.pull` | Tải bài mới; hai lần tự gọi trong 1 phút chỉ tải một lần |
| Mở app đang có mạng, hoặc có mạng lại | `UserSync.request` (1 giây) | Đồng bộ dữ liệu học tập |
| Đăng nhập, hoặc mở app khi đã đăng nhập | `UserRepository.onAccountChanged` → `UserSync.request` | Có hồ sơ rồi đồng bộ ngay |
| Bảng `session_results`, `vocab_progress`, `progress`, `day_xp` đổi | `UserSync.watch` → `request` (8 giây) | Gộp nhiều thay đổi thành một lần gửi |
| Mở Xếp hạng tuần này | `UserSync.sync` | Gửi điểm mới nhất trước khi tải bảng |
| Vai trò tài khoản đổi | `UserRepository.listen` → `ContentSync.pull(force)` | Tải lại bài theo quyền mới |
| Nút "Đồng bộ" ở Hồ sơ | `ProfileViewModel.syncNow` → `UserSync.sync` | Đồng bộ ngay |
| Nút "Cập nhật" ở Hồ sơ | `ProfileViewModel.refreshContent` → `ContentSync.pull(force)` | Tải bài ngay, bỏ giới hạn 1 phút |

Khách không đồng bộ dữ liệu học tập. Chưa cấu hình Firebase thì cả hai không làm gì.

## Sơ đồ: tải bài học

```mermaid
flowchart TD
    A[ContentSync.pull] --> B[Đọc topics, questions và chunks]
    B --> C[ContentMerge.plan]
    C --> D[(Room: topics, questions, chunks, meta)]
    D --> E{Có thay đổi}
    E -->|có| F[ContentRepository.refresh]
    F --> G[Màn hình vẽ lại]
```

Người học chỉ tải bài đã xuất bản, admin tải mọi trạng thái. Bản trên máy chủ mới hơn thì ghi đè. Bài bị gỡ trên máy chủ thì ẩn trên máy, trừ khi đang đọc từ bộ nhớ đệm.

## Sơ đồ: dữ liệu học tập

```mermaid
sequenceDiagram
    participant R as Room
    participant Y as UserSync
    participant M as UserSyncMerge
    participant F as Firestore
    Y->>F: đọc results, vocab, days và hồ sơ
    Y->>R: đọc dữ liệu trên máy
    Y->>M: gộp hai phía
    M-->>Y: phần ghi về máy và phần gửi lên
    Y->>R: ghi trong một giao dịch
    Y->>F: gửi phần còn thiếu
    Y->>F: streak, XP và bảng xếp hạng
```

Luật gộp (`UserSyncMerge`): tiến độ từ vựng lấy bản sửa sau; lịch sử chỉ thêm; XP theo ngày, XP tổng và kỷ lục lấy số lớn hơn; streak theo bên học gần nhất. XP tuần được ghi từng bước tối đa 100.

## Dữ liệu ở đâu

| Dữ liệu | Ở máy | Trên Firestore |
|---|---|---|
| Lịch sử lượt học (bài tự tạo thì không kèm lời đọc) | `session_results` | `users/{uid}/results` |
| Lịch ôn: mức, ngày ôn, đã thuộc | `vocab_progress` | `users/{uid}/vocab` |
| XP từng ngày | `day_xp` | `users/{uid}/days` |
| Streak, XP tổng, XP tuần | `progress` | `users/{uid}`, `leaderboard` |
| Bài học | `topics`, `questions`, `chunks` | `topics`, `questions`, `chunks` (chỉ admin ghi, xem [quan-ly-bai-hoc.md](quan-ly-bai-hoc.md)) |

Chỉ ở trên máy, không đồng bộ: số lần sai và ngày bắt đầu mức (`lapses`, `lapsedAt`, `levelSince`), lượt học đang dở (`lesson_session`), từ tự chọn để ôn (`vocab_picks`), bài tự tạo (`my_lessons`, `my_words`), cài đặt.

Mất mạng thì dữ liệu vẫn lưu trên máy và được gửi ở lần sau.
