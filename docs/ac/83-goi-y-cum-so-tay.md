# AC việc 83: Gợi ý cụm từ bằng Gemini khi thêm thẻ Sổ tay

> Hết hiệu lực: Sổ tay đã bỏ ở [việc 90](90-bo-so-tay.md). Gợi ý cụm từ cho Bài học của bạn theo việc 80.

Gộp từ bản của lead (14 mục) và bản của coder (13 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

Coder đã phản biện một lượt (AC-3, 4, 7, 13, 14, 17 sửa theo góp ý). Hai bản khác nhau một chỗ: lead cho gợi ý cả khi **Sửa thẻ**, coder thì không. Chọn theo coder: yêu cầu là "khi thêm thẻ", và thay cụm của thẻ cũ bằng cụm khác thì cụm mới mang theo lịch ôn của cụm cũ.

## Lúc nào hỏi
- **AC-1** Khi đang Thêm thẻ và ngừng gõ ô "Cụm từ" 1 giây thì ngay dưới ô hiện "Đang tìm cụm từ…", rồi tối đa 6 cụm kèm nghĩa. Chưa đủ 1 giây thì chưa hỏi.
- **AC-2** Khi chữ đang gõ có dưới 2 ký tự, không có chữ cái nào hoặc dài quá 80 ký tự thì không hỏi, gợi ý đang hiện biến mất và lượt đang chờ bị huỷ.
- **AC-3** Khi gõ sang từ khác thì gợi ý của từ cũ biến mất ngay, lượt đang chờ hoặc đang hỏi bị huỷ, kết quả của từ cũ không bao giờ hiện ra.
- **AC-4** Khi chữ sau khi chuẩn hoá (`Vocab.normalize`: bỏ hoa/thường, dấu câu, khoảng trắng thừa) không đổi thì không hỏi lại và gợi ý đang hiện giữ nguyên. Từ đã lấy được gợi ý trong lần mở app này thì hiện lại không chờ 1 giây, kể cả khi mất mạng.
- **AC-5** Khi Sửa thẻ thì không hỏi, không hiện gợi ý hay câu báo nào về khoá.

## Cụm nào được gợi ý
- **AC-6** Cụm đã có ở một thẻ trong sổ tay thì không được gợi ý, kể cả khi khác hoa/thường, dấu câu.
- **AC-7** Cụm thuộc các chủ đề người học đang thấy thì không được gợi ý, giống Bài học của bạn: học bài đó thì app tự thêm thẻ, gợi ý ở đây sẽ thành hai thẻ trùng.
- **AC-8** Khi không còn cụm nào thì hiện "Không có cụm nào để gợi ý cho từ này."

## Chọn một cụm
- **AC-9** Khi bấm một cụm thì "Cụm từ" và "Nghĩa" được thay bằng cụm và nghĩa đó (kể cả khi Nghĩa đã gõ tay), gợi ý biến mất, con trỏ sang ô "Nghĩa" và không hỏi thêm lượt nào.
- **AC-10** Khi bấm một cụm thì "Câu ví dụ" và "Chủ đề" giữ nguyên; thẻ chỉ được lưu khi bấm Lưu và vẫn qua các luật kiểm tra cũ.

## Hộp thoại
- **AC-11** Khi đóng hộp thoại (Hủy, Lưu, bấm ra ngoài, Back) thì lượt đang chờ hoặc đang hỏi bị huỷ; mở lại Thêm thẻ thì không thấy gợi ý cũ.
- **AC-12** Khi xoay màn hình thì giữ nội dung đang nhập và gợi ý đang hiện, không hỏi thêm lượt nào.
- **AC-13** Khi bàn phím đang mở mà gợi ý hiện ra ở màn hình dọc thì thấy được cả ô "Cụm từ" lẫn hàng gợi ý, và vẫn bấm được Hủy/Lưu. Màn hình ngang thì cuộn tới được.

## Khi không lấy được gợi ý
- **AC-14** Khoá hỏng, hết lượt, mất mạng, lỗi khác: hiện đúng câu báo như ở Bài học của bạn, kèm nút "Thử lại" để hỏi lại ngay đúng từ đó. Chưa có khoá thì chỉ hiện câu hướng dẫn dán khoá, không có nút.
- **AC-15** Khi đang tìm hoặc gặp lỗi thì vẫn tự nhập và Lưu được.

## Không làm hỏng tính năng cũ
- **AC-16** Gợi ý ở Bài học của bạn không đổi, gồm cả việc xoá dòng đang có gợi ý thì gợi ý mất, còn xoá dòng khác thì gợi ý giữ nguyên.
- **AC-17** Hộp thoại "Dán khoá Gemini", dòng "Khoá Gemini" trong Hồ sơ và README nói rõ chữ gõ khi thêm thẻ Sổ tay cũng được gửi tới Google.
- **AC-18** Không đổi cấu trúc database, đồng bộ và Security Rules.

## Ngoài phạm vi
Tự điền câu ví dụ, tự chọn chủ đề, gợi ý khi sửa thẻ.
