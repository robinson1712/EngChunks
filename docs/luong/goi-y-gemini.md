# Luồng Gợi ý từ bằng Gemini

Khi thêm bài học tự tạo, người học gõ một từ (ví dụ "dog"), app hỏi Gemini và đưa ra các cụm chứa từ đó ("hot dog", "walk the dog") kèm nghĩa và câu ví dụ, bấm một cụm là điền sẵn vào form.

Admin soạn bài học chung cũng dùng được các gợi ý này, thêm một nút soạn cả bài (Sơ đồ 8).

Gemini được dùng cho ba việc:

| Việc | Ở đâu | Gửi đi | Nhận về |
|---|---|---|---|
| Gợi ý cụm | Ô "Tiếng Anh" ở Bài học của bạn; ô "Cụm từ" ở form bài học của admin | Từ đang gõ | Tối đa 10 cụm, mỗi cụm có nghĩa, câu ví dụ, nghĩa câu |
| Viết câu ví dụ | Nút "✨ Gợi ý câu" ở từng từ (cả hai form); nút "✨ Để Gemini viết câu" ở hộp thoại Ôn luyện toàn diện | Từ và nghĩa | Một câu ví dụ và nghĩa câu cho mỗi từ |
| Soạn cả bài | Nút "✨ Gợi ý tên bài và cụm từ" ở form bài học của admin | Tên chủ đề, tên bài, tên các bài và các cụm đã có của chủ đề | Tên bài và khoảng 14 cụm kèm nghĩa, câu ví dụ, nghĩa câu |

## Code nằm ở đâu

| File | Việc |
|---|---|
| `ui/vocab/MyLessonEditScreen.kt` | Ô nhập và chỗ hiện gợi ý |
| `ui/vocab/PhraseSuggestions.kt` | Vẽ nút hỏi, danh sách cụm, câu báo lỗi; `PhraseHint` là các trạng thái |
| `ui/vocab/MyLessonEditViewModel.kt` | Nhận chữ đang gõ, điền cụm được chọn vào bản nháp |
| `ui/vocab/PhraseHinter.kt` | Quyết định khi nào hỏi: chờ ngừng gõ, huỷ lượt cũ |
| `ui/vocab/ExampleAsker.kt` | Hỏi câu ví dụ cho một từ, hoặc cho nhiều từ theo nhóm |
| `ui/admin/AdminLessonEditScreen.kt`, `AdminLessonEditViewModel.kt` | Form bài học của admin: ba chỗ nhờ gợi ý, điền vào bản nháp |
| `ui/admin/LessonAsker.kt` | Hỏi gợi ý cả bài, mỗi lúc một lượt |
| `ui/vocab/FullPracticeDialog.kt` | Nhờ viết câu cho các từ còn thiếu |
| `ui/common/AiConsent.kt` | Hộp thoại "Gửi chữ cho Google?" |
| `data/repository/PhraseRepository.kt` | Cửa duy nhất để hỏi Gemini: xem gợi ý đã lưu, kiểm tra điều kiện, rồi mới gửi |
| `data/remote/GeminiApi.kt` | Gọi Gemini qua Firebase AI Logic |
| `data/local/AiStore.kt` | Nhớ đã đồng ý chưa và số lượt khách đã hỏi hôm nay |
| `data/remote/CloudAiUsage.kt` | Số lượt đã hỏi hôm nay của tài khoản, trên Firestore |
| `domain/PhraseSuggest.kt` | Câu lệnh gửi cho Gemini và cách lọc cụm |
| `domain/ExampleSuggest.kt` | Câu lệnh viết câu và cách lọc câu |
| `domain/LessonSuggest.kt` | Câu lệnh soạn cả bài, cách lọc và cách điền vào form |
| `domain/PhraseCache.kt` | Các gợi ý đã lưu, tối đa 200 từ đã hỏi |
| `domain/AiUsage.kt` | Đếm 30 lượt mỗi ngày |
| `domain/Gemini.kt` | Đổi lỗi máy chủ thành loại lỗi app hiểu |

## Thao tác → hàm → kết quả

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Gõ ô "Tiếng Anh" | `setWord` → `PhraseHinter.typed` | Có gợi ý đã lưu thì hiện ngay. Đã đồng ý thì ngừng gõ 1 giây sẽ tự hỏi. Chưa đồng ý thì hiện nút "✨ Gợi ý cụm" |
| "✨ Gợi ý cụm" | `askHint` → `PhraseHinter.ask` | Hỏi ngay, không chờ |
| "Đồng ý" ở hộp thoại | `AiConsentViewModel.set(true)`, rồi hỏi lại | Lưu lựa chọn và chạy tiếp việc vừa bấm |
| "Để sau" ở hộp thoại | `declineHint` hoặc `declineExample` | Không gửi gì |
| Bấm một cụm gợi ý | `MyLessonEditViewModel.pick` | Điền từ, nghĩa, câu ví dụ, nghĩa câu |
| "Thử lại" | `askHint` hoặc `suggestExample` | Hỏi lại |
| "✨ Gợi ý câu" | `suggestExample` → `ExampleAsker.ask` | Viết câu cho đúng dòng đó |
| "✨ Để Gemini viết câu" | `FullPracticeViewModel.write` → `writeExamples` | Viết câu cho mọi từ còn thiếu và lưu luôn |
| Tắt "Gợi ý bằng Gemini" ở Hồ sơ | `AiConsentViewModel.set(false)` | App không gửi chữ nữa |

