# Luồng Bài học

Người học chọn một bài, chọn 3 đến 6 cụm, rồi luyện lần lượt: Nối cụm, Điền cụm, Ghép câu, Luyện nói và xem điểm.

## Code nằm ở đâu

Đường dẫn tính từ `app/src/main/java/com/example/studyheros/`.

| File | Việc |
|---|---|
| `ui/AppRoot.kt` | Mở từng màn, nối nút bấm với `LessonViewModel` |
| `ui/lesson/LessonViewModel.kt` | Giữ lượt đang học, lưu tiến độ, kết thúc lượt |
| `ui/questions/LessonPickerScreen.kt`, `LessonPickerViewModel.kt` | Chọn bài |
| `ui/chunks/LessonChunkPickerScreen.kt`, `LessonChunkPickerViewModel.kt` | Chọn cụm, hiện nhãn đã học |
| `ui/games/LessonMatchScreen.kt` | Nối cụm (xem [noi-cum.md](noi-cum.md)) |
| `ui/games/LessonFillBlankScreen.kt` | Điền cụm còn thiếu |
| `ui/games/LessonSentenceBuildScreen.kt` | Ghép câu |
| `ui/games/LessonScoreUi.kt` | Cửa sổ điểm sau mỗi trò |
| `ui/speaking/LessonSpeakingScreen.kt` | Luyện nói, nhận dạng giọng nói |
| `ui/speaking/AnswerRecorder.kt`, `RecordingViewModel.kt` | Ghi âm và nghe lại |
| `ui/result/LessonResultScreen.kt` | Bảng điểm cuối |
| `domain/LessonSession.kt`, `LessonRun.kt` | Một lượt đang dở và kết quả từng bài |
| `domain/LessonScore.kt`, `ChunkSelection.kt` | Cách tính điểm, giới hạn số cụm |
| `domain/FillBlankGame.kt`, `SentenceBuildGame.kt`, `SpeechScore.kt`, `Hints.kt` | Luật từng trò, chấm lời đọc, gợi ý |
| `domain/SessionRules.kt`, `FullPractice.kt` | Tính XP, biến bài tự tạo thành bài học |
| `data/local/SessionStore.kt`, `LessonSessionCodec.kt` | Lưu lượt đang dở |
| `data/local/SessionResultStore.kt` | Lưu lịch sử lượt đã học xong |

## Thao tác → hàm → kết quả

Các màn không gọi thẳng `LessonViewModel`. Màn báo ra ngoài (`onContinue`, `onFinish`...), `AppRoot` gọi hàm tương ứng.

### Chọn bài học

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Chip chủ đề | đổi `topicId` | Đổi danh sách bài |
| Thẻ bài học | đổi `selectedId` | Đánh dấu bài, chưa lưu gì |
| "Tiếp tục chọn cụm" | `openQuestion` | Lượt mới ở bước chọn cụm |
| Mũi tên quay lại | `onBack` | Về Trang chủ |

### Chọn cụm muốn học

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Thẻ cụm | `ChunkSelection.toggle` | Chọn hoặc bỏ chọn, tối đa 6 |
| Nút loa 🔊 | `speak` | Đọc câu ví dụ |
| "Bắt đầu luyện" (cần ít nhất 3 cụm) | `startGames` | Sang Nối cụm, kết quả bắt đầu trống |
| Mũi tên quay lại | `onBack` | Về Chọn bài học, hoặc về bài tự tạo |

### Nối cụm với nghĩa

Bảng thao tác và sơ đồ ở [noi-cum.md](noi-cum.md). Trong bài học, xong hoặc bỏ qua thì sang Điền cụm.

### Điền cụm còn thiếu

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Ô đáp án | `FillBlankState.pick`, `answered`, `saveProgress` | Đúng: ô xanh, đọc cụm. Sai: ô đỏ 0,5 giây |
| Nút loa 🔊 trên ô đúng | `speak` | Nghe lại cụm |
| "Câu tiếp theo" | `FillBlankState.next` | Sang câu kế |
| "💡 Gợi ý (n/3)" | `HintState.next`, `saveProgress` | Hiện gợi ý |
| "Bỏ qua ›" | `skip` | Sang Ghép câu, trò này không có điểm |
| "Tiếp tục" hoặc "Sang bài tiếp theo" | `finishGame` | Ghi điểm, sang Ghép câu |
| Mũi tên quay lại | `goTo` | Về Nối cụm |

### Ghép câu

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Ô từ | `SentenceBuildState.tap`, `answered`, `saveProgress` | Đúng: từ vào câu. Sai: ô đỏ 0,5 giây |
| Nút loa 🔊 (khi ghép xong) | `speak` | Đọc lại cả câu |
| "Câu tiếp theo" | `SentenceBuildState.next` | Sang câu kế |
| "💡 Gợi ý (n/3)" | `HintState.next`, `saveProgress` | Hiện gợi ý |
| "Bỏ qua ›" | `skip` | Sang Luyện nói, trò này không có điểm |
| "Tiếp tục" hoặc "Sang bài tiếp theo" | `finishGame` | Ghi điểm, sang Luyện nói |
| Mũi tên quay lại | `goTo` | Về Điền cụm |

Ở ba trò chơi, sai đủ 4 lỗi là trượt bài: cửa sổ điểm báo 0 điểm và chờ bấm nút. Riêng Ghép câu, 2 lần chạm sai mới tính 1 lỗi.

