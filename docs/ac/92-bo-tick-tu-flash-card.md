# AC việc 92: Bỏ tick từ không muốn học trong Flash card

Gộp từ bản của lead (14 mục) và bản của coder (18 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
Nối từ, Gõ chữ, Lật thẻ luôn bắt học hết mọi từ của bài (10 từ với bài chủ đề, tới 50 từ với bài tự tạo), kể cả từ người học đã biết hoặc chưa muốn học.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Bài có 3 từ trở xuống | không hiện ô tick | hiện ô tick nhưng không bỏ được | Lead: ô tick không bao giờ đổi được thì chỉ gây rối |
| Cụm nằm ở hai bài | bỏ ở một bài là bỏ ở cả hai | mỗi bài riêng | Coder: người học bỏ tick khi đang nhìn một bài cụ thể |
| Nối từ khi chọn 6 từ | chuyển bớt một từ thành 4+2 | chia đều 3+3 | Coder: các vòng dài gần bằng nhau, luật cũng gọn hơn |

## Chọn từ
- **AC-1** Khi mở một bài có từ 4 từ trở lên (bài của chủ đề hoặc bài tự tạo) thì mỗi từ có một ô tick, tất cả tick sẵn; không đụng gì mà vào luyện thì học đủ từ như cũ.
- **AC-2** Khi chạm vào một dòng (ô tick hoặc phần chữ) thì từ đó đổi giữa tick và bỏ tick; khi có từ bị bỏ thì ở dòng phụ đầu trang, phần "10 từ" thành "Học 7/10 từ", phần sau (tên bài) giữ nguyên.
- **AC-3** Khi chỉ còn đúng 3 từ được tick mà bỏ thêm một từ thì từ đó vẫn tick và app báo cần giữ ít nhất 3 từ; tick lại từ khác vẫn được.
- **AC-4** Khi bài chỉ có 1–3 từ thì không có ô tick, cách luyện nào cũng dùng đủ từ của bài như cũ (bài 1–2 từ không bị chặn học).
- **AC-5** Khi có từ bị bỏ tick thì có nút "Chọn tất cả"; bấm thì mọi từ được tick lại.

## Lượt luyện
- **AC-6** Khi vào Lật thẻ thì chỉ có thẻ của từ được tick, số thẻ và tổng kết tính theo số đó; thẻ "Chưa nhớ" gặp lại cuối lượt như cũ.
- **AC-7** Khi vào Gõ chữ thì chỉ hỏi từ được tick, "Từ i/N" và "Bạn nhớ x/N" tính theo số đó; gõ một từ khác cùng nghĩa, kể cả từ đã bỏ tick, vẫn đúng như cũ.
- **AC-8** Khi vào Nối từ thì mỗi từ được tick nằm ở đúng một vòng, mỗi vòng tối đa 5 cặp và không có hai từ trùng nghĩa.
- **AC-9** Khi các nghĩa đều khác nhau thì số vòng là ít nhất có thể và số cặp giữa các vòng chênh nhau tối đa 1 (6 từ: 3+3; 7 từ: 4+3; 10 từ: 5+5; 11 từ: 4+4+3), nên không có vòng chỉ 1 cặp khi học từ 2 từ trở lên. Áp dụng cả khi không bỏ từ nào.
- **AC-10** Khi một từ bị bỏ tick thì lượt luyện không ghi gì cho nó: lịch ôn và trạng thái đã học, đã thuộc giữ nguyên, đến hạn vẫn hiện ở Ôn tập; số "x/N từ" ở danh sách bài và chủ đề vẫn tính trên mọi từ của bài.

## Giữ lựa chọn
- **AC-11** Khi từ màn luyện về bài (nút lùi, nút lùi hệ thống hoặc "Xong"), hoặc ra danh sách hay sang tab khác rồi mở lại bài, thì các ô tick giữ nguyên.
- **AC-12** Khi bỏ tick ở một bài thì bài khác không bị ảnh hưởng, kể cả bài có cùng cụm đó.
- **AC-13** Khi xoay màn hình hoặc hệ thống huỷ app đang ở nền rồi khôi phục, ở màn bài hay giữa lượt luyện, thì ô tick giữ nguyên và lượt đang dở vẫn đúng bộ từ, đúng vị trí.
- **AC-14** Khi người dùng tự đóng app (vuốt khỏi danh sách gần đây) rồi mở lại, hoặc đổi tài khoản, thì mọi bài về tick tất cả.

## Bài bị sửa
- **AC-15** Khi sửa bài tự tạo thì từ mới thêm được tick sẵn, từ đã bỏ tick mà chỉ sửa nội dung vẫn bỏ tick, từ bị xoá không còn tính vào số từ sẽ học.
- **AC-16** Khi bài thay đổi (xoá từ, đồng bộ nội dung) làm số từ được tick còn dưới 3 thì mọi từ của bài được tick lại; bỏ tick tiếp thì tính từ trạng thái đó.

## Không làm hỏng tính năng cũ
- **AC-17** Khi dùng "Ôn luyện toàn diện" của bài tự tạo thì như cũ, không phụ thuộc ô tick: bước đầu của nó đã là chọn 3–6 cụm.
- **AC-18** Bài học ở Trang chủ và Ôn tập không đổi; không đổi cấu trúc Room, Firestore và Security Rules.

## Ngoài phạm vi
Nhớ lựa chọn qua lần mở app sau hoặc giữa các máy; bỏ từ giữa lượt đang học; nút bỏ tick tất cả; ô tick ở danh sách bài và danh sách chủ đề.