## Sơ đồ 1: các phần nối với nhau

```mermaid
flowchart TD
    A["MyLessonEditScreen<br/>ô Tiếng Anh"] --> B["MyLessonEditViewModel"]
    B -->|gợi ý cụm| C["PhraseHinter"]
    B -->|viết câu| D["ExampleAsker"]
    C --> E["PhraseRepository"]
    D --> E
    E --> F[("Trên máy<br/>gợi ý đã lưu, đồng ý, số lượt của khách")]
    E -->|đã đăng nhập| J[("Firestore<br/>số lượt của tài khoản")]
    E --> G["GeminiApi"]
    G --> H["Firebase AI Logic<br/>kiểm tra App Check"]
    H --> I["Gemini"]
```

App không chứa khoá Gemini. App gửi câu hỏi tới Firebase, Firebase kiểm tra app thật (App Check) rồi mới gọi Gemini.

## Sơ đồ 2: gõ một từ thì app làm gì

Phần này nằm trong `PhraseHinter.typed`.

```mermaid
flowchart TD
    A["Gõ vào ô Tiếng Anh"] --> B{"Đủ 2 ký tự<br/>và có chữ cái?"}
    B -->|không| C["Không hiện gì"]
    B -->|có| D{"Từ này đã có<br/>gợi ý lưu sẵn?"}
    D -->|có| E["Hiện cụm ngay<br/>không tốn lượt"]
    D -->|chưa| F{"Đã đồng ý<br/>gửi chữ?"}
    F -->|chưa| G["Hiện nút<br/>✨ Gợi ý cụm"]
    F -->|rồi| H["Chờ ngừng gõ 1 giây"]
    H -->|gõ tiếp| A
    H -->|đủ 1 giây| I["Hỏi PhraseRepository"]
    G -->|bấm nút| I
```

Gõ sang từ khác thì lượt đang chờ hoặc đang hỏi bị huỷ, nên kết quả của từ cũ không hiện nhầm. Chỉ thêm khoảng trắng hay đổi chữ hoa, chữ thường thì vẫn tính là từ cũ.

## Sơ đồ 3: các bước kiểm tra trước khi gửi

Mọi lượt hỏi đều qua `PhraseRepository`, theo đúng thứ tự này.

```mermaid
flowchart TD
    A["Có lượt hỏi"] --> B{"Gợi ý cụm<br/>đã lưu?"}
    B -->|có| K["Trả kết quả đã lưu"]
    B -->|chưa, hoặc viết câu| C{"Có mạng?"}
    C -->|không| X["Báo cần có mạng"]
    C -->|có| D{"Đã đồng ý?"}
    D -->|chưa| Y["Mở hộp thoại<br/>Gửi chữ cho Google?"]
    D -->|rồi| E{"Còn lượt<br/>hôm nay?"}
    E -->|hết| Z["Báo hết 30 lượt"]
    E -->|không trừ được| W["Báo chưa lấy được gợi ý"]
    E -->|còn| F["Trừ 1 lượt"]
    F --> G["Gửi cho Gemini"]
```

Lượt bị trừ trước khi gửi, nên gửi rồi mà lỗi vẫn mất lượt. Mất mạng hoặc chưa đồng ý thì dừng sớm hơn, không mất lượt.

Người đã đăng nhập đếm lượt ở `users/{uid}/usage/ai` trên Firestore, nên các máy cùng tài khoản dùng chung 30 lượt. Khách đếm theo máy.

- App chỉ gửi khi máy chủ đã xác nhận trừ lượt. Rớt mạng, quá 10 giây hoặc bị từ chối thì báo "Chưa lấy được gợi ý" và không gửi, cũng không chuyển sang đếm theo máy.
- Hai máy trừ cùng lúc thì máy chậm hơn bị từ chối, app đọc lại và thử lại, tối đa 3 lần.
- Rules chỉ nhận ngày hôm nay theo giờ máy chủ và số lượt tăng từng một. Vì vậy máy chỉnh sai ngày thì không trừ được lượt.

## Sơ đồ 4: trọn một lượt với từ "dog"

