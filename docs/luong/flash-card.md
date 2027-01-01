# Luồng Flash card

Người học chọn một bộ từ (bài trong chủ đề hoặc bài tự tạo), bỏ tick từ không muốn học, rồi luyện bằng Nối từ, Gõ chữ, Lật thẻ hoặc Ôn luyện toàn diện.

## Code nằm ở đâu

Đường dẫn tính từ `app/src/main/java/com/example/studyheros/`.

| File | Việc |
|---|---|
| `ui/AppRoot.kt` | Chuyển giữa các màn, giữ danh sách từ bị bỏ tick |
| `ui/vocab/FlashCardHomeScreen.kt` | Màn Flash card, biểu đồ "Mức ghi nhớ" và bảng từ của từng mức |
| `ui/vocab/FlashCardTopicsScreen.kt` | Ôn theo chủ đề: danh sách chủ đề |
| `ui/vocab/FlashCardLessonsScreen.kt` | Các bài của một chủ đề |
| `ui/vocab/MyLessonsScreen.kt` | Bài học của bạn: danh sách bài tự tạo |
| `ui/vocab/FlashCardWordListScreen.kt` | Màn bộ từ: bảng từ của một bài và các cách luyện |
| `ui/vocab/DeckList.kt` | Danh sách thẻ kèm tiến độ, ba màn danh sách ở trên dùng chung |
| `ui/vocab/FlashCardViewModel.kt` | Lấy từ cho các màn và ghi lịch ôn |
| `ui/vocab/FlashCardFlipScreen.kt` | Lật thẻ |
| `ui/vocab/FlashCardTypingScreen.kt` | Gõ chữ |
| `ui/vocab/FlashCardMatchScreen.kt` | Nối từ (dùng lại `LessonMatchScreen`) |
| `ui/vocab/FullPracticeDialog.kt` | Hộp thoại và ViewModel chuẩn bị câu cho Ôn luyện toàn diện |
| `ui/vocab/MyLessonEditScreen.kt`, `MyLessonEditViewModel.kt` | Thêm, sửa bài tự tạo |
| `ui/vocab/PhraseHinter.kt`, `ExampleAsker.kt`, `PhraseSuggestions.kt` | Điều phối và hiển thị gợi ý Gemini |
| `ui/common/AiConsent.kt` | Hộp thoại xin đồng ý gửi chữ cho Google |
| `data/repository/VocabRepository.kt` | Gộp cụm chủ đề và từ tự tạo |
| `data/repository/PhraseRepository.kt`, `data/remote/GeminiApi.kt` | Hỏi Gemini: bộ nhớ đệm, đồng ý, hạn mức, gửi |
| `data/repository/MyLessonRepository.kt`, `data/remote/MyLessonDocs.kt` | Đọc, lưu bài tự tạo trên Firestore (khách thì giữ trong bộ nhớ) |
| `data/local/ScheduleStore.kt`, `AiStore.kt` | Lưu lịch ôn, đồng ý và số lượt của khách |
| `data/remote/CloudAiUsage.kt` | Đếm lượt hỏi của tài khoản trên Firestore |
| `domain/` | `FlashDeck` (bộ từ, kiểm tra form), `MyLessons` (luật cho danh sách bài tự tạo), `WordPick`, `ReviewPlan.byLevel` (chia từ theo mức nhớ), `FlashRun`, `TypingGame`, `FullPractice`, `Vocab`, `PhraseSuggest`, `ExampleSuggest`, `PhraseCache`, `Gemini`, `AiUsage` |

## Thao tác → hàm → kết quả

### Màn Flash card

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "Ôn theo chủ đề" | `m.onClick` | Sang danh sách chủ đề |
| "Bài học của bạn" | `m.onClick` | Sang danh sách bài tự tạo |
| Một cột của biểu đồ "Mức ghi nhớ" | `openLevel` | Mở bảng các từ đang ở mức đó kèm nghĩa và ngày ôn, từ đến hạn sớm ở trên |
| Vuốt bảng xuống, chạm ra ngoài, Back | `openLevel = null` | Đóng bảng |
| Mũi tên quay lại | `onBack` | Về Trang chủ |

Hai thẻ chỉ bấm được khi đã đếm được ít nhất một từ. Cột không có từ nào thì không bấm được; từ chưa học không thuộc mức nào nên không có trong biểu đồ.

### Ôn theo chủ đề và danh sách bài của chủ đề

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Thẻ chủ đề | `onOpen(topicId)` | Sang danh sách bài |
| Thẻ bài | `onOpen(deck)` | Sang màn bộ từ |
| Mũi tên quay lại | `onBack` | Lùi một màn |

### Bài học của bạn

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Thẻ một bài | `onOpen(deck)` | Sang màn bộ từ |
| "＋  Thêm bài học" | `onAdd` | Sang màn Thêm bài học |
| Mũi tên quay lại | `onBack` | Về màn Flash card |

Danh sách tự cập nhật khi máy khác sửa bài. Mất mạng mà máy chưa có bài nào thì báo chưa tải được, không báo là chưa có bài.

