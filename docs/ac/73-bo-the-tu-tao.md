# AC việc 73: Bộ thẻ tự tạo

Gộp từ bản của lead (31 mục) và bản của coder (44 mục), viết độc lập. Coder đã phản biện một lượt, các ý sửa đã nằm trong bản này. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

Từ dùng trong tài liệu:
- **Mặt trước / mặt sau**: `text` / `meaning` của thẻ.
- **Mới**: thẻ chưa được chấm lần nào. **Đến hạn**: đã học, chưa thuộc và ngày ôn ≤ hôm nay (giờ Việt Nam). **Còn nhớ**: đã học, không đến hạn (gồm cả Đã thuộc).
- **Chuẩn hoá trùng**: bỏ khoảng trắng đầu cuối, gộp khoảng trắng liền nhau, không phân biệt hoa thường. Áp dụng cho mọi chỗ so "trùng", "cùng/khác mặt sau" ở dưới.

## Chỗ hai bản khác nhau và cách chốt

| Điểm | Lead | Coder | Chốt |
|------|------|-------|------|
| Giới hạn độ dài thẻ | 200 / 500 / 500 | 80 / 120 / 200 | **200 / 500 / 500**: thẻ tự do hay chứa định nghĩa dài, rules hiện tại đã cho phép |
| Dấu tách khi nhập | tab, " - ", ":" | tab, ";", " - " | **tab → " - " → ":" → ";"**: ";" xếp cuối vì hay nằm trong nghĩa ("táo; trái táo") |
| Thẻ mới đến hạn khi nào | sau lần học đầu | ngay hôm tạo | **Sau lần học đầu**: nhập 500 thẻ không làm "Ôn hôm nay" và nhắc ôn nhảy lên 500 |
| XP khi học trong bộ | +2 thẻ mới hoặc đến hạn | 0 | **+2 chỉ khi thẻ đến hạn**: tạo thẻ mới hàng loạt không cày được XP, còn ôn đúng hạn vẫn có thưởng ở mọi màn |
| Nối từ khi quá ít thẻ | chỉ chặn bộ rỗng | cần ≥ 2 mặt sau khác nhau | **Theo coder** |

## Bộ thẻ
- **AC-1** Tab Từ vựng có mục "Bộ thẻ của tôi" mở danh sách bộ. Chưa có bộ nào thì hiện trạng thái trống và nút tạo.
- **AC-2** Tên bộ: bỏ khoảng trắng đầu cuối, dài 1–60 ký tự, không trùng bộ khác (chuẩn hoá trùng). Sai thì báo lỗi dưới ô và không lưu. Giữ nguyên tên của chính bộ đang sửa thì không báo trùng.
- **AC-3** Đổi tên không đổi thẻ và lịch ôn.
- **AC-4** Xoá bộ phải xác nhận, hộp xác nhận nêu số thẻ. Đồng ý thì bộ và mọi thẻ của nó biến khỏi danh sách, số đếm đến hạn và các phiên mở sau đó (phiên đang dở: AC-34). Bộ khác không đổi.
- **AC-5** Mỗi bộ hiện: tổng số thẻ, số thẻ mới, số thẻ đến hạn, số thẻ đã thuộc, và mức nhớ trung bình (%) của các thẻ đã học. Chưa học thẻ nào thì không hiện mức nhớ.

## Thẻ
- **AC-6** Mặt trước 1–200 ký tự, mặt sau 1–500, ví dụ tuỳ chọn ≤ 500 (đếm sau khi bỏ khoảng trắng đầu cuối). Sai ô nào báo ở ô đó. Ví dụ không bắt buộc chứa mặt trước.
- **AC-7** Trùng mặt trước với thẻ khác trong cùng bộ (chuẩn hoá trùng) thì báo lỗi. Trùng với bộ khác hoặc Sổ tay thì được phép, mỗi thẻ có lịch riêng.
- **AC-8** Sửa thẻ giữ nguyên lịch ôn.
- **AC-9** Xoá thẻ phải xác nhận; thẻ biến khỏi bộ, số đếm và các phiên mở sau đó.
- **AC-10** Bộ đủ 500 thẻ thì không thêm được nữa: nút thêm thẻ và nhập danh sách bị khoá kèm thông báo; tầng dữ liệu cũng từ chối thẻ thứ 501.