```mermaid
sequenceDiagram
    actor U as Người học
    participant V as Form bài học
    participant H as PhraseHinter
    participant R as PhraseRepository
    participant G as GeminiApi
    U->>V: gõ dog
    V->>H: typed
    Note over H: chờ 1 giây rồi hiện Đang tìm cụm từ
    H->>R: suggest(dog)
    Note over R: kiểm tra và trừ 1 lượt
    R->>G: phrases(dog)
    G-->>R: danh sách cụm dạng JSON
    Note over R: lọc bằng PhraseSuggest rồi lưu lại
    R-->>H: Found
    Note over H: bỏ cụm đã có, giữ tối đa 6
    H-->>V: hiện các cụm
    U->>V: bấm hot dog
    Note over V: pick điền cả 4 ô
```

Chữ người học gõ được đặt giữa hai dấu `<<<` và `>>>`, kèm lời dặn Gemini rằng phần đó chỉ là dữ liệu. Nhờ vậy gõ một câu lệnh vào ô cũng khó làm Gemini đổi việc.

Ví dụ minh hoạ những gì gửi và nhận:

```text
Gửi:   <<<dog>>>
Nhận:  [{"phrase": "hot dog",
         "meaning": "bánh mì kẹp xúc xích",
         "example": "I eat a hot dog for lunch.",
         "exampleVi": "Tôi ăn một cái bánh mì kẹp xúc xích vào bữa trưa."}]
```

## Sơ đồ 5: lọc câu trả lời

Gemini có thể trả lời thừa hoặc sai dạng, nên app lọc hai lần: trước khi lưu và trước khi hiện.

```mermaid
flowchart TD
    A["JSON từ Gemini"] --> B{"Đọc được?"}
    B -->|không| X["Báo chưa lấy được gợi ý"]
    B -->|được| C["Bỏ cụm trùng, thiếu nghĩa,<br/>hoặc không dài 2 đến 6 từ"]
    C --> D["Câu ví dụ không chứa đúng cụm<br/>thì bỏ câu, vẫn giữ cụm"]
    D --> E[("Lưu vào phrases.json")]
    E --> F["Bỏ cụm đã có trong chủ đề<br/>hoặc ở dòng khác của bài"]
    F --> G{"Còn cụm nào?"}
    G -->|còn| H["Hiện tối đa 6 cụm"]
    G -->|không| I["Báo không có cụm nào"]
```

Câu ví dụ phải chứa đúng cụm vì trò Điền cụm sẽ che cụm đó trong câu.

## Sơ đồ 6: các trạng thái hiện trên màn

Mỗi trạng thái là một giá trị của `PhraseHint`. Bảng bên dưới ghi người học thấy gì.

```mermaid
flowchart TD
    A["Ngừng gõ một từ"] -->|chưa đồng ý| B["Ask<br/>nút Gợi ý cụm"]
    A -->|đã đồng ý| C["Loading<br/>đang tìm"]
    A -->|có sẵn trên máy| F["Found<br/>hiện các cụm"]
    B -->|bấm nút| C
    C -->|chưa đồng ý| D["NoConsent<br/>hộp thoại"]
    D -->|Đồng ý| C
    D -->|Để sau| B
    C -->|có cụm| F
    C -->|không có cụm,<br/>hoặc hết 30 lượt| N["None,<br/>DailyLimit"]
    C -->|lỗi| E["Failed, Offline,<br/>NoQuota, NotVerified"]
    E -->|Thử lại| C
```

| Trạng thái | Người học thấy | Khi nào |
|---|---|---|
| `Ask` | Nút "✨ Gợi ý cụm" | Chưa đồng ý gửi chữ |
| `Loading` | "Đang tìm cụm từ…" | Đang hỏi |
| `Found` | Hàng cụm vuốt ngang | Có cụm để chọn |
| `None` | "Không có cụm nào để gợi ý cho từ này." | Gemini không có cụm, hoặc cụm nào cũng đã có |
| `NoConsent` | Hộp thoại "Gửi chữ cho Google?" | Bấm hỏi khi chưa đồng ý |
| `DailyLimit` | Báo đã dùng hết 30 lượt, không có nút "Thử lại" | Tài khoản (hoặc máy, nếu là khách) hết lượt trong ngày |
| `NotVerified` | "Máy này chưa được xác nhận…" | App Check từ chối máy hoặc bản app |
| `NoQuota` | "Hết lượt gợi ý miễn phí, thử lại sau." | Hết hạn mức chung của cả app ở Google |
| `Offline` | "Cần có mạng để lấy gợi ý." | Máy không có mạng |
| `Failed` | "Chưa lấy được gợi ý, bạn vẫn tự nhập được." | Lỗi khác, quá 30 giây, không trừ được lượt, hoặc không đọc được câu trả lời |

Ở trạng thái nào người học cũng tự nhập được. Gemini chỉ giúp điền nhanh hơn.

