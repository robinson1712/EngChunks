# AC việc 100: Gemini gợi ý khi admin soạn bài học

Admin mở Thêm/Sửa bài học thì nhờ được Gemini soạn cả bài (tên bài và các cụm) hoặc gợi ý từng cụm. Mọi lượt hỏi đi qua `PhraseRepository` như việc 93: kiểm tra mạng, hỏi đồng ý, 30 lượt mỗi ngày trên máy, rồi mới gửi. Không đổi Room, Security Rules hay đồng bộ.

"Cụm trống" là cụm mà cả 5 ô (cụm, nghĩa, câu, nghĩa câu, biến thể) đều trống. "Chỗ trống" = 10 trừ số cụm không trống.

## Gợi ý cả bài
- **AC-1** Khi có cấu hình Firebase, đã chọn chủ đề, còn chỗ trống và tên bài không quá 200 ký tự thì dưới ô tên bài có nút: tên trống thì "✨ Gợi ý tên bài và cụm từ", có tên thì "✨ Gợi ý cụm từ cho bài này". Thiếu một điều kiện thì không có nút.
- **AC-2** Khi bấm nút thì gửi tên chủ đề, tên bài đang gõ, tên các bài khác cùng chủ đề và các cụm cần tránh: cụm đang có trong bản nháp, rồi cụm của các bài khác cùng chủ đề ở mọi trạng thái, không lặp, tối đa 200 cụm. Tốn 1 lượt; đang hỏi mà bấm nữa thì không thêm lượt.
- **AC-3** Khi có kết quả thì các cụm điền lần lượt vào cụm trống theo thứ tự trên màn, hết thì thêm cụm mới, cho tới khi đủ 10 cụm không trống. Cụm không trống không bị đổi ô nào. Id của cụm trống được giữ.
- **AC-4** Khi cụm gợi ý trùng (so theo `Vocab.normalize`) với cụm trong bản nháp, với cụm của bài khác ở bất kỳ chủ đề và trạng thái nào, hoặc với cụm gợi ý đứng trước thì bỏ. Cụm chỉ có ở bản đã lưu của chính bài đang sửa thì không tính là trùng.
- **AC-5** Khi cụm không phải 2–6 từ, quá 80 ký tự, hoặc nghĩa trống hay quá 120 ký tự thì bỏ cụm. Câu không dùng được (không chứa cụm, quá 200 ký tự) thì để trống câu và nghĩa câu, giữ cụm và nghĩa. Cụm có câu được điền trước cụm không có câu.
- **AC-6** Khi tên bài trống (không kể khoảng trắng) lúc nhận kết quả thì điền tên Gemini đặt nếu dài 5–200 ký tự; đã có chữ thì giữ nguyên.
- **AC-7** Khi không còn cụm nào dùng được (kể cả vì admin đã tự điền đủ 10 cụm trong lúc chờ) thì bản nháp giữ nguyên, kể cả tên bài, và báo "Gemini chưa tìm được cụm mới…". Câu trả lời không đọc được thì báo lỗi chung kèm "Thử lại".
- **AC-8** Khi đang hỏi thì nút thành vòng quay "Đang soạn gợi ý…", admin vẫn gõ được; kết quả tính theo bản nháp lúc nhận (cụm vừa gõ không bị ghi đè).
- **AC-9** Khi admin đổi chủ đề, đổi tên bài (khác ngoài hoa thường và khoảng trắng), hoặc bấm Lưu mà bài đã hợp lệ thì lượt đang hỏi bị huỷ, kết quả không được điền, câu báo được cất.
- **AC-10** Khi điền xong thì báo "✨ Đã điền N cụm…", trạng thái và chủ đề của bài không đổi, chưa lưu gì cho tới khi bấm Lưu; gợi ý từng cụm đang hiện thì được cất.

## Gợi ý từng cụm
- **AC-11** Khi gõ ô "Cụm từ" thì gợi ý chạy như ô Tiếng Anh ở Bài học của bạn (việc 93, 95), hiện ngay dưới ô của cụm đó; cụm trùng bỏ như AC-4, không kể chính cụm đang gõ.
- **AC-12** Khi chọn một gợi ý thì điền cụm, nghĩa, câu, nghĩa câu của đúng cụm đó và xoá ô "Biến thể".
- **AC-13** Khi cụm đã có chữ mà câu ví dụ chưa qua được luật của form (trống, quá dài, không chứa cụm hay biến thể) thì có nút "✨ Gợi ý câu"; bấm thì điền câu và nghĩa câu của cụm đó.
- **AC-14** Khi đang chờ câu mà cụm từ, câu, nghĩa câu hoặc biến thể của cụm đó bị sửa thì lượt ấy bị huỷ.
- **AC-15** Khi đổi thứ tự cụm thì gợi ý, câu báo và lượt đang hỏi vẫn theo đúng cụm; xoá cụm thì lượt của cụm đó bị huỷ. Bàn phím đóng lại khi đổi thứ tự hoặc khi bấm gợi ý cả bài, để màn không bị đẩy lệch.

## Chung
- **AC-16** Khi chưa đồng ý mà bấm một nút hỏi thì hiện hộp thoại; "Đồng ý" thì chạy tiếp đúng việc vừa bấm, "Để sau" thì không gửi và không đổi bản nháp. Hộp thoại nêu cả tên chủ đề, tên bài và ô Cụm từ.
- **AC-17** Khi xoay màn hình thì bản nháp, gợi ý và lượt đang hỏi giữ nguyên, không trừ thêm lượt.
- **AC-18** Khi dùng Bài học của bạn và Ôn luyện toàn diện thì hành vi của việc 93, 95 giữ nguyên.

## Chỗ hai bản khác nhau
- Nút khi hết chỗ: coder đề nghị làm mờ, lead chọn ẩn vì bài đủ 10 cụm không cần nút này.
- Cụm cần tránh: coder chỉ gửi cụm trong bài, lead gửi thêm cụm cùng chủ đề để đỡ phí lượt vì gợi ý trùng; đây là nội dung công khai trong app.
- Không cụm nào dùng được: lead định vẫn điền tên bài, đổi theo coder là không đổi gì.
- Cụm của bài Nháp/Ẩn và của chính bài đang sửa (AC-4): theo coder.
