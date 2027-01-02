# AC việc 110: Bấm thông báo thì mở trang Ôn tập

Gộp từ bản của lead (12 mục) và bản của coder (29 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
Bấm thông báo từ vựng chỉ mở app ở màn đang để. Bấm thông báo nhắc ôn thì chỉ vào Ôn tập khi app chưa chạy; app đang mở ở nền thì vẫn đứng ở màn cũ.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Thông báo "Từ vựng màn hình khoá đang bật" | vào Ôn tập | giữ như cũ | Lead: cũng nằm trên thanh thông báo và cũng tên là từ vựng, hai thông báo cạnh nhau mà mở hai chỗ thì khó hiểu |
| Hỏi khi đang làm dở | một hộp thoại chung | dùng hộp thoại sẵn có của từng màn | Lead: hộp thoại sẵn có đưa về màn trước đó, không phải Ôn tập |
| Chọn "Ở lại" rồi | không nói | yêu cầu bị huỷ | Coder |
| Mở lại từ danh sách gần đây, từ biểu tượng app | gộp một mục | tách từng trường hợp | Coder: mỗi đường hỏng một kiểu |

## Từ dùng
- **Thông báo mở Ôn tập**: thông báo nhắc học khi có thẻ đến hạn; thông báo "Từ vựng trên thanh thông báo"; thông báo "Từ vựng màn hình khoá đang bật".
- **Bấm**: chạm thân thông báo, không phải nút trên thông báo.
- **Việc dở chưa lưu**: bài học đang thêm/sửa có thay đổi; câu hỏi admin đang sửa có thay đổi; lượt Ôn tập toàn diện còn từ chưa ghi. Đúng những lúc mà nút Back của màn đó đang hỏi lại.

## Bấm thông báo
- **AC-1** Khi app chưa chạy và đã vào app (đăng nhập hoặc khách), bấm thông báo mở Ôn tập thì app mở ở trang Ôn tập.
- **AC-2** Khi app đang chạy, ở nền hoặc trước mặt, ở màn bất kỳ không có việc dở chưa lưu, bấm thì sang trang Ôn tập ngay. Đang ở trang Ôn tập thì ở yên.
- **AC-3** Khi bấm thì không có thêm bản thứ hai của app: từ Ôn tập bấm Back về Trang chủ, Back nữa thì thoát hẳn.
- **AC-4** Khi đang học dở một bài mà bấm thì sang Ôn tập, không tính là vừa học tiếp bài đó; thẻ "Tiếp tục bài đang học" ở Trang chủ mở lại đúng bước, tiến độ còn nguyên.

## Đang có việc dở chưa lưu
- **AC-5** Khi có việc dở chưa lưu mà bấm thì hiện hộp thoại "Sang Ôn tập?", nội dung "Phần đang làm dở chưa lưu sẽ mất.", hai nút "Sang Ôn tập" và "Ở lại". Đang hiện mà bấm thông báo lần nữa thì vẫn chỉ một hộp thoại. Hộp thoại chỉ đóng khi người học chọn, kể cả khi phần dở vừa được lưu xong.
- **AC-6** Khi chọn "Sang Ôn tập" thì sang trang Ôn tập, không lưu phần dở.
- **AC-7** Khi chọn "Ở lại", bấm Back hoặc chạm ra ngoài thì hộp thoại đóng, màn và nội dung giữ nguyên, yêu cầu bị huỷ: sau đó không tự sang Ôn tập. Bấm thông báo lần nữa thì hỏi lại.
- **AC-8** Khi xoay màn hình lúc hộp thoại đang mở thì hộp thoại vẫn còn.
- **AC-9** Khi ở các màn đó mà chưa có gì để mất thì sang Ôn tập ngay, không hỏi.

## Chưa vào được app
- **AC-10** Khi chưa đăng nhập thì bấm vẫn thấy màn đăng nhập; đăng nhập hoặc vào với tư cách khách xong thì tới trang Ôn tập, kể cả khi có xoay màn hình trong lúc đó.
- **AC-11** Khi app đang nạp dữ liệu thì nạp xong tới trang Ôn tập.

## Mỗi lần bấm chỉ dùng một lần
- **AC-12** Khi đã tới Ôn tập rồi sang màn khác thì các việc sau không đưa về Ôn tập nữa: xoay màn hình; hệ thống tắt app ở nền rồi mở lại; bấm biểu tượng app; đăng xuất hoặc đổi tài khoản.
- **AC-13** Khi vào app bằng thông báo, thoát bằng Back rồi mở lại từ danh sách ứng dụng gần đây thì mở như bình thường.
- **AC-14** Khi bấm thông báo lần sau, cùng hay khác thông báo, thì lại tới Ôn tập.

## Giữ nguyên
- **AC-15** Khi có nhiều thông báo cùng lúc thì mỗi cái giữ đúng đích của nó, kể cả sau khi cái khác được đăng hoặc đổi từ.
- **AC-16** Thông báo nhắc "hôm nay chưa học" (không có thẻ đến hạn) và widget vẫn chỉ mở app như cũ.
- **AC-17** Các nút "Hiện nghĩa", "Chưa nhớ", "Đã nhớ", "Từ khác" chạy như cũ, không mở app. Bấm thân thông báo từ vựng thì thông báo còn nguyên, không chấm từ, không ghi gì.
- **AC-18** Không đổi nội dung, giờ nhắc, lịch ôn, database, đồng bộ.

## Nhiều thông báo cùng hiện
Android 16 trở lên tự gộp các thông báo cùng app thành một khối, bấm khối đó chỉ mở app như bấm biểu tượng. Lead bổ sung hai mục này sau khi thử trên Android 17.
- **AC-19** Khi thông báo nhắc học và thông báo từ vựng cùng hiện thì hai cái đứng riêng, không bị gộp: bấm cái nào cũng theo đúng AC-1, AC-2, và các nút của thông báo từ vựng vẫn thấy được.
- **AC-20** Khi bấm, gạt bỏ hoặc tắt một thông báo thì nó biến mất hẳn, không để lại thông báo trống.

## Ngoài phạm vi
Mở đúng từ đang hiện trên thông báo; tự bắt đầu lượt ôn; đổi chỗ widget mở tới.