### Màn bộ từ

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Một dòng từ (ô tick) | `WordPick.toggle`, `onSkip` | Bỏ hoặc tick lại, phải giữ ít nhất 3 từ |
| "Chọn tất cả" | `onSkip` | Tick lại mọi từ |
| "Nối từ" / "🔗  Nối từ" | `onMode(MATCH)` | Sang Nối từ |
| "Gõ chữ" / "⌨️  Gõ chữ" | `onMode(TYPING)` | Sang Gõ chữ |
| "Lật thẻ" / "🃏  Lật thẻ" | `onMode(FLIP)` | Sang Lật thẻ |
| "🎯  Ôn luyện toàn diện" (bài tự tạo) | `onPractice` hoặc mở `FullPracticeDialog` | Vào chuỗi trò chơi, hoặc hỏi viết câu còn thiếu |
| "Sửa bài" | `onEdit` | Sang màn Sửa bài học |
| "Xoá bài" | `confirmDelete = true` | Hỏi "Xoá bài học?" |
| "Xoá" (hộp thoại) | `vm.deleteLesson`, `onDeleted`, `onBack` | Xoá bài, bỏ lượt ôn dở của bài |
| "Hủy", chạm ra ngoài | `confirmDelete = false` | Đóng hộp thoại |
| Mũi tên quay lại | `onBack` | Về danh sách bài |

### Hộp thoại Ôn luyện toàn diện

| Thao tác | Hàm | Kết quả |
|---|---|---|
| "Sửa bài để thêm từ" | `onEdit` | Sang màn sửa bài |
| "✨ Để Gemini viết câu", "Thử lại" | `FullPracticeViewModel.write` | Viết câu cho từ còn thiếu |
| "Đồng ý" / "Để sau" | `write` / `reset` | Hỏi tiếp, hoặc không gửi |
| "Luyện với n từ đã có câu" | `onStart` | Vào chuỗi trò chơi |
| "Sửa bài để tự viết câu" | `onEdit` | Sang màn sửa bài |
| "Đóng", Back, chạm ra ngoài | `onDismiss` | Đóng, huỷ lượt đang viết |

Viết xong mà bài đã đủ từ có câu thì app vào luyện luôn.

### Thêm bài học / Sửa bài học

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "Tên bài học *" | `setTitle` | Đổi bản nháp |
| "Tiếng Anh" | `setWord` | Đổi từ, có thể gợi ý cụm |
| "✨ Gợi ý cụm", "Thử lại" | `askHint` | Hỏi Gemini |
| Bấm một cụm gợi ý | `pick` | Điền từ, nghĩa, câu, nghĩa câu |
| "Nghĩa tiếng Việt", "Câu ví dụ", "Nghĩa của câu" | `setRow` | Đổi bản nháp |
| "✨ Gợi ý câu", "Thử lại" | `suggestExample` | Gemini viết câu cho dòng đó |
| "Đồng ý" / "Để sau" | hỏi tiếp / `declineHint`, `declineExample` | Gửi, hoặc không gửi |
| "Xoá" | `removeRow` | Bỏ dòng khỏi bản nháp |
| "＋  Thêm từ" | `addRow` | Thêm dòng, tối đa 50 |
| "Lưu bài học" | `save`, `onSaved` | Ghi database, sang màn bộ từ. Còn lỗi thì cuộn tới chỗ lỗi |
| Mũi tên quay lại, Back | `leave` | Có thay đổi thì hỏi "Bỏ thay đổi?" |
| "Bỏ thay đổi" / "Ở lại" | `onBack` / đóng | Rời màn không lưu, hoặc sửa tiếp |

### Lật thẻ

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Chạm thẻ, "Lật thẻ" | đổi `flipped` | Lật qua lại, chưa lưu gì |
| "🔊  Nghe" | `speak` | Đọc từ |
| Vuốt ngang | pager | Đổi thẻ, không chấm |
| "Đã nhớ" / "Chưa nhớ" | `vm.review`, `FlashRun.grade` | Ghi lịch ôn. "Chưa nhớ" thì xếp lại cuối phiên |
| "Thẻ tiếp theo" | `next` | Sang thẻ sau |
| "Xong", mũi tên quay lại | `onBack` | Về màn bộ từ |

### Gõ chữ

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Gõ vào ô, phím Done | `input`, `check` | Done chấm như "Kiểm tra" |
| "Kiểm tra" | `check`, `finish` | Chấm và ghi lịch ôn ngay |
| "Hiện đáp án" | `reveal`, `finish` | Tính là quên |
| "💡 Gợi ý (n/3)" | `hints.next` | Đúng nhờ gợi ý chỉ là chưa chắc |
| "Từ tiếp theo", "Hoàn thành" | `next` | Sang từ sau. Gõ sai thì sau 2 giây tự sang |
| "Xong", mũi tên quay lại | `onBack` | Về màn bộ từ |

### Nối từ

