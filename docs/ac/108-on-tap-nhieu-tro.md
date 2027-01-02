# AC việc 108: Ôn tập có Nối từ, Gõ chữ và Ôn tập toàn diện

Gộp từ bản của lead (24 mục) và bản của coder (32 mục), viết độc lập. Coder phản biện một lượt: AC-11, 13, 15, 17, 23, 28, 31 sửa theo góp ý. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
Phần Ôn tập chỉ có lật thẻ tự chấm, người học dễ bấm "Đã nhớ" mà chưa chắc nhớ. Các trò Nối từ, Gõ chữ, Điền cụm, Ghép câu, Luyện nói đã có ở Flash card và Bài học nhưng không dùng được cho các từ đến hạn.

Yêu cầu kèm theo: luật tính ngày học lại và % ghi nhớ **giữ y như bên phần học**, không đặt luật mới.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Chọn cách ôn ở đâu | một nút chính và ba ô ngay trong thẻ của từng nhánh | màn "Chọn cách ôn" riêng | Lead: giống màn bài của Flash card, bớt một lần chạm |
| Bấm thông báo nhắc ôn | mở màn Ôn tập | vào thẳng Lật thẻ | Lead: vào thẳng lật thẻ thì người học không thấy các cách ôn mới |
| Các trò của toàn diện | Nối, Điền, Gõ, Ghép, Luyện nói | không có Luyện nói, Gõ chữ cuối cùng | Lead: "toàn diện" ở bài tự tạo đã có Luyện nói và bỏ qua được; Gõ chữ trước Ghép câu vì Ghép câu cho thấy chữ của cụm |
| Số từ của toàn diện | 5 | 10 | Lead: 5 trò nhân 5 từ đã là khoảng 25 câu |
| Trượt và điểm trong toàn diện | như Bài học | không trượt, không điểm | Lead: yêu cầu là giữ luật cũ |
| Chỉ có 1–2 từ | thêm từ đệm không chấm | khoá Nối từ | Lead: 1 từ đến hạn vẫn ôn được mọi cách |
| Toàn diện ghi từ sai lúc nào | ngay khi sai, một lần | lúc xong lượt | Lead: lịch và % cuối lượt giống hệt nhau, mà thoát giữa chừng không né được lần sai (như Flash card) |
| Bấm nhanh hai lần, câu "còn n thẻ đến hạn", đáp án trùng nghĩa | không nêu | có | Coder |

## Từ dùng
- **Cách ôn**: Ôn tập toàn diện, Nối từ, Gõ chữ, Lật thẻ. **Lượt**: từ lúc vào một cách ôn tới màn tổng kết. **Nhánh**: App gợi ý hoặc Từ bạn chọn.
- **Nhớ / chưa chắc / sai**, **ôn thật** (`practice`), **luyện** (`drill`): như [việc 88](88-moi-tu-mot-lich-on.md).
- **Trùng chữ**: giống nhau sau `Vocab.normalize` (không kể hoa/thường, dấu câu); từ chỉ gồm ký hiệu thì so y nguyên. **Trùng nghĩa**: nghĩa giống nhau, không kể hoa/thường và khoảng trắng thừa.
- **Từ đệm**: từ thêm vào cho đủ cặp nối hoặc đủ đáp án, không được chấm.

## Chọn cách ôn
- **AC-1** Khi App gợi ý có từ đến hạn, hoặc Từ bạn chọn đã có từ được chọn, thì thẻ của nhánh đó có nút chính "Ôn tập toàn diện" và ba ô "Nối từ", "Gõ chữ", "Lật thẻ"; bấm thì vào đúng cách ôn của đúng nhánh.
- **AC-2** Khi App gợi ý không có từ đến hạn thì chỉ có nút bị khoá "Chưa đến lúc ôn"; khi Từ bạn chọn chưa có từ thì chỉ có nút "Chọn từ".
- **AC-3** Khi bấm "Ôn {n} từ đã chọn" ở màn Chọn từ thì hiện hộp thoại "Chọn cách ôn" có đủ bốn cách; đóng hộp thoại thì vẫn ở màn Chọn từ.
- **AC-4** Khi bấm thông báo nhắc ôn lúc app chưa mở thì vào màn Ôn tập.
- **AC-5** Khi chọn Lật thẻ thì phiên ôn y như trước việc này.

