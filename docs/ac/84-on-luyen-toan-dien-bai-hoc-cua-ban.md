# AC việc 84: Câu ví dụ và Ôn luyện toàn diện cho Bài học của bạn

> Sổ tay đã bỏ ở [việc 90](90-bo-so-tay.md); các ý nhắc tới thẻ Sổ tay không còn.

> Đã thay một phần bởi [việc 88](88-moi-tu-mot-lich-on.md), bộ luật lịch ôn chung: AC-17 (chấm từng từ, bỏ ngưỡng 50 điểm).

Gộp từ bản của lead (21 mục) và bản của coder (20 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). Coder đã phản biện một lượt (AC-2, 5, 6, 7, 9, 11, 16, 17, 18, 19 sửa theo góp ý).

Hai bản khác nhau ở ba chỗ:
- **Câu không chứa từ** (ví dụ gõ "gave up" cho từ "give up"): lead chặn Lưu, coder chỉ cảnh báo. Chọn chặn, giống Sổ tay và form của admin, để câu đã lưu luôn chơi được.
- **XP**: coder đề xuất không cộng vì người học tự đặt từ. Chọn cộng như chủ đề: yêu cầu là "giống như chuỗi trò chơi trong chủ đề", và bài chủ đề học lại cũng được cộng.
- **Lượt dở**: coder muốn chủ đề và bài tự tạo mỗi bên một lượt. Chọn giữ một lượt cho mỗi tài khoản như hiện nay (mở bài khác là thay lượt cũ).

"Câu dùng được" là câu có chứa từ đó và khi che hết mọi chỗ có từ thì vẫn còn chữ khác; từ nằm lọt trong từ khác (cat trong category) không tính. "Từ luyện được" là từ có câu dùng được.

