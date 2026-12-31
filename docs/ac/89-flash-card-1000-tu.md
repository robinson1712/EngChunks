# AC việc 89: Flash card đủ 1000 từ, chia chủ đề → bài → 10 từ

Gộp từ bản của lead và bản của coder (25 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
100 bài mẫu (10 chủ đề × 10 bài), mỗi bài 10 cụm, nhưng 10 bài của một chủ đề dùng chung 20 cụm nên cả app chỉ có 200 từ khác nhau. Flash card lại bỏ qua cấp bài, học một lần cả 20 từ của chủ đề.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Bài nào được đổi sang danh sách cụm mới khi nâng cấp | `updatedAt = 0` (admin chưa đụng tới) | danh sách cụm còn đúng như mẫu cũ | Coder: đổi trạng thái bài cũng làm `updatedAt` khác 0, theo bản lead thì bài đó kẹt lại với cụm trùng |
| Bài trên máy chủ còn giữ danh sách cũ | không xét | nêu là rủi ro | Đổi luôn lúc tải về (AC-16), nếu không máy mới cài lại bị ghi đè về cụm trùng |
| Lượt học dở có cụm không còn thuộc bài | học tiếp với cụm đã chọn | bỏ lượt dở | Lead: cụm vẫn còn trong database nên không có lý do bỏ tiến độ |

## Nội dung
- **AC-1** Có 10 chủ đề, mỗi chủ đề 10 bài, mỗi bài đúng 10 cụm; 1000 cụm khác id, không cụm nào nằm ở hai bài; cụm cùng chủ đề với bài.
- **AC-2** 200 cụm cũ giữ nguyên id và nội dung; mỗi bài có đúng 2 cụm cũ (số 1–20) và 8 cụm mới (số 21–100).
- **AC-3** Không có hai cụm trùng chữ (so sau `Vocab.normalize`); trong một bài không có hai cụm trùng nghĩa, nên 10 từ luôn chia được thành 2 vòng nối 5 cặp.
- **AC-4** Cụm nào cũng có nghĩa, câu ví dụ, nghĩa câu; che cụm trong câu ra đúng một chỗ trống và câu còn chữ khác; qua `LessonValidator` và giới hạn của `LessonForm`.
- **AC-5** `VocabIds.ofChunk` cho 1000 số khác nhau; số của cụm cũ không đổi.

## Phân cấp Flash card
- **AC-6** "Ôn theo chủ đề" hiện 10 chủ đề, đầu trang ghi tổng số bài và số từ; mỗi chủ đề ghi số bài, số từ đã học trên tổng số từ.
- **AC-7** Bấm một chủ đề thì ra danh sách bài của chủ đề, cùng thứ tự với Trang chủ, mỗi bài có số thứ tự, tên, số từ đã học trên 10 và số từ đã thuộc.
- **AC-8** Bấm một bài thì ra đúng 10 từ của bài và 3 cách luyện: Nối từ, Gõ chữ, Lật thẻ.
- **AC-9** Bấm lùi đi lần lượt: màn luyện → bài → danh sách bài của đúng chủ đề → danh sách chủ đề → Flash card.
- **AC-10** Xoay màn hình hoặc Activity bị tạo lại ở cấp nào thì vẫn ở đúng màn đó. Dạng lưu của bản cũ (`topic:<id>`) thì về màn Flash card, không crash.
- **AC-11** Bài nháp, bài ẩn không hiện và không tính vào số từ. Bài đang mở bị ẩn thì về danh sách bài; chủ đề bị ẩn thì về danh sách chủ đề.

## Lượt học
- **AC-12** Mỗi lượt Nối từ, Gõ chữ, Lật thẻ của một bài chỉ gồm các từ của bài đó: 10 từ (bài admin soạn 5–9 cụm thì bằng số cụm), không tự sang bài khác. Không còn cách học cả chủ đề một lượt.
- **AC-13** Lật thẻ chọn "Chưa nhớ" thì thẻ đó gặp lại ở cuối lượt như cũ; lượt vẫn chỉ có từ của bài.

## Máy đã cài và máy chủ
- **AC-14** Nâng từ bản mẫu 2 lên 3: đủ 1000 cụm trong database; bài còn đúng danh sách mẫu cũ (đúng thứ tự) đổi sang danh sách mới, giữ tên, trạng thái và `updatedAt` đang có. Chạy lại lần nữa không đổi gì.
- **AC-15** Bài admin đã chọn cụm khác danh sách mẫu cũ thì giữ nguyên danh sách.
- **AC-16** Bài tải từ Firestore mà còn đúng danh sách mẫu cũ thì đọc ra danh sách mới; danh sách khác thì đọc đúng như máy chủ.
- **AC-17** Thẻ Sổ tay, tiến độ, lịch ôn, điểm, XP, streak, lịch sử không mất; từ cũ đã học vẫn là đã học ở bài mới chứa nó.
- **AC-18** Lượt học dở có cụm không còn thuộc bài thì học tiếp được với đúng các cụm đã chọn: cụm còn trong bài theo thứ tự trong bài, rồi tới cụm còn lại theo thứ tự đã chọn. Có cụm không còn trong database thì bỏ lượt dở.

## Không làm hỏng tính năng cũ
- **AC-19** Bài học ở Trang chủ vẫn chọn 3–6 trong 10 cụm và đủ 4 bước. "Bài học của bạn" và Học thẻ Sổ tay như cũ.
- **AC-20** Chọn từ muốn ôn, Ôn tập, màn hình khoá và gợi ý cụm dùng cả 1000 cụm; luật lịch ôn (việc 88) không đổi.
- **AC-21** Không đổi cấu trúc Room, Firestore và Security Rules.

## Ngoài phạm vi
Chia bài tự tạo dài hơn 10 từ thành nhiều lượt, tự mở bài tiếp theo, sửa nội dung đang có trên Firestore.