Thao tác chạm ô giống trò Nối cụm, xem [noi-cum.md](noi-cum.md). Mỗi vòng tối đa 5 cặp.

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Nối sai | `onAnswer`, `vm.review` | Ghi QUÊN ngay |
| "Tiếp tục" | `onFinish`, `vm.review` | Ghi CHƯA CHẮC (có gợi ý) hoặc NHỚ, sang vòng sau |
| "Xong", mũi tên quay lại | `onBack` | Về màn bộ từ |

## Sơ đồ: đi tới bộ từ

```mermaid
flowchart TD
    A[Flash card] --> B[Ôn theo chủ đề]
    A --> C[Bài học của bạn]
    B --> D[Danh sách bài]
    C --> E[Thêm hoặc sửa bài]
    D --> F[Bộ từ, bỏ tick]
    C --> F
    E --> F
    F --> G[Nối từ]
    F --> H[Gõ chữ]
    F --> I[Lật thẻ]
    F --> J[Ôn luyện toàn diện]
```

## Sơ đồ: luyện và ghi lịch ôn

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as Màn luyện
    participant V as FlashCardViewModel
    participant R as Room
    participant F as Firestore
    S->>V: session hoặc rounds (deck, từ bỏ tick)
    V-->>S: các từ đã xáo
    U->>S: nối, gõ hoặc chấm thẻ
    S->>V: review(từ, kết quả)
    V->>R: ScheduleStore.answer (vocab_progress)
    V->>R: ProgressStore.record (streak)
    R->>F: UserSync (nếu đã đăng nhập)
```

Ba cách luyện này là "luyện" (`drill = true`): từ đã sai trong ngày vẫn ở lại Ôn tập. Chúng không cộng XP, chỉ giữ streak. Khách không có streak.

## Sơ đồ: Ôn luyện toàn diện

```mermaid
flowchart TD
    A["Bấm Ôn luyện toàn diện"] --> B{"Đủ từ và từ nào cũng có câu?"}
    B -->|chưa| C[FullPracticeDialog]
    C -->|viết câu| D[Gemini, lưu vào bài trên Firestore]
    D --> C
    B -->|rồi| E[LessonViewModel.openMine]
    C -->|luyện với từ đã có câu| E
    E --> F[Chọn cụm và bốn trò chơi của bài học]
    F --> G[LessonViewModel.finish]
    G --> H[(vocab_progress, XP, lịch sử lượt học)]
```

## Sơ đồ: thêm bài

```mermaid
flowchart TD
    A[Gõ tên và các từ] --> B[Bản nháp trong MyLessonEditViewModel]
    B --> C["Bấm Lưu bài học"]
    C --> D{"MyLessonForm.validate"}
    D -->|có lỗi| E[Tô đỏ, cuộn tới lỗi]
    D -->|hợp lệ| F[MyLessonRepository.save]
    F -->|đã đăng nhập| G[("Firestore users/{uid}/lessons")]
    F -->|khách| H[Bộ nhớ, mất khi mở lại app]
```

## Gợi ý bằng Gemini

Màn Thêm bài học, Sửa bài học và hộp thoại Ôn luyện toàn diện có thể nhờ Gemini gợi ý cụm và viết câu ví dụ. Luồng này có tài liệu riêng kèm sơ đồ: [goi-y-gemini.md](goi-y-gemini.md).

## Dữ liệu nằm ở đâu

**Chỉ ở trên máy** (app không đồng bộ):

- Bài tự tạo của khách: trong bộ nhớ, mất khi mở lại app.
- Từ tự chọn để ôn (`vocab_picks`).
- Gợi ý cụm đã lưu (`phrases.json` trong bộ nhớ đệm), lựa chọn đồng ý và số lượt trong ngày (`ai_suggest`).
- Trong lịch ôn: số lần sai (`lapses`), lúc sai và ngày lên mức.
- Lượt Ôn luyện toàn diện đang dở (`lesson_session`). Từ bị bỏ tick chỉ giữ trong trạng thái của app.

Cơ chế sao lưu của Android (không phải `UserSync`) vẫn có thể chép database lên tài khoản Google của máy.

**Lên Firestore** (khi đã đăng nhập):

- Bài tự tạo: `users/{uid}/lessons`, mỗi bài một tài liệu gồm tên, các từ kèm nghĩa và câu. Chỉ chủ tài khoản đọc được. Firestore giữ một bản đệm trên máy nên mất mạng vẫn học và sửa được (xem [dong-bo.md](dong-bo.md)).
- Lịch ôn từng từ theo id số: mức, ngày ôn, đã thuộc. Gồm cả từ tự tạo; chữ của từ nằm ở bài tự tạo.
- Streak, XP theo ngày, điểm tuần trên bảng xếp hạng.
- Lịch sử lượt Ôn luyện toàn diện: id bài, id từ, điểm, XP. Bản ghi giọng nói dạng chữ để trống.

**Gửi cho Gemini** (chỉ sau khi đồng ý):

- Gợi ý cụm: từ đang gõ ở ô Tiếng Anh.
- Viết câu: từ và nghĩa của các dòng cần câu.
- Không gửi tên bài học hay thông tin tài khoản trong nội dung hỏi.
