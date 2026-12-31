# AC việc 85: Giới hạn số lần sai trong Flash card

Gộp từ bản của lead (18 mục) và bản của coder (18 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

Hai bản khác nhau một chỗ: gõ sai thì lead cho tự sang từ tiếp theo, coder cho người học tự bấm. Chọn tự sang vì yêu cầu là "gõ chữ sai là qua từ tiếp theo", nhưng hiện đáp án 2 giây trước để kịp đọc, và vẫn có nút để sang ngay.

## Nối từ (Flash card)
- **AC-1** Khi nối sai lần 1, 2 hoặc 3 trong một vòng thì các cặp đã nối đúng giữ nguyên, số lần nhầm tăng 1.
- **AC-2** Khi nối sai lần 4 thì mọi cặp đã nối đúng của vòng đó trở về chưa nối, thanh tiến độ về 0, số lần nhầm là 4.
- **AC-3** Khi sai lần 5, 6, … thì mỗi lần sai đều xoá các cặp đã nối đúng tới lúc đó; số lần nhầm tăng tiếp, không đếm lại từ đầu.
- **AC-4** Khi các cặp bị xoá thì hai ô vừa nối sai vẫn đỏ trong chốc lát, không ô nào đang được chọn, các ô không đổi chỗ và nối lại được ngay. Vòng không bị trượt, không tự kết thúc.
- **AC-5** Dòng dưới cùng cho biết đã nhầm mấy lần trên 3 lần được phép; ở lần 3 báo trước là sai nữa sẽ phải nối lại từ đầu; từ lần 4 báo mỗi lần sai đều phải nối lại từ đầu.
- **AC-6** Khi chạm ô đã nối đúng hoặc chạm ô nghĩa lúc chưa chọn từ thì không tính là sai và không xoá gì. Hai từ trùng nghĩa thì chạm ô nghĩa nào cũng tính là nối đúng (`meaningOwner`, việc 84).
- **AC-7** Khi xoay màn hình thì giữ số lần nhầm và các cặp đang nối, kể cả khi vừa bị xoá; lần sai kế tiếp tính theo số cũ.
- **AC-8** Khi sang vòng mới thì số lần nhầm về 0; các vòng đã xong không bị ảnh hưởng.
- **AC-9** Khi nối xong một vòng từng bị xoá thì vòng đó được ghi ôn đúng một lần là "chưa nhớ" và không tính vào số vòng không nhầm.

## Gõ chữ (Flash card)
- **AC-10** Khi bấm "Kiểm tra" (hoặc Done trên bàn phím) mà sai thì không được gõ lại từ đó: ô nhập khoá, gợi ý và nút "Hiện đáp án" ẩn, hiện "Chưa đúng" kèm đáp án.
- **AC-11** Khi đã hiện đáp án của từ gõ sai được 2 giây thì tự sang từ tiếp theo; bấm "Từ tiếp theo" thì sang ngay.
- **AC-12** Khi sai ở từ cuối thì cũng như vậy và sang màn "Hoàn thành".
- **AC-13** Từ gõ sai được ghi ôn đúng một lần là "chưa nhớ", không cộng vào số từ nhớ; từ kế tiếp có ô nhập trống, không còn báo lỗi hay gợi ý của từ cũ.
- **AC-14** Khi gõ đúng (kể cả khác hoa/thường hoặc là từ khác cùng nghĩa) thì như cũ: báo "Chính xác", chờ bấm "Từ tiếp theo"; chỉ tính là nhớ khi không dùng gợi ý.
- **AC-15** Khi bấm "Hiện đáp án" thì như cũ: hiện đáp án, tính là chưa nhớ, chờ bấm "Từ tiếp theo", không tự sang.
- **AC-16** Khi ô nhập trống hoặc chỉ có khoảng trắng thì "Kiểm tra" và Done không làm gì.
- **AC-17** Khi xoay màn hình lúc đang hiện đáp án của từ gõ sai thì vẫn khoá ô nhập, vẫn hiện đáp án rồi tự sang, không ghi ôn hai lần.
- **AC-18** Khi bấm nhanh hai lần, hoặc bấm "Từ tiếp theo" đúng lúc app tự sang, thì mỗi từ chỉ được ghi một lần, không nhảy qua từ chưa làm và không crash. Bấm trễ "Từ tiếp theo" ngay sau khi app tự sang thì không bị tính là bấm "Hiện đáp án" của từ mới (hai nút cùng chỗ).

## Không đổi
- **AC-19** Trò "Nối cụm với nghĩa" trong bài học chủ đề và Ôn luyện toàn diện giữ luật cũ: sai lần thứ 4 là trượt bài, 0 điểm, tự chuyển tiếp; không xoá cặp và không có dòng báo mới.
- **AC-20** Không đổi database, đồng bộ và lịch ôn.

## Ngoài phạm vi
Cho phép sai chính tả nhỏ, xếp từ gõ sai xuống cuối phiên, chấm điểm cho Flash card.