## Câu ví dụ khi thêm từ
- **AC-1** Khi dòng đã có từ hoặc nghĩa thì có thêm ô "Câu ví dụ" và "Nghĩa của câu"; dòng trống chỉ có hai ô như cũ. Để trống cả hai ô câu vẫn lưu được.
- **AC-2** Khi bấm một cụm Gemini gợi ý thì cả bốn ô được thay bằng cụm, nghĩa, câu và nghĩa câu của gợi ý đó. Gợi ý có câu không dùng được hoặc quá dài thì vẫn hiện, bấm vào thì hai ô câu để trống. Một gợi ý thiếu câu không làm mất gợi ý khác.
- **AC-3** Khi dòng có từ mà câu trống hoặc không dùng được thì có nút "✨ Gợi ý câu"; bấm thì điền một câu chứa đúng từ đó kèm nghĩa câu. Không bấm thì không hỏi. Câu đã dùng được thì không có nút.
- **AC-4** Khi đang chờ câu mà người học đổi từ, đổi câu hoặc xoá dòng thì câu trả về bị bỏ. Hai dòng cùng hỏi thì dòng nào nhận câu của dòng đó.
- **AC-5** Khi Lưu mà câu không chứa từ, chỉ gồm đúng từ đó, hoặc dài quá 200 ký tự thì báo lỗi ngay dưới ô câu và không lưu; nghĩa câu quá 200 ký tự cũng vậy. Có nghĩa câu mà câu trống thì báo lỗi ở ô câu. So không phân biệt hoa/thường; động từ đầu cụm được chia đều (take/takes/taking) như ở chủ đề.
- **AC-6** Khi từ có gạch nối, dấu nháy, ký hiệu hoặc viết hoa (well-known, o'clock, C++) và câu chứa đúng từ đó thì câu dùng được và trò Điền che được từ. Từ xuất hiện nhiều lần trong câu thì che hết, không để lộ đáp án. Cụm trong dữ liệu mẫu của các chủ đề vẫn che đúng một chỗ như trước.
- **AC-7** Khi chưa có khoá, khoá hỏng, hết lượt, mất mạng lỗi khác hoặc Gemini viết câu không dùng được lúc hỏi câu thì báo dưới ô câu bằng đúng câu báo của gợi ý cụm (có "Thử lại", trừ khi chưa có khoá); vẫn tự gõ và Lưu được. *(Phần khoá và các câu báo đã thay ở [việc 93](93-gemini-firebase-ai-logic.md).)*

## Nút Ôn luyện toàn diện
- **AC-8** Khi mở một bài tự tạo thì có nút "🎯 Ôn luyện toàn diện" cùng ba cách luyện cũ; bộ từ của chủ đề không có nút này.
- **AC-9** Khi mọi từ đều luyện được và bài có từ 3 từ thì bấm nút mở màn chọn 3–6 từ, giống màn chọn cụm của chủ đề. Dù vào bằng đường nào, màn này chỉ liệt kê từ luyện được.
- **AC-10** Khi còn từ chưa có câu thì bấm nút hiện hộp thoại nói rõ mấy từ thiếu câu, cho chọn: để Gemini viết câu; luyện với các từ đã có câu (chỉ khi đủ 3 từ); hoặc mở Sửa bài để tự viết.
- **AC-11** Khi Gemini viết xong thì câu được lưu vào bài; đủ 3 từ luyện được thì vào màn chọn từ. Bài nhiều từ thì hỏi theo từng nhóm, lỗi giữa chừng thì giữ các câu đã viết và báo lý do trong hộp thoại. Từ đã có câu không bị ghi đè. Đóng hộp thoại thì dừng hỏi, giữ câu đã viết; xoay màn hình thì vẫn viết tiếp.
- **AC-12** Khi bài có dưới 3 từ thì hộp thoại nói cần ít nhất 3 từ và cho mở Sửa bài; không gọi Gemini.

## Chuỗi trò chơi
- **AC-13** Khi bắt đầu thì chạy Nối cụm → Điền cụm → Ghép câu → Luyện nói → Kết quả trên các từ đã chọn, cùng màn, cách chấm, gợi ý và nút bỏ qua như chủ đề. Chưa có nghĩa câu vẫn chơi được.
- **AC-14** Khi hai từ đã chọn có nghĩa giống hệt nhau (không kể hoa/thường, khoảng trắng thừa) thì ở trò Nối, chạm ô nghĩa nào trong hai ô đó cũng đúng.
- **AC-15** Khi đọc "well known" cho câu có "well-known" thì trò Nói không trừ điểm.
- **AC-16** Khi xong bài thì có màn kết quả 4 bài, XP, streak và lịch sử như chủ đề. Lịch sử của bài tự tạo để trống phần lời đọc, vì lịch sử được đồng bộ còn bài tự tạo thì chỉ lưu trên máy. Nút chính là "Về bài học" mở lại đúng bài.
- **AC-17** Khi xong bài thì lịch ôn của các từ đã chọn được cập nhật kiểu ôn thêm: điểm trung bình các bài đã làm (bài trượt là 0 điểm, bài bỏ qua không tính, làm tròn như điểm chung) từ 50 là nhớ, dưới 50 là chưa nhớ; bỏ qua cả 4 bài thì không ghi. Từ đã có lịch ôn hiện nhãn "✓ Đã học" ở màn chọn từ. Không tự thêm thẻ vào Sổ tay (đã có nút Lưu trong bảng từ).

## Rời giữa chừng, sửa, xoá
- **AC-18** Khi rời bài về Trang chủ thì có thẻ "Tiếp tục bài đang học" với tên bài tự tạo. Xoay màn hình hoặc tắt app rồi mở lại thì vào đúng trò, đúng câu. Mở màn chọn từ là thay lượt dở cũ, còn mở bài hay mở hộp thoại thì chưa.
- **AC-19** Khi bài bị xoá, hoặc một từ của lượt dở bị xoá hay đổi nội dung (từ, nghĩa, câu, nghĩa câu) sau khi Sửa bài thì lượt dở bị bỏ, thẻ "Tiếp tục" biến mất ngay, app không văng. Sửa chỗ khác trong bài thì lượt dở còn nguyên.

## Không làm hỏng tính năng cũ
- **AC-20** Khi cài đè bản cũ (Room v7) thì bài học, từ, lịch ôn, từ tự chọn và sổ tay còn nguyên; câu của từ cũ để trống.
- **AC-21** Gợi ý ở Sổ tay (việc 83) không đổi: vẫn chỉ điền Cụm từ và Nghĩa.
- **AC-22** Mục Gợi ý AI trong Hồ sơ, hộp thoại dán khoá và README nói rõ từ và nghĩa trong bài học được gửi tới Google khi nhờ viết câu.
- **AC-23** Không đổi Security Rules; bài học tự tạo vẫn chỉ lưu trên máy. (Việc 102 thay: bài lưu trên Firestore, xem [AC việc 102](102-bai-tu-tao-len-firestore.md).)

## Ngoài phạm vi
Chuỗi trò chơi cho Sổ tay, động từ bất quy tắc trong câu (gave up), nhiều câu cho một từ, kiểm tra ngữ pháp câu tự gõ, đồng bộ bài học tự tạo.
