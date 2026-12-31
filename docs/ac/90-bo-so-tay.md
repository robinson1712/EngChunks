# AC việc 90: Bỏ Sổ tay

Gộp từ bản của lead (20 mục) và bản của coder (29 mục), viết độc lập; coder phản biện một lượt (AC-4, 20, 22, 23 sửa theo góp ý). Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). AC 83 và 87 hết hiệu lực; phần nói về thẻ Sổ tay ở AC 82, 84, 86, 88 thay bằng file này. Luật lịch ôn của việc 88 (AC-8 tới AC-22, AC-33, AC-36 tới AC-43) giữ nguyên.

## Vì sao có việc này
Sổ tay trùng với Bài học của bạn (tự thêm từ) và Ôn tập (nhắc ôn). Bỏ cả màn hình, code và bảng `cards`, nhưng người đang dùng không mất tiến độ hay từ đã tự nhập.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Thẻ người học tự thêm | chuyển thành bài trong Bài học của bạn | bỏ hẳn | Lead: đây là dữ liệu tự nhập, xoá rồi không lấy lại được; việc 81 cũng chuyển chứ không xoá |
| Đọc thẻ cũ trên máy chủ | một lần cho mỗi tài khoản trên mỗi máy | mỗi lần đồng bộ, chỉ khi từ chưa có tiến độ | Lead: đỡ một lượt đọc mỗi lần đồng bộ, và bài đã xoá không hiện lại |
| Dữ liệu SharedPreferences đời đầu | không nhắc | nhập thành tiến độ | Coder |

## Từ dùng
- **Thẻ**: dòng của bảng `cards` hoặc `users/{uid}/cards`. **Tiến độ**: dòng của `vocab_progress` hoặc `users/{uid}/vocab`.
- **Số của thẻ**: `VocabIds.ofCard(id thẻ)`. Từ 2^30 trở lên là cụm chủ đề hoặc từ trong bài tự tạo, nhỏ hơn là thẻ tự thêm và thẻ của các bộ cũ.

## Giao diện
- **AC-1** Khi mở app thì thanh dưới còn 4 tab: Trang chủ, Flash card, Ôn tập, Hồ sơ. Mục Luyện tập ở Trang chủ còn 2 ô Flash card và Ôn tập, chia đều chiều ngang.
- **AC-2** Khi xem bảng từ của một bài, Lật thẻ hoặc Gõ chữ thì không còn cột hay nút lưu.
- **AC-3** Khi đọc chữ ở mọi màn, hộp thoại và thông báo thì không còn "sổ tay", trừ tên bài ở AC-15. Câu nói dữ liệu nào gửi tới Google vẫn đúng và đủ cho Bài học của bạn.
- **AC-4** Khi khôi phục màn cũ của Sổ tay (`Notebook`, `CardPick|…`, lượt học `Match|notebook|…`) thì về Trang chủ; màn Flash card đang mở thẻ (`Deck`, `VocabFlash`, `VocabMatch`, `VocabTyping` với `cards:…`) thì về màn Flash card. Không màn cũ nào làm app crash.

## Học và ôn
- **AC-5** Khi học xong bài chủ đề thì mỗi cụm đã chọn được ghi vào tiến độ, chưa có dòng thì tạo: đã trả lời thì theo kết quả (kể cả AC-17 việc 88), chưa trả lời mà là từ mới thì mức 0, mai ôn, chưa trả lời mà đã có lịch thì giữ nguyên.
- **AC-6** Khi một cụm hoặc một từ tự tạo có tiến độ thì màn chọn cụm hiện "✓ Đã học", kể cả khi tiến độ vừa đồng bộ về.
- **AC-7** Ôn tập, số cần ôn, Chọn từ, màn hình khoá và nhắc học chỉ gồm cụm của chủ đề đang hiện và từ trong Bài học của bạn. Từ hết nội dung thì không hỏi, không đếm, nhưng tiến độ vẫn giữ để dùng lại khi nội dung hiện lại.
- **AC-8** Khi màn hình khoá đang giữ một từ không còn thì lần đổi từ kế tiếp sang từ khác, không crash, không ghi lịch.

