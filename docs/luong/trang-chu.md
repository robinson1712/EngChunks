# Luồng Trang chủ

Người học xem chuỗi ngày học, XP, số thẻ cần ôn, rồi chọn học tiếp hoặc chọn một chủ đề.

## Code nằm ở đâu

| File | Việc |
|---|---|
| `ui/home/HomeScreen.kt` | Vẽ Trang chủ, nhận thao tác chạm |
| `ui/home/HomeViewModel.kt` | Gộp số liệu, thẻ đến hạn và nội dung thành một trạng thái |
| `data/repository/UserStatsRepository.kt` | Streak, XP, câu hỏi đang học dở |
| `data/repository/ReviewRepository.kt` | Đếm số thẻ đến hạn (`observeDueCount`) |
| `data/repository/ContentRepository.kt` | Chủ đề và bài học |
| `domain/XpStreak.kt` | Luật streak (`displayStreak`, `atRisk`) |
| `ui/AppRoot.kt` | Đổi màn khi Trang chủ báo ra |
| `ui/components/FunNavBar.kt` | Thanh bốn tab ở dưới |

## Thao tác → hàm → kết quả

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Ảnh đại diện | `onOpenProfile` | Mở Hồ sơ |
| "Đăng nhập" (chỉ khách) | `onOpenProfile` | Mở Hồ sơ |
| "Ôn ngay" (khi có thẻ đến hạn) | `onOpenReview` | Mở Ôn tập |
| "Tiếp tục bài đang học" (khi có lượt dở) | `onContinue` | Mở lại đúng bước đang dở |
| "Flash card" | `onOpenVocab` | Mở Flash card |
| "Ôn tập" | `onOpenReview` | Mở Ôn tập |
| "Xếp hạng tuần" | `onOpenLeaderboard` | Mở Xếp hạng tuần |
| Thẻ một chủ đề | `onOpenTopic` | Mở danh sách bài của chủ đề |
| Tab "Trang chủ", "Flash card", "Ôn tập", "Hồ sơ" | `NavItem.onClick` | Đổi màn |

## Sơ đồ: dữ liệu hiện lên màn

```mermaid
flowchart LR
    A[(Room: progress, day_xp)] --> D[UserStatsRepository.observe]
    B[(Room: lesson_session)] --> D
    C[(Room: vocab_progress)] --> E[ReviewRepository.observeDueCount]
    F[(Room: topics, questions, chunks)] --> G[ContentRepository.snapshot]
    D --> H[HomeViewModel.state]
    E --> H
    G --> H
    H --> I[HomeScreen]
```

## Sơ đồ: học tiếp bài dở

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as HomeScreen
    participant A as AppRoot
    participant V as LessonViewModel
    U->>S: chạm thẻ Tiếp tục bài đang học
    S->>A: onContinue
    A->>V: đọc session
    V-->>A: lượt dở trong lesson_session
    A->>A: session.toScreen
    A-->>U: mở đúng bước đang làm
```

## Dữ liệu ở đâu

Trang chủ chỉ đọc, không ghi gì.

- Chỉ ở máy: lượt học đang dở (`lesson_session`).
- Đồng bộ lên Firestore nếu đã đăng nhập: streak và XP (`users/{uid}`), XP từng ngày (`days`), lịch ôn (`vocab`).
- Bài tự tạo đang học dở đọc từ `users/{uid}/lessons` (`MyLessonRepository`).
- Nội dung chủ đề và bài học tải từ Firestore về máy (`ContentSync`).
- Khách: streak và XP luôn là 0.
