# Luồng Ôn tập

Người học ôn các từ sắp quên (App gợi ý) hoặc các từ tự chọn (Từ bạn chọn), tự chấm "Đã nhớ" hay "Chưa nhớ" để app xếp ngày ôn tiếp theo.

## Code nằm ở đâu

Đường dẫn tính từ `app/src/main/java/com/example/studyheros/`.

| File | Việc |
|---|---|
| `ui/review/ReviewHomeScreen.kt` | Màn Ôn tập: hai nhánh và lối sang cài đặt màn hình khoá |
| `ui/review/ReviewHomeViewModel.kt` | Số thẻ đến hạn, vài từ hiện sẵn, số từ đã chọn |
| `ui/review/ReviewSessionScreen.kt` | Phiên ôn từng thẻ |
| `ui/review/ReviewSessionViewModel.kt` | Lấy danh sách, chấm, ghi ở phạm vi app để rời màn vẫn lưu |
| `ui/review/ReviewWordPickerScreen.kt` | Chọn từ muốn ôn |
| `ui/review/ReviewWordPickerViewModel.kt` | Lọc, tìm, chọn từ |
| `data/repository/ReviewRepository.kt` | Lấy thẻ của một nhánh, ghi lịch ôn và XP |
| `data/repository/VocabRepository.kt` | Bộ từ và các từ tự chọn (`VocabPickStore`) |
| `data/local/ScheduleStore.kt` | Đọc, ghi lịch ôn (bảng `vocab_progress`) |
| `domain/ReviewPlan.kt` | Chọn và xếp thứ tự thẻ, câu lý do cần ôn |
| `domain/ForgettingCurve.kt` | Ước lượng độ nhớ |
| `domain/SpacedRepetition.kt` | Tính ngày ôn tiếp theo |

## Thao tác → hàm → kết quả

### Màn Ôn tập

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "Ôn ngay {n} thẻ" | `onStart(ReviewMode.SMART)` | Mở phiên "Ôn hôm nay". Không có thẻ đến hạn thì nút ghi "Chưa đến lúc ôn" và bị khoá |
| "Ôn {n} từ đã chọn" | `onStart(ReviewMode.PICKED)` | Mở phiên "Ôn từ bạn chọn" |
| "Chọn từ" / "Chọn thêm / bỏ bớt" | `onPick` | Mở màn Chọn từ |
| Thẻ "Học trên màn hình khoá" | `onLockScreen` | Mở Hồ sơ |
| Nút quay lại | `onBack` | Về Trang chủ |

### Màn Chọn từ muốn ôn

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Gõ ô "Tìm từ hoặc nghĩa" | `ReviewWordPickerViewModel.setQuery` | Hiện kết quả tìm, tối đa 50 từ |
| "Đã học (n)" / "Từ mới gợi ý" / "Đã chọn (n)" | `setTab` | Đổi danh sách, xoá ô tìm |
| "Đổi gợi ý" | `moreSuggestions` | Đổi 30 từ mới gợi ý |
| Chạm thẻ từ hoặc ô tick | `toggle` | Chọn hoặc bỏ chọn, lưu ngay. Đủ 50 từ thì báo không chọn thêm được |
| "Ôn {n} từ đã chọn" | `onStart` | Mở phiên "Ôn từ bạn chọn" |
| Nút quay lại | `onBack` | Về màn Ôn tập |

### Phiên ôn

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "🔊  Nghe" | `speak` | Đọc từ |
| "Hiện nghĩa" | `ReviewSessionViewModel.reveal` | Hiện nghĩa |
| "Chưa nhớ" / "Đã nhớ" | `ReviewSessionViewModel.answer` | Ghi lịch ôn và XP, sang thẻ sau |
| "Ôn tiếp" | `restart` | Lấy các thẻ đến hạn còn lại |
| "Ôn lại lượt nữa" | `restart` | Ôn lại các từ đã chọn |
| "Về Ôn tập", nút quay lại | `onBack` | Về màn Ôn tập |

Bấm thông báo nhắc ôn khi app chưa mở cũng vào thẳng phiên "Ôn hôm nay" (`MainActivity` truyền `startOnReview`).

