# AC việc 87: Học thẻ trong Sổ tay

> Hết hiệu lực: Sổ tay đã bỏ ở [việc 90](90-bo-so-tay.md).

> Đã thay một phần bởi [việc 88](88-moi-tu-mot-lich-on.md), bộ luật lịch ôn chung: AC-12, AC-13 (sai thì lùi một mức), AC-23 (chấm từng từ), AC-27 (từ có tiến độ Flash card thì ghi cả hai nơi).

Gộp từ bản của lead (26 mục) và bản của coder (27 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). Coder đã phản biện một lượt (AC-2, 3, 9, 16, 18, 19, 20, 21, 22, 25 sửa theo góp ý).

Hai bản khác nhau ở bốn chỗ:
- **Chọn từ**: coder chốt danh sách đang lọc rồi mới sang màn chọn. Chọn cách của lead: màn chọn có ô tìm và bộ lọc riêng (mở ra với bộ lọc đang đặt ở Sổ tay), để gom được từ qua nhiều lần tìm.
- **Thẻ thiếu câu ví dụ**: coder chỉ báo thiếu, lead cho Gemini viết giúp. Chọn cho viết giúp, vì thẻ tự thêm phần lớn không có câu.
- **Thẻ bị sửa/xoá khi đang có lượt dở**: coder xét cả thay đổi do đồng bộ, lead chỉ xét sửa trong Sổ tay. Chọn xét mọi nguồn.
- **Lời đọc trong lịch sử**: lead giữ, coder để trống. Chọn để trống, giống bài tự tạo.

"Câu dùng được" như [việc 84](84-on-luyen-toan-dien-bai-hoc-cua-ban.md). "Ghi lịch kiểu luyện" là luật `SpacedRepetition.drill` của [việc 86](86-tu-sai-vao-on-tap.md): nhớ mà chưa đến hạn thì giữ lịch, thẻ đã sai hôm nay thì vẫn ở lại Ôn tập.

## Chọn từ
- **AC-1** Khi sổ tay có thẻ thì có nút "🎯 Học thẻ" cạnh "＋ Thêm thẻ"; bấm thì mở màn chọn từ. Sổ tay trống thì không có nút.
- **AC-2** Khi mở màn chọn thì có ô tìm và bộ lọc như Sổ tay, đang đặt đúng như ở Sổ tay lúc bấm; liệt kê mọi loại thẻ khớp bộ lọc: cụm chủ đề, từ bài tự tạo, tự thêm, kể cả chưa đến hạn và "Đã thuộc"; chỉ bỏ thẻ trống nghĩa.
- **AC-3** Khi chạm một thẻ thì chọn, chạm lần nữa thì bỏ. Dưới 4 từ thì cả ba nút học bị khoá và có dòng nói cần ít nhất 4; đủ 6 thì chạm thẻ khác không chọn thêm. Luôn hiện số đã chọn trên 6. Hai thẻ trùng cụm (không kể hoa/thường, khoảng trắng thừa) thì không chọn được cả hai, vì ở Nối từ không phân biệt được hai ô giống hệt nhau; thẻ còn lại ghi rõ là trùng.
- **AC-4** Khi đổi bộ lọc hoặc chữ tìm thì các từ đã chọn vẫn được giữ và đếm, kể cả từ đang không hiện; có nút "Bỏ chọn" để bỏ hết.
- **AC-5** Khi sổ tay có dưới 4 thẻ thì màn chọn nói sổ tay có mấy thẻ và cần ít nhất 4.
- **AC-6** Khi xoay màn hình thì giữ các từ đã chọn và bộ lọc. Thẻ đã chọn mà bị xoá thì tự rời khỏi lựa chọn, số đếm giảm theo.
- **AC-7** Màn chọn cụm của chủ đề và bài tự tạo vẫn là 3–6 cụm.

## Gõ chữ và Nối từ
- **AC-8** Khi bấm "Gõ chữ" thì hỏi đúng các từ đã chọn, mỗi từ một lần, theo luật Gõ chữ của Flash card ([việc 85](85-gioi-han-sai-flash-card.md)).
- **AC-9** Khi gõ một từ khác có cùng nghĩa (không kể hoa/thường, khoảng trắng thừa; nghĩa trống thì không tính là cùng nghĩa), dù là thẻ khác trong sổ tay hay từ của Flash card, thì tính đúng và ghi cho thẻ đang hỏi. Cách so ở Flash card giữ nguyên.
- **AC-10** Khi bấm "Nối từ" thì mọi từ đã chọn nằm trong một vòng, kể cả 6 từ và khi có từ trùng nghĩa; hai từ trùng nghĩa thì chạm ô nghĩa nào cũng đúng. Sai từ lần thứ 4 thì nối lại từ đầu như việc 85.
- **AC-11** Khi học thẻ thì không có nút "Lưu vào sổ tay"; học kiểu nào thì số thẻ trong sổ tay cũng không đổi.
- **AC-12** Khi gõ sai, nối sai hoặc bấm "Hiện đáp án" thì ghi ngay một lần sai vào lịch của chính thẻ đó (đến hạn hôm nay, số lần sai +1); thoát ngay sau đó vẫn còn, xoay màn hình không ghi lần hai. Đúng với cả thẻ tự thêm.
- **AC-13** Khi trả lời đúng thì ghi lịch kiểu luyện cho thẻ đó: có dùng gợi ý là chưa chắc, không thì là nhớ.
- **AC-14** Khi vừa sai ở Sổ tay rồi mở Ôn tập thì thấy từ đó trong nhánh App gợi ý; nhãn ngày ôn và số "Đến hạn" ở Sổ tay cũng đổi theo.
- **AC-15** Khi trả lời ít nhất một từ thì ngày đó tính streak; Gõ chữ và Nối từ không có XP.
- **AC-16** Khi xong hoặc bấm nút lùi thì về màn chọn với đúng các từ vừa học còn được chọn, để đổi kiểu học; lùi tiếp thì về Sổ tay với bộ lọc lúc bấm "Học thẻ". Xoay màn hình hoặc hệ thống tắt app chạy nền rồi mở lại thì vẫn vậy.
- **AC-17** Khi một thẻ bị xoá lúc đang học thì không ghi gì cho thẻ đó (không làm thẻ sống lại), các thẻ còn lại học tiếp được.

