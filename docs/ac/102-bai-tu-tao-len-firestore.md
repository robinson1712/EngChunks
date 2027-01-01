# AC việc 102: Bài học của bạn lưu trên Firestore

Gộp từ bản của lead (19 mục) và bản của coder (52 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). Thay AC-23 của [việc 84](84-on-luyen-toan-dien-bai-hoc-cua-ban.md).

## Vì sao có việc này
Bài học tự tạo chỉ nằm trong Room (`my_lessons`, `my_words`), nên đổi máy là mất chữ, chỉ còn lịch ôn theo id. Nay bài nằm trên Firestore, đăng nhập là có lại. Code lưu bài trong Room bị gỡ.

## Từ dùng
- **Bài**: bài học tự tạo. **Máy chủ**: Firestore. Mất mạng thì đọc và ghi qua bộ nhớ đệm trên máy của chính Firestore.
- **Bài chờ**: bài còn trong Room của bản cũ, hoặc vừa dựng từ thẻ Sổ tay cũ, chưa có trên máy chủ. Mỗi bài một dòng JSON trong bảng `meta`.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Khách | giữ bài trong bộ nhớ | như lead, hoặc bắt đăng nhập | Lead: người học thấy y như trước, vì bài của khách vốn bị xoá mỗi lần mở app |
| Bài Sổ tay cũ đã xoá, đổi máy lại hiện | không nhắc | cần một dấu trên máy chủ | Coder: thêm trường `cardsMoved` vào hồ sơ |
| Câu Gemini ghi nền vào bài đã xoá ở máy khác | không nhắc | không được dựng lại bài | Coder |
| uid lấy lúc thao tác hay lúc tạo ViewModel | lúc tạo | lúc thao tác | Lead: mọi Store khác đều vậy và ViewModel dựng lại khi đổi tài khoản; ghi nhầm tài khoản thì rules chặn |
| Mất mạng, máy chưa từng tải bài | hiện "Đang tải…" | không khẳng định là chưa có bài | Coder: báo chưa tải được, có mạng thì tự hiện |

Coder phản biện 9 ý, đã đưa vào AC-9, 11, 16, 17, 19, 20. Hai ý không nhận:
- *Form sửa phải nạp bản từ máy chủ*: mọi đường vào form đều đi qua màn đang lắng nghe máy chủ (Trang chủ, Bài học của bạn), nên bộ nhớ đệm đã mới.
- *Ghi câu Gemini bằng transaction*: lệnh `update` của Firestore tự hỏng khi tài liệu không còn, đủ để không dựng lại bài; sửa trùng lúc thì theo AC-10.

## Lưu và đọc
- **AC-1** Khi người đã đăng nhập lưu bài thì `users/{uid}/lessons/{id bài}` có đúng `title`, `words` (mỗi từ `id`, `word`, `meaning`, `example`, `exampleVi`, đúng thứ tự đã nhập), `updatedAt`; không ghi bài vào Room.
- **AC-2** Khi đăng nhập cùng tài khoản trên máy khác thì mọi bài hiện lại đúng tên, từ, câu, thứ tự và id từ, không phải bấm gì thêm; lịch ôn đã đồng bộ khớp lại đúng từ.
- **AC-3** Khi bài vừa về tới máy thì danh sách Bài học của bạn, số cần ôn ở Trang chủ, Ôn tập và màn chọn từ tự tính lại.
- **AC-4** Khi xem danh sách thì bài có `updatedAt` lớn hơn xếp trước, bằng nhau thì theo id. Thêm câu cho từ không đổi `updatedAt`.
- **AC-5** Khi xoá bài thì tài liệu bị xoá, máy khác không còn bài đó.
- **AC-6** Khi tài liệu hỏng (thiếu tên, thiếu danh sách từ) thì bỏ qua bài đó; một từ hỏng (thiếu id, từ hoặc nghĩa) thì bỏ từ đó; không crash. Từ lặp id ở hai bài thì chỉ tính một lần trong bộ từ.

## Mất mạng và hai máy
- **AC-7** Khi mất mạng mà lưu hoặc xoá bài thì xong ngay, danh sách đổi ngay; tắt app mở lại vẫn còn; có mạng lại thì tự gửi.
- **AC-8** Khi máy đã từng tải bài thì mất mạng vẫn mở, sửa, luyện, Ôn tập và màn hình khoá dùng được.
- **AC-9** Khi chưa biết có bài hay không thì hiện "Đang tải…". Khi mất mạng và máy chưa có bài nào thì báo chưa tải được bài, không báo "Chưa có bài học nào"; có mạng lại thì bài tự hiện. Không màn nào và không việc nền nào chờ mạng vô hạn: Firestore báo mất mạng (chậm nhất khoảng 10 giây) thì dùng những gì máy đang có.
- **AC-10** Khi hai máy sửa cùng một bài thì bản tới máy chủ sau thắng cả bài, không trộn từ; sửa hai bài khác nhau thì giữ cả hai.
- **AC-11** Khi máy chủ từ chối đọc hoặc ghi bài (ví dụ chưa đưa rules mới lên) thì không crash, bài chờ vẫn hiện, dòng "Đồng bộ dữ liệu" ở Hồ sơ hiện lỗi, XP và lịch ôn vẫn đồng bộ. Bài mới bị từ chối thì giữ lại thành bài chờ.

