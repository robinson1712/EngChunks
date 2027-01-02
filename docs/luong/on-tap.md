# Luồng Ôn tập

Người học ôn các từ sắp quên (App gợi ý) hoặc các từ tự chọn (Từ bạn chọn) bằng một trong bốn cách: Ôn tập toàn diện, Nối từ, Gõ chữ, Lật thẻ. Cách nào cũng dùng chung một luật tính ngày ôn và độ nhớ với Bài học và Flash card.

## Code nằm ở đâu

Đường dẫn tính từ `app/src/main/java/com/example/studyheros/`.

| File | Việc |
|---|---|
| `ui/review/ReviewHomeScreen.kt` | Màn Ôn tập: hai nhánh và lối sang cài đặt màn hình khoá |
| `ui/review/ReviewHomeViewModel.kt` | Số thẻ đến hạn, vài từ hiện sẵn, số từ đã chọn |
| `ui/review/ReviewDueListScreen.kt` | Màn Từ cần ôn: mọi từ đến hạn, bỏ tick từ chưa muốn ôn (dùng chung `ReviewHomeViewModel`) |
| `ui/review/WordPickCard.kt` | Thẻ từ có ô tick, dùng ở màn Từ cần ôn và Chọn từ |
| `ui/review/ReviewStyleButtons.kt` | Bốn nút cách ôn của một nhánh và hộp thoại "Chọn cách ôn" |
| `ui/review/ReviewGameScreen.kt` | Lượt ôn bằng trò chơi (toàn diện, Nối từ, Gõ chữ) và bảng tổng kết |
| `ui/review/ReviewGameViewModel.kt` | Chọn từ của lượt, giữ tiến độ, ghi lịch ôn |
| `ui/games/`, `ui/speaking/LessonSpeakingScreen.kt` | Các màn trò chơi, dùng chung với Bài học và Flash card |
| `ui/review/ReviewSessionScreen.kt` | Phiên lật thẻ |
| `ui/review/ReviewSessionViewModel.kt` | Lấy danh sách, chấm, ghi ở phạm vi app để rời màn vẫn lưu |
| `ui/review/ReviewWordPickerScreen.kt` | Chọn từ muốn ôn |
| `ui/review/ReviewWordPickerViewModel.kt` | Lọc, tìm, chọn từ |
| `data/repository/ReviewRepository.kt` | Lấy thẻ của một nhánh, ghi lịch ôn và XP |
| `data/repository/VocabRepository.kt` | Bộ từ và các từ tự chọn (`VocabPickStore`) |
| `data/local/ScheduleStore.kt` | Đọc, ghi lịch ôn (bảng `vocab_progress`) |
| `domain/ReviewPlan.kt` | Chọn và xếp thứ tự thẻ, câu lý do cần ôn |
| `domain/DuePick.kt` | Từ nào đang được tick ở màn Từ cần ôn |
| `domain/ReviewGames.kt` | Chọn từ cho một lượt, xếp các trò, thêm từ đệm (`ReviewGames`); lúc nào thì ghi lịch (`ReviewRound`) |
| `domain/ForgettingCurve.kt` | Ước lượng độ nhớ |
| `domain/SpacedRepetition.kt` | Tính ngày ôn tiếp theo |

## Thao tác → hàm → kết quả

### Màn Ôn tập

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "Ôn tập toàn diện" | `onStart(nhánh, ReviewStyle.FULL)` | Mở lượt ôn 5 từ qua các trò |
| "Nối từ" / "Gõ chữ" | `onStart(nhánh, MATCH hoặc TYPING)` | Mở lượt ôn tối đa 20 từ của một trò |
| "Lật thẻ" | `onStart(nhánh, ReviewStyle.FLIP)` | Mở phiên lật thẻ |
| "Xem và chọn từ ({k}/{n})" | `onList` | Mở màn Từ cần ôn. Chỉ hiện khi có từ đến hạn |
| "Chưa đến lúc ôn" | không | Nút bị khoá, hiện khi App gợi ý không có từ đến hạn |
| "Chưa chọn từ nào để ôn" | không | Nút bị khoá, hiện khi mọi từ đến hạn đều bị bỏ tick |
| "Chọn từ" / "Chọn thêm / bỏ bớt" | `onPick` | Mở màn Chọn từ |
| Thẻ "Học trên màn hình khoá" | `onLockScreen` | Mở Hồ sơ |

### Màn Từ cần ôn

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Chạm thẻ từ hoặc ô tick | `DuePick.toggle` | Bỏ tick hoặc tick lại từ |
| "Chọn tất cả" / "Bỏ chọn tất cả" | `DuePick.toggleAll` | Tick hết hoặc bỏ hết |
| "Ôn {k} từ đã chọn" | `ReviewStyleDialog` | Mở hộp thoại "Chọn cách ôn", chọn xong thì vào lượt ôn |
| Nút quay lại, "Về Ôn tập" | `onBack` | Về màn Ôn tập |