## Dữ liệu cũ (Room v10 lên v11), mỗi tài khoản chuyển riêng
- **AC-9** Khi thẻ có lịch thì lịch chuyển thành tiến độ của từ tương ứng, giữ đủ mức, ngày ôn, đã thuộc, số lần sai, lúc sai, ngày bắt đầu mức.
- **AC-10** Khi từ có cả thẻ và tiến độ thì chọn một bên theo AC-3 việc 88: bên đã có kết quả (mức > 0, đã thuộc hoặc còn lần sai) thắng bên ở vạch xuất phát; cùng loại thì bên có ngày trả lời gần nhất muộn hơn; cùng ngày thì bên ghi sau; ghi cùng lúc thì bên đến hạn sớm hơn. Đổi chỗ hai bên không đổi lịch được chọn.
- **AC-11** Lúc ghi của tiến độ sau khi chuyển: chưa có tiến độ thì giữ lúc ghi của lịch được chọn; thẻ thắng thì là lúc ghi của thẻ, nhưng ít nhất lớn hơn lúc ghi của tiến độ cũ 1; tiến độ thắng hoặc hai lịch giống nhau thì dòng tiến độ không đổi. Nhờ vậy bản mới được đẩy lên máy chủ, còn máy lâu không dùng không đè bản mới hơn của máy khác.
- **AC-12** Khi thẻ đã xoá thì bỏ hẳn: không tạo tiến độ, không thêm từ. Tiến độ có sẵn giữ nguyên.
- **AC-13** Khi thẻ chưa học lần nào (ngày ôn 9999-12-31) thì không tạo tiến độ từ thẻ đó; nội dung vẫn theo AC-15.
- **AC-14** Khi id từ của thẻ (AC-16) là cụm chủ đề, hoặc là từ đang có trong Bài học của bạn, thì chỉ chuyển lịch, không thêm từ. Chữ người học đã sửa trên thẻ bỏ theo thẻ.
- **AC-15** Các thẻ còn lại (tự thêm, bộ thẻ cũ, từ đã gỡ khỏi bài tự tạo) chuyển thành bài "Từ trong Sổ tay cũ" trong Bài học của bạn, giữ cụm, nghĩa, câu và thứ tự thẻ; quá 50 từ thì chia nhiều bài, các bài sau tên có thêm " (2)", " (3)"… Không có thẻ nào như vậy thì không tạo bài. Nội dung không được sửa hay cắt: dòng nào trùng từ hoặc câu không dùng được thì form báo khi người học sửa bài.
- **AC-16** Id từ ở AC-15 tính cố định từ id thẻ: số của thẻ từ 2^30 trở lên thì giữ, nhỏ hơn thì đưa vào khoảng của từ tự tạo. Cùng một thẻ trên hai máy ra cùng một id; chuyển lại lần nữa thì chỉ chuyển lịch (AC-14).
- **AC-17** Khi một thẻ ở AC-15 đang được chọn để ôn thì từ mới vẫn được chọn, giữ thứ tự.
- **AC-18** Khi đang dở lượt học thẻ Sổ tay thì lượt đó bị bỏ; lượt dở của bài chủ đề và bài tự tạo giữ nguyên.
- **AC-19** Khi nâng xong thì bảng `cards` không còn, các bảng khác không mất dữ liệu. Nâng thẳng từ các bản cũ hơn v10 cũng chạy được.
- **AC-20** Khi máy còn thẻ trong SharedPreferences đời đầu chưa nhập thì nhập theo AC-9 tới AC-16, sau khi đã nhập tiến độ đời đầu. Thẻ này không có lúc ghi nên tính là 0, để không đè tiến độ mới hơn trên máy chủ.

## Đồng bộ Firestore
- **AC-21** App không ghi và không xoá gì trong `users/{uid}/cards`. Security Rules không đổi, để bản app cũ vẫn đồng bộ được.
- **AC-22** Khi đồng bộ lần đầu của một tài khoản trên máy thì đọc `users/{uid}/cards` một lần, gộp với tiến độ (sau khi đã gộp với `vocab` trên máy chủ) theo AC-9 tới AC-16, rồi đẩy tiến độ mới lên. Cài lại app hoặc đổi máy vẫn giữ lịch ôn. Các lần sau không đọc nữa. Thẻ đã có trên máy lúc nâng cấp (kể cả thẻ đã xoá) thì lần đọc này chỉ gộp lịch, không thêm từ, để từ người học đã xoá không hiện lại.
- **AC-23** Khi thẻ đọc ra từ bộ nhớ đệm (mất mạng) thì chưa chuyển và chưa tính là đã đọc, lần sau đọc lại. Dấu "đã đọc" ghi cùng transaction với dữ liệu chuyển được; lỗi lúc đẩy lên thì lần sau đẩy bù như tiến độ thường.

## Giữ nguyên
- **AC-24** Flash card, Bài học của bạn, Ôn luyện toàn diện của bài tự tạo, XP, streak, lịch sử, điểm, bảng xếp hạng như cũ.
- **AC-25** Trong mã nguồn chính không còn màn, store, DAO, entity, route hay nút của Sổ tay; chỉ còn phần đọc dữ liệu cũ cho AC-9 tới AC-23.

## Ngoài phạm vi
Xoá dữ liệu thẻ trên máy chủ; cách bỏ một từ khỏi lịch ôn (trước đây là xoá thẻ); đồng bộ bài tự tạo giữa các máy; thẻ mà máy còn chạy bản cũ ghi thêm sau khi máy này đã đọc xong.