## Bài đang có trong Room
- **AC-12** Khi nâng từ Room v11 thì bảng `my_lessons`, `my_words` không còn; mỗi bài của tài khoản đã đăng nhập thành một bài chờ đủ id, tên, `updatedAt`, từ theo thứ tự và câu; bài của khách bỏ; bảng khác giữ nguyên. Nâng từ v5, v6, v10 vẫn chạy.
- **AC-13** Khi còn bài chờ thì bài hiện và dùng được như bài thường, kể cả khi mất mạng. Bài trên máy chủ cùng id thì bản máy chủ được dùng.
- **AC-14** Khi đồng bộ được thì bài chờ của đúng tài khoản đang đăng nhập lên máy chủ, không cần thao tác; bài chờ của tài khoản khác giữ nguyên tới khi họ đăng nhập.
- **AC-15** Khi chọn phần cần gửi: bài có id đã có trên máy chủ thì không gửi; từ có id đã nằm trong một bài trên máy chủ thì bỏ khỏi bản gửi; bài không còn từ nào thì không gửi.
- **AC-16** Khi máy chủ xác nhận (hoặc đã có sẵn theo AC-15) thì mới xoá bài chờ; thay đổi còn nằm trong hàng đợi của Firestore chưa tính là máy chủ đã có. Mất mạng, tắt app giữa chừng hay bị từ chối thì lần sau làm tiếp, không nhân đôi.
- **AC-17** Khi người học sửa bài chờ thì bản sửa được giữ, bản chờ không đè lên, kể cả khi bản sửa chưa gửi xong. Khi xoá bài chờ thì nó không sống lại.

## Thẻ Sổ tay cũ
- **AC-18** Khi chuyển thẻ từ SharedPreferences đời đầu hoặc từ `users/{uid}/cards` thì kết quả như AC việc 90, bài mới là bài chờ rồi lên máy chủ. Từ đã có trong bài trên máy chủ hoặc bài chờ thì không tạo thêm.
- **AC-19** Khi đọc `users/{uid}/cards` hoặc bài từ bộ nhớ đệm thì chưa chuyển, lần sau làm lại. Thẻ trong SharedPreferences thành bài chờ ngay cả khi mất mạng, từ trùng được lọc lúc gửi (AC-15).
- **AC-20** Khi một máy đã chuyển thẻ (kể cả chuyển từ bản app trước) và đã gửi hết bài chờ thì hồ sơ có `cardsMoved: true`; máy khác (hoặc cài lại app) thấy dấu đó thì không đọc thẻ nữa, nên từ đã xoá không hiện lại.

## Từ đã chọn, câu Gemini, khách
- **AC-21** Khi xoá bài hoặc bỏ từ khỏi bài thì từ đó ra khỏi danh sách tự chọn để ôn của tài khoản này; từ khác giữ nguyên. Bài chưa tải được thì danh sách tự chọn không bị xoá.
- **AC-22** Khi Gemini viết xong câu thì chỉ ghi vào từ còn trong bài, chữ chưa đổi và chưa có câu; câu trống thì không ghi; không dựng lại bài đã xoá ở máy khác.
- **AC-23** Khi là khách thì tạo, sửa, xoá, luyện được; bài chỉ ở bộ nhớ, mất khi app khởi động lại như trước, không chuyển sang tài khoản khi đăng nhập.
- **AC-24** Khi đổi tài khoản thì không thấy bài của tài khoản kia, kể cả lúc mất mạng; thay đổi chưa gửi của tài khoản cũ được gửi khi họ đăng nhập lại.
- **AC-25** Lượt học dở, Ôn luyện toàn diện, XP, streak, lịch sử (không giữ lời đọc) như trước.

## Security Rules
- **AC-26** Khi chủ tài khoản đọc, tạo, sửa, xoá `lessons` của mình thì được; người khác, admin, người chưa đăng nhập thì bị từ chối.
- **AC-27** Khi tài liệu có trường lạ, thiếu trường, sai kiểu, tên rỗng hoặc quá 60 ký tự, không có từ nào hoặc quá 50 từ thì bị từ chối. Bài đúng giới hạn của form thì được nhận; bài Sổ tay cũ có từ 200 và nghĩa 500 ký tự cũng được nhận.
- **AC-28** Khi chủ tài khoản ghi `cardsMoved` là true/false thì được, kiểu khác thì bị từ chối. Luật khác không đổi.

## Mã nguồn và tài liệu
- **AC-29** Không còn `MyLessonStore`, `MyLessonEntity`, `MyWordEntity`, truy vấn `my_lessons`/`my_words` trong DAO, `clearMyLessons`, `clearMyWords`; tên bảng chỉ còn trong migration và schema. Room lên v12.
- **AC-30** Comment và tài liệu không còn nói bài tự tạo chỉ ở trên máy; ghi rõ phải đưa rules lên trước khi cài bản app mới.

## Ngoài phạm vi
Đồng bộ từ tự chọn để ôn, lượt học dở, số lần sai; trộn hai bản sửa theo từng từ; chuyển bài của khách vào tài khoản; xoá `users/{uid}/cards`; sửa giới hạn độ dài của form.