### Luyện nói

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Nút micro 🎙 | `askAndListen`, `Listener.listen` | Xin quyền nếu chưa có, ghi âm, nhận dạng, chấm điểm |
| Nút micro ■ | `Listener.stop` | Dừng và chấm phần đã nói |
| "▶ Nghe lại" / "■ Dừng" | `RecordingViewModel.play` / `stopPlaying` | Phát hoặc dừng bản ghi |
| Ô "Câu bạn đã đọc" | đổi `transcript` | Gõ hoặc sửa tay |
| "Câu tiếp theo" | `next`, `saveProgress` | Sang câu kế |
| "Xem kết quả" | `finish` | Chấm cả bài, lưu lượt học |
| "Bỏ qua ›" | `finish` | Bỏ cả bài nói, vẫn lưu lượt học |
| Mũi tên quay lại | `goTo` | Về Ghép câu |

Máy không có bộ nhận dạng giọng nói thì không có nút micro, người học gõ vào ô. Nghe lại cần Android 13 trở lên và bộ nhận dạng đọc được âm thanh app đưa.

### Kết quả bài học

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "Học bài khác" hoặc "Về bài học" | `onNextQuestion` | Về Chọn bài học, hoặc bài tự tạo |
| "Về trang chủ" | `onHome` | Về Trang chủ |

### Nút Back của máy

Nút Back của máy khác mũi tên trên màn. Ở bốn màn luyện (Nối cụm đến Luyện nói), Back về thẳng Trang chủ và lượt học vẫn giữ tiến độ. Mũi tên thì lùi một bước và làm lại bước đó từ đầu.

## Ôn luyện toàn diện của bài tự tạo

Chuỗi màn trên được dùng lại nguyên, chỉ khác nguồn cụm.

- Bấm "🎯  Ôn luyện toàn diện" ở màn danh sách từ. Bài cần ít nhất 3 từ có câu ví dụ dùng được (xem [flash-card.md](flash-card.md)).
- `LessonViewModel.openMine` đọc bài từ `MyLessonRepository`. `FullPractice` biến bài thành một `Question` có `questionId` riêng và mỗi từ thành một `Chunk`.
- Nhận ra bài tự tạo bằng `FullPractice.lessonId(questionId)`: khác null là bài tự tạo.
- Vào thẳng màn Chọn cụm, không qua Chọn bài học.
- Học xong: lịch ôn chỉ cập nhật cho từ đã trả lời, lịch sử không giữ lời đọc.
- Sửa hoặc xoá bài giữa chừng: `myLessonChanged` bỏ lượt dở nếu từ đã chọn không còn như cũ.

## Tắt app giữa bài

Mỗi thay đổi được ghi ngay vào bảng `lesson_session`. Lúc mở lại, `LessonViewModel` đọc lượt dở trước khi `AppRoot` vẽ màn.

- Đang ở trong bài lúc tắt: vào thẳng đúng bước, đúng câu.
- Đã rời bài ra Trang chủ: mở Trang chủ, có thẻ "Tiếp tục bài đang học".
- Câu hỏi, bài tự tạo hoặc cụm đã chọn không còn: bỏ lượt dở.
- Màn Chọn cụm không lưu các thẻ đang tick dở vào database.

## Sơ đồ: đường đi của một lượt

```mermaid
flowchart TD
    A["Chọn bài học"] -->|openQuestion| B["Chọn cụm"]
    T["Ôn luyện toàn diện"] -->|openMine| B
    B -->|startGames| C["Nối cụm"]
    C -->|finishGame hoặc skip| D["Điền cụm"]
    D -->|finishGame hoặc skip| E["Ghép câu"]
    E -->|finishGame hoặc skip| F["Luyện nói"]
    F -->|finish| G["Kết quả"]
```

## Sơ đồ: lưu trong khi làm bài

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as Màn trò chơi
    participant A as AppRoot
    participant V as LessonViewModel
    participant R as Room (lesson_session)
    U->>S: chạm đáp án
    S->>A: onAnswer, onProgress
    A->>V: answered, saveProgress
    V->>R: SessionStore.save
    U->>S: bấm nút trong cửa sổ điểm
    S->>A: onFinish
    A->>V: finishGame
    V->>R: SessionStore.save (bước kế)
```

## Sơ đồ: kết thúc lượt học

```mermaid
flowchart TD
    A["Xem kết quả hoặc Bỏ qua ›"] --> B["LessonViewModel.finish"]
    B --> C["ScheduleStore<br/>vocab_progress"]
    B --> D["SessionResultStore<br/>session_results"]
    B --> E["ProgressStore<br/>progress, day_xp"]
    B --> F["SessionStore.clear<br/>xoá lesson_session"]
    C --> G["UserSync<br/>đẩy lên Firestore"]
    D --> G
    E --> G
    B --> H["Màn Kết quả"]
```

## Dữ liệu ở đâu

Chỉ ở trên máy:

- Lượt đang dở (`lesson_session`), gồm cả tiến độ trong bài.
- Số lần sai của từng từ trong lịch ôn.
- Tệp ghi âm: tệp tạm trong bộ nhớ đệm, bị xoá khi sang câu mới hoặc rời màn.

Lên Firestore khi đã đăng nhập (`data/sync/UserSync.kt`):

| Bảng Room | Trên Firestore |
|---|---|
| `session_results` | `users/{uid}/results` (bài chủ đề có kèm lời đọc, bài tự tạo thì để trống) |
| `vocab_progress` | `users/{uid}/vocab` (mức, ngày ôn, đã thuộc; gồm cả id từ của bài tự tạo) |
| `day_xp` | `users/{uid}/days` |
| `progress` | `users/{uid}` và `leaderboard/{tuần}/entries/{uid}` |

Bài tự tạo không có bảng Room: app đọc và ghi thẳng `users/{uid}/lessons` (`MyLessonRepository`).

Khách (chưa đăng nhập) không được lưu lịch sử, XP và streak. Lịch ôn vẫn ghi trên máy.