## Ôn luyện toàn diện
- **AC-18** Khi mọi từ đã chọn đều có câu dùng được thì bấm "🎯 Ôn luyện toàn diện" vào thẳng Nối cụm → Điền cụm → Ghép câu → Luyện nói → Kết quả với đúng các từ đó, không hỏi chọn lại; cách chấm, gợi ý và nút bỏ qua như chủ đề. Chưa có nghĩa câu vẫn chơi được. Bấm nút lùi ở Nối cụm thì về màn chọn của Sổ tay với đúng các từ đó, không mở màn chọn cụm 3–6 của chủ đề.
- **AC-19** Khi thẻ lưu từ cụm chủ đề hoặc bài tự tạo mà cụm và câu còn y như bản gốc (so đúng từng ký tự) thì dùng cả nghĩa câu và biến thể của bản gốc, nên câu chơi được ở chủ đề thì ở đây cũng chơi được. Thẻ đã sửa cụm hoặc câu thì chỉ dùng nội dung của thẻ. Nghĩa của từ luôn theo thẻ.
- **AC-20** Khi có từ chưa có câu dùng được thì hiện hộp thoại nói rõ những từ nào, tách từ trống câu với từ có câu nhưng không chứa đúng từ; cho chọn: để Gemini viết câu (chỉ khi còn từ trống câu); luyện với các từ đã có câu dùng được (chỉ khi còn từ 4 từ); hoặc tự viết câu (mở form sửa thẻ, lưu xong quay lại hộp thoại).
- **AC-21** Khi Gemini viết xong thì câu được lưu vào thẻ, chỉ khi thẻ còn đó, cụm chưa đổi và đang trống câu; không đè câu người học đã viết, không đổi lịch ôn, không làm thẻ đã xoá sống lại. Mọi từ đã chọn có câu dùng được thì vào học luôn. Lỗi thì báo lý do ngay trong hộp thoại, câu đã viết vẫn giữ; đóng hộp thoại thì dừng hỏi.
- **AC-22** Khi xong bài thì có màn kết quả, XP, streak và lịch sử như bài tự tạo (lời đọc để trống), kể cả khi không ghi lịch cho thẻ nào; không thêm thẻ nào. Nút chính "Về Sổ tay" và nút lùi đều về Sổ tay.
- **AC-23** Khi xong bài thì ghi lịch kiểu luyện cho các thẻ đã chọn: điểm trung bình các bài đã làm từ 50 là nhớ, dưới 50 là chưa chắc (không cộng lần sai); bỏ qua cả 4 bài thì không ghi.

## Rời giữa chừng
- **AC-24** Khi rời Ôn luyện toàn diện về Trang chủ thì có thẻ "Tiếp tục bài đang học" ghi "Học thẻ trong Sổ tay"; bấm vào, xoay màn hình hoặc tắt app rồi mở lại thì đúng trò, đúng câu, đúng các từ. Mỗi tài khoản vẫn một lượt dở; Gõ chữ và Nối từ không tạo và không xoá lượt dở.
- **AC-25** Khi một thẻ của lượt dở bị xoá hoặc đổi cụm, nghĩa, câu (sửa trong Sổ tay, bỏ lưu ở Flash card hoặc do đồng bộ) mà người học đang ở ngoài bài thì lượt dở bị bỏ và thẻ "Tiếp tục" biến mất. Đang ở trong bài thì học tiếp được chừng nào app còn chạy. Tắt hẳn app rồi mở lại mà có thẻ không còn hoặc không có câu dùng được thì cũng bỏ lượt. Chỉ đổi lịch ôn hay chủ đề thì lượt dở còn nguyên.
- **AC-26** Khi xoay màn hình giữa Gõ chữ hoặc Nối từ thì giữ thứ tự từ, từ đang làm, chữ đang gõ, cặp đã nối, số lần nhầm và gợi ý. Hệ thống tắt app chạy nền rồi mở lại cũng vậy.

## Không làm hỏng tính năng cũ
- **AC-27** Không đổi schema Room, không đổi Security Rules, không ghi gì vào tiến độ từ vựng (`vocab_progress`) khi học thẻ.
- **AC-28** Flash card của chủ đề và bài tự tạo giữ nguyên: vòng 5 cặp, nút Lưu vào sổ tay, lịch ôn từ vựng; bài chủ đề vẫn thêm cụm vào sổ tay; Ôn luyện toàn diện của bài tự tạo không đổi.
- **AC-29** Mục Gợi ý AI trong Hồ sơ, hộp thoại dán khoá và README nói rõ từ và nghĩa của thẻ cũng được gửi tới Google khi nhờ viết câu.

## Ngoài phạm vi
Lật thẻ trong Sổ tay, app tự chọn từ giúp, lưu nghĩa câu vào thẻ (bảng thẻ và Security Rules chưa có trường này), ghi kèm lịch của từ tương ứng trong Flash card.