## Nhập danh sách
- **AC-11** Mỗi dòng một thẻ. Dấu tách chọn theo thứ tự ưu tiên: tab → gạch ngang có khoảng trắng hai bên (`-`, `–`, `—`) → `:` → `;`. Tách ở lần xuất hiện đầu tiên của dấu được chọn. Gạch nối liền ("well-known") và dấu phẩy không phải dấu tách. Không có ngoại lệ cho giờ hay URL: "10:30" tách ở ":", muốn giữ thì dùng tab hoặc " - ".
- **AC-12** Dòng tách bằng tab có cột thứ ba thì cột đó là câu ví dụ; các cột sau nữa bỏ qua.
- **AC-13** Dòng trống và dòng bắt đầu bằng `#`, kể cả sau khoảng trắng (chú thích trong file xuất của Anki) bỏ qua, không tính là lỗi. CRLF xử lý như LF.
- **AC-14** Dòng lỗi bị bỏ qua kèm số dòng (đếm từ 1, tính cả dòng trống) và một lý do: không có dấu tách, thiếu một mặt, quá dài, trùng. Dòng hợp lệ vẫn nhập được. Không cắt cụt nội dung.
- **AC-15** Trùng gồm: trùng thẻ đã có trong bộ và trùng dòng hợp lệ phía trên (kể cả dòng đã rơi vào phần dư).
- **AC-16** Chỉ nhận đến khi bộ đủ 500 thẻ; phần dư báo số lượng, không nằm trong danh sách lỗi.
- **AC-17** Thấy trước số thẻ sẽ thêm và các dòng bị bỏ trước khi xác nhận. Không có thẻ hợp lệ thì nút xác nhận bị khoá. Bấm xác nhận hai lần không tạo thẻ đôi.

## Học
- **AC-18** Flashcard, nối từ, gõ chữ chạy trên bộ tự tạo và dùng chung màn hình với phần Từ vựng. Với thẻ của bộ thì ẩn nút "Lưu vào sổ tay", và lời hướng dẫn nói "mặt trước/mặt sau" thay cho "từ tiếng Anh/nghĩa".
- **AC-19** Một phiên tối đa 20 thẻ của bộ, theo thứ tự: đến hạn (mức nhớ thấp trước) → mới → còn nhớ (chọn và xếp ngẫu nhiên). Trong nhóm mới, giữ thứ tự tạo/nhập.
- **AC-20** Bộ rỗng thì cả 3 chế độ bị khoá kèm lời nhắc. Nối từ cần ít nhất 2 mặt sau khác nhau; flashcard và gõ chữ chỉ cần 1 thẻ.
- **AC-21** Nối từ: mỗi vòng ≤ 5 cặp, không có hai thẻ cùng mặt sau trong một vòng; mọi thẻ của phiên đều xuất hiện đúng một lần. Chấm cả vòng như phần Từ vựng: không nhầm và không dùng gợi ý thì các thẻ trong vòng tính là nhớ, ngược lại tính là chưa nhớ.
- **AC-22** Flashcard: thẻ "chưa nhớ" quay lại cuối phiên đúng một lần.
- **AC-23** Gõ chữ: so bỏ hoa thường, dấu phụ, dấu câu ("đ" là chữ riêng, không coi là "d"). Thẻ khác trong bộ có cùng mặt sau thì gõ mặt trước của thẻ đó cũng đúng. Mặt trước chỉ gồm ký hiệu ("?!", "+") thì gõ y nguyên là đúng. Ô trống không bao giờ đúng.
- **AC-24** Xoay màn hình giữ: thẻ đang học, vị trí, mặt đang lật, chữ đang gõ, số đã nhớ, form đang mở, văn bản đang dán. Thẻ đã chấm không bị chấm lại.

