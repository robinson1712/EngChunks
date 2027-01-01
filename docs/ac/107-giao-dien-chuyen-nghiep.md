# AC việc 107: Giao diện gọn và chuyên nghiệp hơn

Gộp từ bản của lead và bản của coder (26 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

Coder phản biện bản gộp, lead đã sửa: AC-1 (ngoại lệ logo Google), AC-2 (emoji chủ đề nằm trong chip, menu), AC-6 (dải mất mạng), AC-25 (đổi cách tìm trong test), thêm AC-26.

## Vì sao có việc này
Xem app chạy thật trên máy ảo (sáng, tối, xoay ngang) thấy các chỗ chưa chuyên nghiệp:
- Emoji làm biểu tượng ở mọi màn: mỗi hãng máy vẽ một kiểu, đặt trên ô màu đậm thì chìm; mũi tên quay lại là ảnh 3D xanh nằm trên nền xanh.
- Giờ và pin màu đen nằm trên đầu màn xanh đậm.
- Thanh dưới mỗi tab một màu, không theo màu chủ đạo người dùng chọn; thanh nổi cắt ngang nội dung và để lại dải xám.
- Ô nhập góc nhọn, ô chọn hai mục viền đen, lạc với thẻ bo tròn; màn đăng nhập có hai nút xanh giống hệt nhau.
- Nền tối dùng màu phụ mặc định của Material nên viền và chữ ngả nâu tím.
- Bảng từ đầu xanh kẻ sọc; hai cột ô nối từ cao thấp lệch nhau.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Emoji của chủ đề | đổi sang biểu tượng, emoji lạ do admin nhập thì giữ | giữ emoji | Lead: "👨‍👩‍👧" trên nhiều máy là khối đen trắng, không đọc được |
| "✨ Gợi ý…", "↑", "↓" trong chữ | đổi sang biểu tượng, sửa chữ trong test theo | giữ để khỏi sửa test | Lead: để lại thì một màn có hai kiểu biểu tượng; test chỉ sửa chuỗi tìm, không sửa điều kiện |
| Mũi tên quay lại ở màn gốc của tab | bỏ, đã có thanh dưới và nút Back của máy | giữ | Lead: đúng chuẩn Android, tab là màn gốc |
| Hai ô nối cùng hàng | không nêu | cao bằng nhau | Coder |
| Vùng chạm, trạng thái đã chọn cho TalkBack | không nêu | có | Coder |

## Biểu tượng
- **AC-1** Khi một màn cần biểu tượng thì dùng bộ Material Symbols Rounded (`res/drawable/sym_*.xml`), tô một màu theo ngữ cảnh; không còn emoji hay ký tự "›", "‹", "✓", "＋", "■", "▶", "↑", "↓", "⋮" đóng vai biểu tượng trong `ui/`. Ngoại lệ: logo Google bốn màu (`ic_google`), trang màn hình khoá, widget, thông báo.
- **AC-2** Khi chủ đề có emoji thuộc bảng có sẵn (10 chủ đề mẫu, "📘", "📝") thì `topicIcon` trả về biểu tượng tương ứng, mỗi chủ đề mẫu một biểu tượng khác nhau; có hay không có ký tự biến thể U+FE0F và khoảng trắng hai đầu đều như nhau. Emoji lạ hoặc chuỗi rỗng thì trả `null`, và ô hiện đúng chữ admin đã nhập. Chip, menu và dòng chữ có tên chủ đề cũng theo bảng này; `null` thì giữ emoji trong chữ.
- **AC-3** Khi biểu tượng nằm trong ô màu thì nền ô nhạt, biểu tượng đậm cùng sắc; tương phản giữa biểu tượng và nền ô ít nhất 3:1 với mọi màu trong `FunPalette` và 6 bảng màu, ở cả nền sáng và nền tối.
- **AC-4** Khi một màu được dùng cho chữ hoặc biểu tượng qua `readableOn(nền, mức)` thì kết quả đạt mức tương phản yêu cầu; màu đã đạt thì giữ nguyên, chưa đạt thì chỉ đậm lên trên nền sáng, nhạt đi trên nền tối.

## Đầu màn và thanh trạng thái
- **AC-5** Khi đầu màn là khối màu đậm (mọi `GradientHeader`, Hồ sơ) thì giờ và pin màu trắng; ở màn nền nhạt (đăng nhập, Trang chủ) thì theo sáng/tối của app. Chuyển qua lại giữa hai loại màn, hoặc đổi sáng/tối ngay ở Hồ sơ, thì màu vẫn đúng.
- **AC-6** Khi cuộn Hồ sơ thì giờ và pin vẫn đọc được. Khi dải mất mạng hiện thì giờ và pin theo sáng/tối của app vì nằm trên nền dải (AC-5 không áp dụng), màn bên dưới không chừa thanh trạng thái lần hai.
- **AC-7** Khi ở màn gốc của tab (Flash card, Ôn tập, Hồ sơ) thì không có mũi tên quay lại; nút Back của máy vẫn về Trang chủ. Màn khác vẫn có mũi tên, tên đọc "Quay lại", vùng chạm 48dp.

## Thanh dưới
- **AC-8** Khi một tab đang chọn thì biểu tượng và chữ dùng màu chủ đạo của bảng màu đang chọn, TalkBack đọc được tên tab và trạng thái đang chọn.
- **AC-9** Khi hiện thanh dưới thì thanh nằm sát mép dưới, rộng hết màn, không có dải màu khác ở dưới. Khi xoay ngang thì thanh cao không quá 56dp (chưa tính vùng hệ thống).

## Ô nhập và nút
- **AC-10** Khi hiện ô nhập ở bất kỳ màn nào thì bo 16dp, nền `surface`, viền giữa `outlineVariant` và `outline`, đang nhập thì viền `primary`, lỗi thì viền `error`; nhãn nổi `label` giữ nguyên. Ô có nhãn nổi luôn nằm trong thẻ hoặc hộp thoại: đặt thẳng lên nền trang thì nền trắng của ô bị khuyết một khấc quanh nhãn.
- **AC-11** Khi chọn một trong vài mục loại trừ nhau (Đăng nhập/Đăng ký, Tuần này/Tuần trước, trạng thái bài của admin) thì dùng chung `AppSegmented`, TalkBack đọc được mục đang chọn.
- **AC-12** Khi ở màn đăng nhập thì chỉ "Đăng nhập" (hoặc "Tạo tài khoản") là nút màu đặc; nút Google nền trắng có logo Google bốn màu. Đang gửi thì nút khoá và hiện vòng quay, chiều cao không đổi.
- **AC-13** Khi một nút chính hoặc phụ bị khoá thì kích thước và vị trí y như lúc bật.

## Từng màn
- **AC-14** Khi ở Trang chủ thì chủ đề xếp lưới 2 cột, màn rộng từ 600dp thì 4 cột, các ô cùng hàng cao bằng nhau. Số chủ đề lẻ thì ô cuối vẫn rộng một cột.
- **AC-15** Khi mở danh sách từ thì bảng không còn đầu màu đặc và sọc; cách luyện là ba ô cùng hàng (Nối từ, Gõ chữ, Lật thẻ) giống nhau ở bài chủ đề và bài tự tạo; bài tự tạo có thêm nút chính "Ôn luyện toàn diện".
- **AC-16** Khi ở màn nối (bài học và Flash card) thì hai ô cùng hàng cao bằng nhau.
- **AC-17** Khi ở Hồ sơ thì giữa hai dòng cài đặt luôn có đường kẻ, ba ô số liệu cao bằng nhau.
- **AC-18** Khi ở Xếp hạng thì hạng 1, 2, 3 là huy hiệu vàng, bạc, đồng có số; thẻ "Hạng của bạn" nền màu chủ đạo, không lẫn vào nền trang; tên dài không dính vào số XP; lời nhắn rỗng/lỗi dùng chung `EmptyState`.

## Nền tối, màu, phông
- **AC-19** Khi ở nền tối thì chữ phụ, viền, ô đang chọn lấy màu từ bảng màu đang chọn; chữ phụ trên thẻ tương phản ít nhất 4.5:1.
- **AC-20** Khi đổi bảng màu thì không thành phần chức năng nào (ô số bài, thanh tiến độ, thanh dưới) còn màu xanh dương cố định.
- **AC-21** Khi chọn bất kỳ phông nào hoặc cỡ chữ hệ thống 1,3 thì tên tab, tiêu đề, chữ nút không bị cắt mất chữ chính.

## Tiếp cận
- **AC-26** Khi chọn màu chủ đạo, chế độ hiển thị, phông chữ hoặc cụm muốn học thì vùng chạm ít nhất 48dp, TalkBack đọc được tên và trạng thái đã chọn.

## Không được đổi
- **AC-22** Chữ hiển thị giữ nguyên từng ký tự, trừ phần emoji/ký hiệu đã thành biểu tượng (kèm khoảng trắng nối của nó) và " · Luyện nói" ở ô chủ đề của Trang chủ (tiêu đề mục đã ghi "Luyện nói theo chủ đề").
- **AC-23** Không đổi ViewModel, `domain`, `data`, điều kiện bật/tắt nút, điều hướng, dữ liệu lượt học dở; không thêm thư viện.
- **AC-24** Nút chỉ có biểu tượng có `contentDescription` tiếng Việt và vùng chạm ít nhất 48dp; biểu tượng trang trí có `contentDescription = null`. Nút chuyển cụm của admin đọc là "Chuyển lên", "Chuyển xuống".
- **AC-25** Build, toàn bộ unit test và 4 lớp UI test trong `androidTest/.../ui` chạy qua; trong test có sẵn chỉ được sửa chuỗi hoặc cách tìm theo AC-1 (chữ sang `contentDescription`) và tham số `onBack` bị bỏ theo AC-7.