Từ bị bỏ tick do `AppRoot` giữ (`dueSkipped`), áp cho cả bốn cách ôn của App gợi ý qua `ReviewRepository.queue`. Không ghi database: lịch ôn của từ đó giữ nguyên, tắt hẳn app thì mọi từ được tick lại.

### Màn Chọn từ muốn ôn

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Gõ ô "Tìm từ hoặc nghĩa" | `ReviewWordPickerViewModel.setQuery` | Hiện kết quả tìm, tối đa 50 từ |
| "Đã học (n)" / "Từ mới gợi ý" / "Đã chọn (n)" | `setTab` | Đổi danh sách, xoá ô tìm |
| "Đổi gợi ý" | `moreSuggestions` | Đổi 30 từ mới gợi ý |
| Chạm thẻ từ hoặc ô tick | `toggle` | Chọn hoặc bỏ chọn, lưu ngay. Đủ 50 từ thì báo không chọn thêm được |
| "Ôn {n} từ đã chọn" | `ReviewStyleDialog` | Mở hộp thoại "Chọn cách ôn" |
| Một cách ôn trong hộp thoại | `onStart(ReviewStyle)` | Mở lượt ôn các từ đã chọn |
| Nút quay lại | `onBack` | Về màn Ôn tập |

### Lượt ôn bằng trò chơi

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Trả lời trong một trò | `ReviewGameViewModel.answered` | Nhận kết quả từng từ, ghi lịch ngay nếu đến lúc ghi |
| Xong hoặc "Bỏ qua" một trò | `finishStage` | Ghi các từ không còn được hỏi ở trò sau, sang trò kế tiếp |
| Mũi tên hoặc nút Back | `onBack` | Về màn Ôn tập. Còn từ đã trả lời mà chưa ghi lịch thì hỏi "Dừng lượt ôn này?" trước |
| "Ôn tiếp" / "Ôn lại lượt nữa" | `restart` | Lượt mới cùng cách ôn |
| "Về Ôn tập" | `onBack` | Về màn Ôn tập |

### Phiên lật thẻ

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "Nghe" | `speak` | Đọc từ |
| "Hiện nghĩa" | `ReviewSessionViewModel.reveal` | Hiện nghĩa |
| "Chưa nhớ" / "Đã nhớ" | `ReviewSessionViewModel.answer` | Ghi lịch ôn và XP, sang thẻ sau |
| "Ôn tiếp" | `restart` | Lấy các thẻ đến hạn còn lại |
| "Ôn lại lượt nữa" | `restart` | Ôn lại các từ đã chọn |
| "Về Ôn tập", nút quay lại | `onBack` | Về màn Ôn tập |

### Mở từ thông báo

Bấm thông báo nhắc ôn hoặc thông báo từ vựng thì tới màn Ôn tập, dù app chưa chạy, đang ở nền hay đang mở màn khác.

1. Thông báo mang intent của `OpenApp.review`. `MainActivity` nhận ở `onCreate` (app chưa chạy) hoặc `onNewIntent` (đang chạy) rồi bật `reviewAsked`.
2. `AppRoot` nhận qua `ReviewRequest` (`ui/common/ReviewRequest.kt`), đổi sang màn Ôn tập rồi tắt `reviewAsked`. Mỗi lần bấm chỉ dùng một lần: xoay màn hình, mở lại từ danh sách gần đây hay đổi tài khoản không đưa về Ôn tập nữa.
3. Màn đang mở có việc chưa lưu (`UnsavedWork`: thêm/sửa bài học, sửa câu hỏi của admin, ôn toàn diện còn từ chưa ghi) thì hỏi "Sang Ôn tập?" trước. Chọn "Ở lại" thì bỏ yêu cầu.
4. Chưa đăng nhập thì `reviewAsked` chờ tới khi vào app.

Màn mới nào hỏi lại khi bấm Back thì cũng phải đặt `UnsavedWork` với cùng điều kiện.

## Các trò trong một lượt

- Ôn tập toàn diện đi Nối từ → Điền cụm → Gõ chữ → Ghép câu → Luyện nói, đầu màn ghi "Bước i/n". Nối từ, Điền cụm, Ghép câu theo luật Bài học: sai 4 lần thì trượt trò đó, có cửa sổ điểm, bỏ qua được.
- Từ không có câu ví dụ dùng được (`FullPractice.fits`) chỉ được hỏi ở Nối từ và Gõ chữ. Không từ nào có câu thì lượt chỉ còn hai trò này.
- Nối từ cần ít nhất 3 cặp, Điền cụm cần ít nhất 4 đáp án. Thiếu thì thêm từ đệm, lấy từ đã học trước. Từ đệm không được chấm và không hiện ở tổng kết.
- Hai từ viết giống nhau không nằm chung một lượt; từ xếp sau để lại cho lượt kế tiếp.

