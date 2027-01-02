# AC việc 109: Xem danh sách từ cần ôn và bỏ tick từ chưa muốn ôn

Gộp từ bản của lead (13 mục) và bản của coder (34 mục), viết độc lập. Nối tiếp [việc 108](108-on-tap-nhieu-tro.md). Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
Thẻ App gợi ý chỉ hiện 5 từ dù có 37 từ đến hạn, và lượt ôn luôn lấy từ trên xuống. Người học muốn xem đủ các từ cần ôn và chọn ôn từ nào.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Nút mở màn | "Xem và chọn từ ({k}/{n})" | "Xem danh sách {n} từ cần ôn" và thêm dòng "Đang chọn {k}/{n}" | Lead: một chỗ nói đủ cả hai |
| Bỏ hết từ | ẩn các nút cách ôn | nút khoá "Chưa chọn từ nào để ôn" | Coder: giống nút khoá "Chưa đến lúc ôn" |
| Từ bỏ tick hết đến hạn rồi đến hạn lại | tick lại | vẫn bỏ tick | Coder: đơn giản hơn, màn Ôn tập có ghi số đang chọn |
| Chọn tất cả, bỏ chọn tất cả | một nút đổi chữ | hai nút | Lead: gọn hơn |
| Dáng mỗi dòng | như màn Chọn từ | như bảng từ Flash card | Lead: cùng tab Ôn tập, từ dài không bị cắt |

## Từ dùng
- **Từ đến hạn**: danh sách của nhánh App gợi ý (`ReviewPlan.smart`), đã xếp theo thứ tự ôn; số lượng là **n**.
- **Từ được tick**: từ đến hạn trừ các từ người học đã bỏ tick; số lượng là **k**.

## Màn "Từ cần ôn"
- **AC-1** Khi có từ đến hạn thì thẻ App gợi ý có nút "Xem và chọn từ ({n})"; bấm thì mở màn "Từ cần ôn". Không có từ đến hạn thì không có nút này, thẻ như trước.
- **AC-2** Màn hiện mọi từ đến hạn theo đúng thứ tự ôn. Mỗi dòng có từ, nghĩa, ô tick, và "{lý do} · còn nhớ khoảng {p}%" (lý do theo `ReviewPlan.reason`).
- **AC-3** Khi mở lần đầu thì mọi từ được tick. Chạm vào dòng hoặc ô tick thì bỏ tick hoặc tick lại đúng từ đó, dòng không đổi chỗ. Đầu màn luôn ghi "Đang chọn {k}/{n} từ", kể cả khi tick hết.
- **AC-4** Khi mọi từ đang được tick thì có nút "Bỏ chọn tất cả"; khi có từ bị bỏ tick thì nút đó là "Chọn tất cả".
- **AC-5** Khi k từ 1 trở lên thì nút đáy "Ôn {k} từ đã chọn" mở hộp thoại "Chọn cách ôn" đủ bốn cách; đóng hộp thoại thì vẫn ở màn này. Chọn một cách thì hộp thoại đóng và vào lượt ôn. k = 0 thì nút ghi "Ôn 0 từ đã chọn" và bị khoá, như màn Chọn từ.
- **AC-6** Khi bấm mũi tên hoặc Back thì về màn Ôn tập. Lượt ôn mở từ màn này xong hoặc bị rời thì cũng về màn Ôn tập.
- **AC-7** Khi lịch ôn hoặc bộ từ đổi lúc màn đang mở thì danh sách tự cập nhật, từ đang bỏ tick vẫn bỏ tick. Hết từ đến hạn thì hiện "Hôm nay không có thẻ nào đến hạn" và nút "Về Ôn tập", không còn nút chọn tất cả và nút ôn.

## Ảnh hưởng tới lượt ôn
- **AC-8** Cả bốn cách ôn của App gợi ý chỉ hỏi từ được tick, dù bắt đầu từ màn "Từ cần ôn" hay từ màn Ôn tập. Thứ tự và số từ tối đa mỗi lượt như cũ.
- **AC-9** "Ôn tiếp" và "còn {n} thẻ đến hạn" ở tổng kết chỉ tính từ được tick. Hết từ được tick thì không có "Ôn tiếp".
- **AC-10** Từ bỏ tick có thể làm từ đệm hoặc đáp án sai, nhưng không được chấm, không đổi lịch, không hiện ở tổng kết.

## Ảnh hưởng tới màn Ôn tập
- **AC-11** Khi có từ bị bỏ tick thì nút ở AC-1 ghi "Xem và chọn từ ({k}/{n})", các từ dưới "Cần ôn trước" chỉ lấy trong từ được tick. Dòng đầu màn "{n} thẻ cần ôn hôm nay" vẫn đếm mọi từ đến hạn.
- **AC-12** Khi mọi từ đến hạn đều bị bỏ tick thì thay các nút cách ôn bằng nút khoá "Chưa chọn từ nào để ôn"; nút ở AC-1 vẫn bấm được.

## Giữ lựa chọn
- **AC-13** Lựa chọn giữ khi chuyển màn, ôn xong, xoay màn hình (kể cả vị trí cuộn và hộp thoại đang mở); mất khi tắt hẳn app hoặc đổi tài khoản, như Flash card.
- **AC-14** Từ mới đến hạn thì được tick sẵn. Từ bị bỏ tick mà hết đến hạn thì không còn trong danh sách và số đếm; đến hạn lại trong cùng lần mở app thì vẫn bỏ tick.

## Giữ nguyên
- **AC-15** Bỏ tick không ghi gì: lịch ôn, độ nhớ, số lần sai, XP, streak như cũ; số từ đến hạn ở Trang chủ, thông báo và màn hình khoá vẫn đếm đủ.
- **AC-16** Nhánh Từ bạn chọn, màn Chọn từ, Flash card, Bài học không đổi. Từ bị bỏ tick mà có trong Từ bạn chọn thì vẫn được ôn ở nhánh đó.
- **AC-17** Không đổi database, đồng bộ, Security Rules.

## Ngoài phạm vi
Tìm, lọc, đổi thứ tự trong màn "Từ cần ôn"; hoãn hoặc xoá từ khỏi lịch ôn; nhớ lựa chọn qua lần mở app.