## Từ của một lượt
- **AC-6** Mỗi lượt tối đa 5 từ ở Ôn tập toàn diện, 20 từ ở Nối từ và Gõ chữ, ở cả hai nhánh. Lấy theo thứ tự của `ReviewPlan`.
- **AC-7** App gợi ý: từ chưa gặp kể từ lúc vào cách ôn này đứng trước, còn chỗ thì lấy thêm từ đã gặp mà vẫn đến hạn; trong mỗi nhóm giữ thứ tự của `ReviewPlan`.
- **AC-8** Từ bạn chọn: chỉ lấy từ chưa gặp kể từ lúc vào cách ôn này; đã gặp hết thì lấy lại từ đầu như lượt mới.
- **AC-9** Hai từ trùng chữ không nằm chung một lượt; từ đứng sau để lại và vẫn được đếm là còn.

## Các màn chơi
- **AC-10** Nối từ: chia vòng như Flash card (`Vocab.rounds`, tối đa 5 cặp). Vòng dưới 3 cặp thì thêm từ đệm cho đủ 3.
- **AC-11** Điền cụm: đáp án của mỗi câu gồm các từ của trò và từ đệm, trừ từ trùng nghĩa với đáp án đúng; sau khi trừ vẫn phải còn ít nhất 4 đáp án, thiếu thì thêm từ đệm cho tới khi câu thiếu nhất cũng đủ.
- **AC-12** Từ đệm lấy lần lượt từ: từ khác của lượt, từ đã học, rồi từ khác trong bộ từ; không trùng id, trùng chữ hay trùng nghĩa với từ đang có ở màn đó hoặc với nhau. Bộ từ không đủ thì chấp nhận ít hơn.
- **AC-13** Trả lời ở từ đệm thì không ghi lịch, không có XP, không hiện ở tổng kết. Nối sai ở từ đệm vẫn tính vào số lần sai và điểm của vòng.
- **AC-14** Ôn tập toàn diện đi theo thứ tự Nối từ → Điền cụm → Gõ chữ → Ghép câu → Luyện nói, xong trò này sang trò sau, đầu màn ghi "Bước i/n" (nhiều vòng nối là một bước). Ở Nối từ riêng có từ hai vòng trở lên thì ghi "Vòng i/n".
- **AC-15** Từ không có câu dùng được (`FullPractice.fits` sai, xét cả biến thể của cụm chủ đề, ví dụ "left a review" của "leave a review") chỉ có ở Nối từ và Gõ chữ. Không từ nào của lượt có câu dùng được thì bỏ hẳn Điền cụm, Ghép câu, Luyện nói, và n chỉ đếm trò có chơi.
- **AC-16** Luật từng trò như nơi gốc: Nối từ riêng và Gõ chữ như Flash card ([việc 85](85-gioi-han-sai-flash-card.md)); trong toàn diện thì Nối từ, Điền cụm, Ghép câu như Bài học (trượt khi sai 4 lần, cửa sổ điểm, bỏ qua được), Luyện nói bỏ qua được, Gõ chữ như Flash card và có thêm "Bỏ qua".