## Cách xếp từ

`ReviewPlan` quyết định từ nào vào phiên và theo thứ tự nào.

| Nhánh | Lấy từ nào | Thứ tự |
|---|---|---|
| App gợi ý | Từ đã học và đã đến hạn, tối đa 20 thẻ mỗi phiên | Từ còn lần sai đứng trước, rồi độ nhớ thấp trước, bằng nhau thì sai gần đây hơn đứng trước |
| Từ bạn chọn | Mọi từ đã chọn | Từ đến hạn (xếp như trên), rồi từ mới, rồi từ còn nhớ theo thứ tự ngẫu nhiên |

Ở nhánh "Từ bạn chọn", từ bấm "Chưa nhớ" được gặp lại một lần nữa ở cuối phiên.

## Cách tính độ nhớ và ngày ôn

- Độ nhớ (`ForgettingCurve.retention`) = 0,6 mũ số lần sai chưa gỡ, nhân 0,8 mũ (số ngày từ lần trả lời gần nhất / khoảng ôn). Màn Ôn tập tô đỏ khi độ nhớ từ 80% trở xuống.
- Khoảng ôn dài dần 1, 3, 7, 14 ngày, sau đó là "Đã thuộc" và được nhắc lại sau 60 ngày.
- "Chưa nhớ" làm từ đến hạn ngay và tăng số lần sai (tối đa 5). Lần sai đầu hạ một mức, sai tiếp khi chưa gỡ thì về mức đầu.
- "Đã nhớ" đúng lúc thì gỡ một lần sai, hoặc lên một mức nếu không còn lần sai. Ôn quá sớm chỉ đẩy ngày ôn, chưa lên mức.
- Lần gặp lại trong cùng phiên dùng `SpacedRepetition.drill`: từ đã sai hôm nay mà giờ nhớ thì giữ nguyên lịch.
- XP chỉ có khi từ chưa có lịch, hoặc đã đến lúc ôn và hôm nay chưa sai (`SpacedRepetition.earnsXp`).

## Sơ đồ: mở màn Ôn tập

```mermaid
flowchart TD
    A["Màn Ôn tập"] -->|Ôn ngay| B["ReviewSessionScreen<br/>App gợi ý"]
    A -->|Ôn từ đã chọn| C["ReviewSessionScreen<br/>Từ bạn chọn"]
    A -->|Chọn từ| D["ReviewWordPickerScreen"]
    D -->|chạm từ| E[("vocab_picks")]
    D -->|Ôn từ đã chọn| C
    B --> F["ReviewRepository.queue"]
    C --> F
    F --> G["ReviewPlan<br/>chọn và xếp thứ tự"]
```

## Sơ đồ: chấm một thẻ

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as ReviewSessionScreen
    participant V as ReviewSessionViewModel
    participant R as ReviewRepository
    participant L as ScheduleStore
    participant P as ProgressStore
    U->>S: bấm Đã nhớ hoặc Chưa nhớ
    S->>V: answer(remembered)
    V-->>S: sang thẻ sau ngay
    V->>R: answer(thẻ, remembered)
    R->>L: answer (tính bằng SpacedRepetition)
    L->>L: ghi vocab_progress
    R->>P: record(xp) (khách thì bỏ qua)
    R-->>V: xp, lịch có đổi không
```

## Dữ liệu ở đâu

| Dữ liệu | Trên máy | Firestore (đã đăng nhập) |
|---|---|---|
| Mức, ngày ôn, đã thuộc | bảng `vocab_progress` | `users/{uid}/vocab` |
| Số lần sai, giờ sai, ngày lên mức | bảng `vocab_progress` | không gửi |
| Từ tự chọn | bảng `vocab_picks` | không gửi |
| XP theo ngày | bảng `day_xp` | `users/{uid}/days` |
| Streak, XP tổng và tuần | bảng `progress` | `users/{uid}` và `leaderboard/{tuần}/entries/{uid}` |

`UserSync` tự đẩy vài giây sau khi bảng đổi. Khách không được ghi XP hay streak, không đồng bộ, và lịch ôn bị xoá ở lần mở app sau (`AccountStorage.wipeGuestData`).