## Cách xếp từ

`ReviewPlan` quyết định từ nào vào phiên và theo thứ tự nào.

| Nhánh | Lấy từ nào | Thứ tự |
|---|---|---|
| App gợi ý | Từ đã học, đã đến hạn và đang được tick, tối đa 20 từ mỗi lượt (toàn diện: 5) | Từ còn lần sai đứng trước, rồi độ nhớ thấp trước, bằng nhau thì sai gần đây hơn đứng trước |
| Từ bạn chọn | Mọi từ đã chọn (toàn diện 5 từ, Nối từ và Gõ chữ 20 từ mỗi lượt) | Từ đến hạn (xếp như trên), rồi từ mới, rồi từ còn nhớ theo thứ tự ngẫu nhiên |

Khi lật thẻ ở nhánh "Từ bạn chọn", từ bấm "Chưa nhớ" được gặp lại một lần nữa ở cuối phiên.

## Cách tính độ nhớ và ngày ôn

- Độ nhớ (`ForgettingCurve.retention`) = 0,6 mũ số lần sai chưa gỡ, nhân 0,8 mũ (số ngày từ lần trả lời gần nhất / khoảng ôn). Màn Ôn tập tô đỏ khi độ nhớ từ 80% trở xuống.
- Khoảng ôn dài dần 1, 3, 7, 14 ngày, sau đó là "Đã thuộc" và được nhắc lại sau 60 ngày.
- "Chưa nhớ" làm từ đến hạn ngay và tăng số lần sai (tối đa 5). Lần sai đầu hạ một mức, sai tiếp khi chưa gỡ thì về mức đầu.
- "Đã nhớ" đúng lúc thì gỡ một lần sai, hoặc lên một mức nếu không còn lần sai. Ôn quá sớm chỉ đẩy ngày ôn, chưa lên mức.
- Lần gặp lại trong cùng phiên dùng `SpacedRepetition.drill`: từ đã sai hôm nay mà giờ nhớ thì giữ nguyên lịch.
- Trò chơi có thêm mức "chưa chắc": đúng nhưng đã dùng gợi ý.
- Ôn tập toàn diện ghi mỗi từ một lần, theo kết quả xấu nhất qua các trò: sai thì ghi ngay, nhớ và chưa chắc thì đợi hết trò chấm cuối cùng có từ đó. Nối từ riêng ghi mỗi lần sai như Flash card, Gõ chữ riêng ghi ngay khi trả lời. Luyện nói không ảnh hưởng tới lịch.
- Trong một lượt, lần ghi đầu của mỗi từ là ôn thật (`practice`), các lần sau là luyện (`drill`).
- XP chỉ có khi từ chưa có lịch, hoặc đã đến lúc ôn và hôm nay chưa sai (`SpacedRepetition.earnsXp`).

## Sơ đồ: mở màn Ôn tập

```mermaid
flowchart TD
    A["Màn Ôn tập"] -->|Toàn diện, Nối từ, Gõ chữ| B["ReviewGameScreen"]
    A -->|Lật thẻ| C["ReviewSessionScreen"]
    A -->|Xem và chọn từ| L["ReviewDueListScreen<br/>bỏ tick từ chưa muốn ôn"]
    L -->|Ôn từ đã chọn| H
    A -->|Chọn từ| D["ReviewWordPickerScreen"]
    D -->|chạm từ| E[("vocab_picks")]
    D -->|Ôn từ đã chọn| H["ReviewStyleDialog<br/>Chọn cách ôn"]
    H --> B
    H --> C
    B --> F["ReviewRepository.queue"]
    C --> F
    F --> G["ReviewPlan<br/>chọn và xếp thứ tự"]
    B --> K["ReviewGames<br/>chia lượt, xếp trò"]
```

## Sơ đồ: trả lời một từ trong trò chơi

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as ReviewGameScreen
    participant V as ReviewGameViewModel
    participant D as ReviewRound
    participant R as ReviewRepository
    U->>S: trả lời một từ
    S->>V: answered(màn, từ, nhớ / chưa chắc / sai)
    V->>D: answered
    D-->>V: kết quả mới, các lần ghi
    U->>S: xong hoặc bỏ qua trò
    S->>V: finishStage(màn)
    V->>D: finishStage
    D-->>V: trò kế tiếp, các lần ghi
    V->>R: answer(từ, kết quả, luyện hay ôn thật), lần lượt
    R-->>V: xp, lịch mới
    V-->>S: tổng kết: kết quả, độ nhớ, ngày ôn tới
```

## Sơ đồ: chấm một thẻ khi lật thẻ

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
