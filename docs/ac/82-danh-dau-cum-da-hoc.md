# AC việc 82: Đánh dấu cụm đã học ở màn "Chọn cụm muốn học"

> Sổ tay đã bỏ ở [việc 90](90-bo-so-tay.md): "đã học" chỉ còn tính theo tiến độ của từ, AC-5 không còn.

> Đã thay một phần bởi [việc 88](88-moi-tu-mot-lich-on.md), bộ luật lịch ôn chung: AC-1 (đã học = từ có lịch ở bất kỳ đâu).

Gộp từ bản của lead (11 mục) và bản của coder (12 mục), viết độc lập; hai bản không có điểm nào trái nhau. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Thế nào là "đã học"
- **AC-1** Cụm là đã học khi tài khoản hiện tại có thẻ sổ tay chưa xoá id `chunk-<id cụm>`, hoặc có tiến độ Flash card với khoá `VocabIds.ofChunk(id cụm)`. Không có cả hai thì là chưa học.
- **AC-2** Chỉ xét các cụm của bài đang mở: thẻ và tiến độ của cụm khác, của từ tự thêm không làm cụm nào thành đã học.
- **AC-3** Khi học xong một bài (kể cả bỏ qua trò chơi hoặc bài nói) thì mọi cụm đã chọn trong bài thành đã học, ở mọi bài có chứa cụm đó, không cần mở lại app. Bỏ dở giữa chừng thì không cụm nào đổi.
- **AC-4** Khi luyện cụm ở phần Flash card, trả lời đúng hay sai, thì cụm thành đã học.
- **AC-5** Khi xoá thẻ khỏi Sổ tay mà cụm chưa có tiến độ Flash card thì cụm trở lại chưa học; còn tiến độ thì vẫn là đã học.

## Hiển thị
- **AC-6** Thẻ của cụm đã học có nhãn xanh lá "✓ Đã học" trong phần chữ; cụm chưa học không có nhãn.
- **AC-7** Vòng tròn bên trái, viền và nền thẻ chỉ nói về việc đang chọn: cụm đã học mà chưa chọn vẫn có vòng tròn rỗng, cụm đã học đang được chọn thì hiện cả hai dấu.
- **AC-8** Nhãn đọc rõ ở chế độ sáng và tối, trên cả nền thường và nền đang chọn.
- **AC-9** Chưa đọc xong dữ liệu thì màn hiện không nhãn và vẫn chọn được; đọc xong thì nhãn tự hiện, không mất các cụm đang chọn.

## Không làm hỏng tính năng cũ
- **AC-10** Cụm đã học vẫn chọn được và tính vào 3–6 cụm như cụm khác. Mở màn không tự chọn cụm nào; thứ tự danh sách, dòng đếm và nút loa không đổi.
- **AC-11** Nhãn chỉ theo dữ liệu của tài khoản đang dùng. Khách thấy nhãn cho tới khi dữ liệu khách bị xoá ở lần mở app sau.
- **AC-12** Không đổi cấu trúc database, đồng bộ và Security Rules.

## Đã biết và chấp nhận
Cụm chỉ mới bấm "Lưu" vào sổ tay ở phần Flash card, chưa học, cũng hiện "Đã học": thẻ đó dùng chung id với thẻ của bài học nên không phân biệt được nếu không lưu thêm dữ liệu.

## Ngoài phạm vi
Lọc hoặc sắp xếp theo đã học, đếm "x/y đã học", hiện mức nhớ, đánh dấu ở màn khác.