## Sơ đồ 7: viết câu ví dụ

Hai nút viết câu dùng chung `PhraseRepository.examples` nhưng lưu khác nhau.

```mermaid
flowchart TD
    A["✨ Gợi ý câu<br/>một từ trong form"] --> B["ExampleAsker.ask"]
    B --> C["PhraseRepository.examples"]
    C --> D["Điền vào bản nháp<br/>bấm Lưu bài học mới ghi"]
    E["✨ Để Gemini viết câu<br/>mọi từ còn thiếu"] --> F["writeExamples<br/>chia nhóm 10 từ"]
    F --> G["PhraseRepository.examples"]
    G --> H[("Ghi ngay vào bài<br/>MyLessonRepository.addExamples")]
    H -->|còn nhóm| F
    H -->|hết| I["Đủ từ có câu thì<br/>vào Ôn luyện toàn diện"]
```

- Mỗi nhóm 10 từ tốn một lượt. Lỗi giữa chừng thì các nhóm viết xong vẫn được giữ.
- Câu ví dụ không được lưu vào `phrases.json`, nên lần nào bấm cũng là một lượt hỏi mới.

## Sơ đồ 8: admin nhờ soạn cả bài

```mermaid
flowchart TD
    A["✨ Gợi ý tên bài và cụm từ"] --> B["LessonSuggest.query<br/>chủ đề, tên bài, cụm cần tránh"]
    B --> C["LessonAsker.ask"]
    C --> D["PhraseRepository.lesson<br/>kiểm tra như Sơ đồ 3, tốn 1 lượt"]
    D --> E{"Trong lúc chờ, admin đổi<br/>chủ đề hoặc tên bài?"}
    E -->|có| F["Huỷ, không điền gì"]
    E -->|không| G["LessonSuggest.fill<br/>bỏ cụm đã có ở bài khác"]
    G --> H["Điền vào các cụm còn trống,<br/>thêm cụm cho đủ 10"]
    H --> I["Admin xem lại rồi bấm Lưu"]
```

- Chữ admin đã gõ không bao giờ bị ghi đè: tên bài chỉ được điền khi đang trống, cụm có chữ ở bất kỳ ô nào thì được chừa ra.
- Gợi ý chỉ nằm trong bản nháp. Bài mới vẫn ở trạng thái Nháp, người học chưa thấy.
- Kết quả không lưu vào `phrases.json`, mỗi lần bấm là một lượt hỏi mới.

## Các con số

| Giới hạn | Giá trị | Nằm ở |
|---|---|---|
| Chờ ngừng gõ | 1 giây | `PhraseHinter.TYPING_PAUSE_MS` |
| Số ký tự ít nhất để hỏi | 2 | `PhraseSuggest.MIN_CHARS` |
| Số cụm hiện ra | 6 | `PhraseSuggest.MAX_SHOWN` |
| Lượt hỏi mỗi ngày của một tài khoản, hoặc của máy nếu là khách | 30, tính theo giờ Việt Nam | `AiUsage.DAILY`, `firestore.rules` |
| Thời gian chờ trừ lượt của tài khoản | 10 giây | `CloudAiUsage.TIMEOUT_MS` |
| Số lần thử trừ lượt khi bị từ chối | 3 | `CloudAiUsage.ATTEMPTS` |
| Số từ có gợi ý được lưu | 200, đầy thì bỏ từ lâu không dùng nhất | `PhraseCache.MAX` |
| Số từ mỗi lượt viết câu | 10 | `ExampleSuggest.BATCH` |
| Số cụm cần tránh gửi kèm khi soạn cả bài | 200 | `LessonSuggest.MAX_AVOID` |
| Thời gian chờ Gemini | 30 giây | `GeminiApi.TIMEOUT_MS` |

## Dữ liệu ở đâu

- Chỉ ở máy: gợi ý đã lưu (`phrases.json` trong bộ nhớ đệm), lựa chọn đồng ý và số lượt khách đã hỏi (DataStore `ai_suggest`). Những thứ này theo máy, không theo tài khoản.
- Trên Firestore: số lượt của người đã đăng nhập (`users/{uid}/usage/ai`, chỉ gồm ngày và số lượt, không có từ đã hỏi).
- Gửi tới Google, chỉ sau khi đồng ý: từ đang gõ, hoặc từ và nghĩa của các từ cần câu. Khi admin nhờ soạn cả bài thì gửi tên chủ đề, tên các bài và các cụm của chủ đề đó. Không gửi thông tin tài khoản trong nội dung hỏi.
- Gợi ý chưa chọn thì không lên Firestore. Cụm đã chọn nằm trong bài, nên lên Firestore khi bấm Lưu: bài tự tạo vào `users/{uid}/lessons` (chỉ mình đọc được, khách thì không gửi), bài của admin vào bài học chung.
