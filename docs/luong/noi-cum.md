# Luồng màn Nối cụm với nghĩa

Người học chạm một cụm ở cột trái, rồi chạm nghĩa đúng ở cột phải.

## Code nằm ở đâu

| File | Việc |
|---|---|
| `ui/games/LessonMatchScreen.kt` | Vẽ màn hình, nhận thao tác chạm |
| `domain/MatchGame.kt` | Luật chấm (`MatchState.answer`, `meaningOwner`) |
| `ui/lesson/LessonViewModel.kt` | Lưu tiến độ khi chơi trong bài học |
| `ui/vocab/FlashCardMatchScreen.kt` | Chia vòng và ghi lịch ôn khi chơi "Nối từ" |
| `ui/review/ReviewGameScreen.kt` | Gọi màn này trong Ôn tập (xem [on-tap.md](on-tap.md)) |

## Thao tác → hàm → kết quả

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Chạm ô cụm (trái) | `picked = c.id` | Ô được chọn, chưa lưu gì |
| Chạm ô nghĩa (phải) | `state.answer(...)`, `onAnswer` | Đúng: hai ô xanh. Sai: hai ô đỏ 0,5 giây |
| "Gợi ý (n/3)" | `hints.next(...)` | Hiện gợi ý |
| "Bỏ qua" (bài học) | `onSkip` | Sang bài Điền cụm |
| "Tiếp tục" (Nối từ) | `onFinish` | Sang vòng sau |
| Nút trong cửa sổ điểm (bài học) | `onFinish` | Sang bài Điền cụm |
| Mũi tên quay lại | `onBack` | Rời màn |

## Sơ đồ: trong bài học

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as LessonMatchScreen
    participant D as MatchState (domain)
    participant V as LessonViewModel
    participant R as Room (lesson_session)
    U->>S: chạm cụm, rồi chạm nghĩa
    S->>D: answer(cụm, nghĩa)
    D-->>S: state mới (đúng hoặc sai)
    S-->>U: tô xanh hoặc đỏ
    S->>V: onProgress (cặp đã nối, số lần sai)
    V->>R: SessionStore.save
    U->>S: bấm nút trong cửa sổ điểm
    S->>V: onFinish (sạch lỗi?, điểm)
    V->>R: SessionStore.save (chuyển sang bước Điền cụm)
```

Mỗi lần nối còn báo `onAnswer` để `LessonViewModel.answered` nhớ kết quả xấu nhất của từng cụm. Kết quả này chỉ vào lịch ôn (`vocab_progress`) khi học xong cả lượt, trong `LessonViewModel.finish`.

Lượt học đang dở chỉ lưu trên máy, không đồng bộ lên Firestore.

## Sơ đồ: "Nối từ" (Flash card)

```mermaid
flowchart TD
    A[Chạm một cặp] --> B[MatchState.answer]
    B -->|sai| C[onAnswer: ghi QUÊN ngay cho từ bên trái]
    B -->|đúng hết| D[Nút Tiếp tục: onFinish]
    D -->|từ có dùng gợi ý| E[ghi CHƯA CHẮC]
    D -->|từ không dùng gợi ý| F[ghi NHỚ]
    C --> G[FlashCardViewModel.review]
    E --> G
    F --> G
    G --> H[ScheduleStore.answer]
    H --> I[(Room: vocab_progress)]
    I --> J[UserSync đẩy lên Firestore nếu đã đăng nhập]
```

Số lần sai của từng từ (`lapses`) chỉ lưu trên máy; mức, ngày ôn và trạng thái đã thuộc được đồng bộ.

Từ đã sai hôm nay mà cuối vòng nối đúng thì lịch giữ nguyên, từ vẫn nằm trong Ôn tập (`SpacedRepetition.drill`).

Luật riêng của "Nối từ": từ lần sai thứ 4, mỗi lần sai phải nối lại từ đầu (`MatchState.RESET_FROM`).