## Lịch ôn, % và XP
- **AC-17** Ngày ôn tới, mức, số lần sai chỉ tính bằng `SpacedRepetition`; % ghi nhớ chỉ tính bằng `ForgettingCurve`. Cùng lịch cũ và cùng chuỗi lần ghi thì mọi cách ôn cho cùng lịch mới và cùng %. Số lần ghi theo nơi gốc: Nối từ riêng ghi mỗi lần sai như Flash card (AC-18), toàn diện ghi một lần như Bài học (AC-20).
- **AC-18** Nối từ riêng: mỗi lần nối sai ghi ngay một lần sai cho từ đang chọn ở cột trái. Xong vòng thì từ chưa sai lần nào được ghi một lần: có dùng gợi ý là chưa chắc, không thì là nhớ.
- **AC-19** Gõ chữ riêng: mỗi từ ghi một lần, ngay lúc "Kiểm tra" hoặc "Hiện đáp án".
- **AC-20** Toàn diện: mỗi từ ghi đúng một lần, theo kết quả xấu nhất của nó trong lượt (sai > chưa chắc > nhớ). Sai thì ghi ngay lúc sai lần đầu. Nhớ và chưa chắc thì ghi khi xong hoặc bỏ qua trò chấm cuối cùng có từ đó; riêng trả lời ở Gõ chữ mà không còn trò chấm nào phía sau thì ghi ngay. Luyện nói không ảnh hưởng tới lịch.
- **AC-21** Từ không được trả lời ở trò nào (bỏ qua, hoặc trượt trước khi tới) thì giữ nguyên lịch.
- **AC-22** Lần ghi đầu tiên của một từ trong lượt là ôn thật; các lần ghi sau trong cùng lượt là luyện. Vì vậy từ sai ở lượt trước trong ngày gỡ được lần sai ở lượt mới, như phiên lật thẻ.
- **AC-23** XP theo AC-33 việc 88 (2 XP một từ, xét lịch trước khi ghi), không có XP theo trò. Có ít nhất một từ được ghi lịch thì tính streak. Khách không được lưu cả hai; tổng kết vẫn hiện số XP theo luật, như Lật thẻ.

## Rời giữa chừng
- **AC-24** Khi bấm lùi giữa Nối từ hoặc Gõ chữ riêng thì về màn Ôn tập, những gì đã ghi vẫn còn.
- **AC-25** Khi bấm lùi (mũi tên hoặc nút của máy) giữa toàn diện mà có từ đã trả lời nhưng chưa ghi thì hỏi "Dừng lượt ôn này?"; đồng ý thì về màn Ôn tập, các từ đó không được ghi. Không có từ nào như vậy thì về luôn.
- **AC-26** Khi xoay màn hình thì giữ các từ của lượt, trò, vòng, câu đang làm, chữ đang gõ, gợi ý, số lần sai và kết quả từng từ; không từ nào bị ghi hai lần.
- **AC-27** Khi bấm nhanh hai lần nút sang câu, sang vòng hoặc sang trò thì không nhảy cóc, không ghi trùng, không crash. Ở Gõ chữ, bấm trễ vào chỗ nút "Từ tiếp theo" trong 600 ms sau khi sang từ mới thì không bị tính là "Hiện đáp án" hay "Bỏ qua".

## Tổng kết
- **AC-28** Khi xong lượt thì hiện số từ đã ôn (chỉ đếm từ có trả lời), số từ nhớ, XP đã nhận, và từng từ của lượt với kết quả, % ghi nhớ mới và ngày ôn tới. Từ không trả lời thì ghi "Chưa ôn" kèm % và ngày ôn cũ; từ mới chưa có lịch thì không có % và ngày. Có trả lời mà không từ nào đổi lịch thì ghi "hôm nay đã ôn rồi, lịch ôn giữ nguyên"; không trả lời từ nào thì ghi "Chưa ôn từ nào".
- **AC-29** App gợi ý: còn từ đến hạn (kể cả từ của lượt này vẫn đến hạn) thì ghi "còn {n} thẻ đến hạn" và có nút "Ôn tiếp" mở lượt mới cùng cách ôn.
- **AC-30** Từ bạn chọn: còn từ chưa gặp thì có "Ôn tiếp", hết thì "Ôn lại lượt nữa". Cả hai nhánh luôn có "Về Ôn tập".

## Giữ nguyên
- **AC-31** Nối từ, Gõ chữ, Lật thẻ của Flash card; Bài học và "Ôn luyện toàn diện" của bài tự tạo không đổi giao diện, luật và cách ghi: màn trò chơi có thêm tham số tuỳ chọn cho Ôn tập, không truyền thì như cũ. Một chỗ khác: Gõ chữ của Flash card nay nhận cả từ cùng nghĩa mà nghĩa ghi khác hoa/thường. Ôn tập không đọc, không ghi lượt học dở (`lesson_session`).
- **AC-32** Không đổi database, đồng bộ, Security Rules, màn hình khoá.

## Ngoài phạm vi
Giữ lượt ôn dở khi tắt hẳn app, ôn sớm từ chưa đến hạn ở App gợi ý, gộp hai từ trùng chữ thành một.