## Lịch ôn và đường cong lãng quên
- **AC-25** Thẻ tạo hoặc nhập ở trạng thái Mới: hiện nhãn "Mới", không hiện % nhớ, không tính là đến hạn vào bất kỳ ngày nào.
- **AC-26** Chấm thẻ Mới: nhớ → mức 1, ôn lại sau 3 ngày; chưa nhớ → mức 0, ôn lại ngày mai (giống từ vựng mới).
- **AC-27** Chấm thẻ đến hạn: nhớ → lên một mức theo 1 → 3 → 7 → 14 ngày, nhớ ở mức 14 ngày → Đã thuộc (mức giữ nguyên 3); chưa nhớ → mức 0, ôn ngày mai.
- **AC-28** Chấm thẻ còn nhớ: nhớ → lịch không đổi; chưa nhớ → mức 0, ôn ngày mai.
- **AC-29** Chưa nhớ rồi gặp lại trong cùng phiên và nhớ → lịch vẫn là ngày mai (chấm theo lịch mới nhất trong database).
- **AC-30** Thẻ đến hạn của bộ tự hiện trong "App gợi ý" ở tab Ôn tập, trộn với thẻ khác theo mức nhớ tăng dần, và được tính trong số cần ôn ở Trang chủ và thông báo nhắc.
- **AC-31** Màn một bộ gợi ý việc nên làm: có thẻ đến hạn → ôn N thẻ sắp quên; không thì có thẻ mới → học thẻ mới; không thì cho biết ngày ôn gần nhất; tất cả đã thuộc → báo đã thuộc hết.
- **AC-32** Danh sách thẻ trong bộ: đến hạn (dễ quên nhất trước) → mới → còn nhớ (mức nhớ thấp trước). Thẻ đã học hiện % nhớ và ngày ôn tiếp theo.

## XP, xoá giữa phiên
- **AC-33** Chấm thẻ đến hạn +2 XP (nhớ hay chưa nhớ đều tính, như ôn tập hiện nay); thẻ mới và thẻ còn nhớ 0 XP. Áp dụng ở cả màn bộ thẻ lẫn tab Ôn tập. Chấm bất kỳ thẻ nào cũng giữ streak (khách không có XP và streak).
- **AC-34** Thẻ bị xoá trước khi được chấm thì việc chấm không làm thẻ sống lại, không có XP; phiên đi tiếp bình thường, kể cả sau khi xoay màn hình (không nhảy mất thẻ khác). Áp dụng cả cho thẻ Sổ tay.

## Dữ liệu, đồng bộ, khách
- **AC-35** Nâng từ database v4 lên v5 giữ nguyên dữ liệu cũ. Không có mạng vẫn tạo, sửa, xoá, học được.
- **AC-36** Bộ và thẻ đồng bộ theo tài khoản: bản có `updatedAt` lớn hơn thắng, bằng nhau thì mỗi bên giữ nguyên bản của mình; việc xoá cũng được đồng bộ.
- **AC-37** Máy chủ chưa có rules cho `decks` thì chỉ tên bộ chưa đồng bộ; mọi phần khác (kể cả thẻ trong bộ) vẫn đồng bộ, tên bộ được gửi sau khi rules được cập nhật. Trong lúc đó, máy khác thấy các thẻ này theo AC-41.
- **AC-38** Rules `users/{uid}/decks/{deckId}`: chỉ chủ tài khoản đọc/ghi; tên 1–60 ký tự; thừa trường, thiếu trường hoặc sai kiểu thì từ chối.
- **AC-39** Khách dùng đủ tính năng trên máy, bị xoá khi mở lại app; màn bộ thẻ nói rõ điều này. Mỗi tài khoản chỉ thấy bộ của mình.

## Không làm hỏng tính năng cũ
- **AC-40** Học 7.101 từ (nhanh và theo bài), ôn tập 2 nhánh, widget, màn hình khoá chạy như trước; test cũ pass.
- **AC-41** Thẻ của bộ không hiện trong Sổ tay, không tính vào số thẻ Sổ tay, không gây báo trùng. Thẻ mà máy này không có bộ tương ứng (bộ đã xoá ở máy khác, hoặc chưa đồng bộ về) thì hiện ở Sổ tay để không bị mất, tới khi bộ về; thẻ Mới ở đó ghi "chưa học" thay cho ngày ôn.
- **AC-42** Nhập 500 thẻ một lần ghi trong một transaction ở luồng nền.

## Làm rõ sau khi tester đọc AC

Tester chỉ có AC và chữ ký hàm, nêu 9 chỗ mơ hồ. Lead đã chốt ngay trong các mục AC-10, 11, 13, 15, 19, 23, 27, 36 và định nghĩa "Chuẩn hoá trùng" (dùng cho AC-20, 21, 23).

## Ngoài phạm vi
Ảnh/âm thanh trong thẻ, chia sẻ bộ, file `.apkg`, giới hạn thẻ mới mỗi ngày, thuật toán SM-2/FSRS, chuyển thẻ giữa Sổ tay và bộ.
