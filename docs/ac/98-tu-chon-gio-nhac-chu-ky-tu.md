# AC việc 98: Tự chọn giờ nhắc và chu kỳ đổi từ

Gộp từ bản của lead (10 mục) và bản của coder (28 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
Giờ nhắc chỉ chỉnh được từng nấc 30 phút, chu kỳ đổi từ chỉ có 4 mức. Người học muốn đặt đúng giờ, phút và số phút của mình.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Báo lỗi số phút | một câu chung | một câu cho quá nhỏ, một câu cho quá lớn | Lead: câu "Từ 1 đến 1440 phút (24 giờ)" luôn hiện dưới ô nhập, sai thì đỏ |
| Đổi chu kỳ khi lịch cũ đang chạy | không nêu | có thể đổi từ hai lần liền | Coder: thêm AC-14 |
| Nút "−" và "+" ở Giờ nhắc | không nêu | bỏ | Coder: một cách chỉnh là đủ, dòng gọn hơn |

Sửa ngày 2027-01-01 theo yêu cầu người dùng: số phút nhỏ nhất từ 15 xuống 1 (AC-8, AC-12), thêm AC-16; bỏ 4 mức có sẵn, chỉ còn ô tự nhập (AC-6, AC-7, AC-9, AC-10).

## Giờ nhắc
- **AC-1** Khi đang bật "Nhắc học hằng ngày" và chạm vào giờ ở dòng "Giờ nhắc" thì mở hộp thoại chọn giờ dạng 24 giờ, điền sẵn giờ đang đặt; chọn được mọi phút từ 00:00 đến 23:59, bằng cách gõ số (mở ra là chế độ này) hoặc mặt đồng hồ. Màn quá thấp thì chỉ có gõ số.
- **AC-2** Khi bấm "Lưu" thì giờ mới được lưu, hiện ngay ở dòng "Giờ nhắc" và lần nhắc kế tiếp hẹn lại theo giờ đó: còn ở phía trước thì hôm nay, đã qua hoặc đúng phút hiện tại thì ngày mai.
- **AC-3** Khi bấm "Huỷ", Back hoặc chạm ra ngoài thì giờ và lịch hẹn không đổi.
- **AC-4** Khi đang tắt "Nhắc học hằng ngày" thì không bấm được giờ, dòng phụ là "Đang tắt"; bật lại thì giờ đã chọn vẫn còn.
- **AC-5** Khi giờ và phút là `h` và `m` thì giá trị lưu là số phút trong ngày `h × 60 + m` (07:05 là 425, 00:00 là 0, 23:59 là 1439) và hiện dạng "HH:mm". Giờ đã lưu từ bản cũ vẫn đúng.

## Đổi từ sau mỗi
- **AC-6** Khi mở Hồ sơ thì "Đổi từ sau mỗi" chỉ có một ô ghi chu kỳ đang dùng, ví dụ "✏️ 45 phút"; chưa nhập bao giờ thì là "✏️ 30 phút". Hàng "Lấy từ ở đâu" xuống dòng khi thiếu chỗ, không bị cắt ở mép phải.
- **AC-7** Khi chạm ô số phút thì mở hộp thoại có ô số phút (bàn phím số), điền sẵn chu kỳ đang dùng.
- **AC-8** Khi chữ nhập chỉ gồm chữ số 0–9 và có giá trị từ 1 đến 1440 thì bấm "Lưu" được ("030" là 30). Trống, có ký tự khác chữ số ("-20", "+20", "1.5", " 20"), nhỏ hơn 1 ("0"), lớn hơn 1440 hoặc số quá dài thì là không hợp lệ: nút "Lưu" bị khoá, app không lỗi. Ô nhập không nhận ký tự khác chữ số: dán chữ lạ vào thì số cũ giữ nguyên.
- **AC-9** Khi lưu một số hợp lệ thì app dùng đúng số đó, không làm tròn.
- **AC-10** Khi lưu chu kỳ mới thì ô số phút ghi ngay số đó. Chu kỳ đã chọn từ các mức ở bản cũ vẫn giữ nguyên.
- **AC-11** Khi hiện một chu kỳ thì dưới 60 phút ghi "45 phút", tròn giờ ghi "2 giờ", còn lại ghi "1 giờ 30 phút".
- **AC-12** Khi giá trị lưu trong máy nhỏ hơn 1 thì dùng 1, lớn hơn 1440 thì dùng 1440, trong khoảng thì giữ nguyên.
- **AC-13** Khi bấm "Huỷ", Back hoặc chạm ra ngoài thì chu kỳ, từ đang hiện và lịch đổi từ không đổi.
- **AC-14** Khi đổi chu kỳ lúc đang có chỗ hiện từ (thông báo, trang từ vựng, widget) thì từ đổi ngay một lần, lần sau tính đủ chu kỳ mới kể từ lúc đó.
- **AC-16** Khi chu kỳ dưới 15 phút, ví dụ 1 phút, và máy đang thức thì từ đổi lặp lại theo chu kỳ đó, không bị giãn thành 15 phút. Một lần đổi từ bị lỗi thì lần sau vẫn chạy.

## Chung
- **AC-15** Khi xoay màn hình lúc hộp thoại đang mở thì hộp thoại và giá trị đang nhập vẫn còn; màn thấp (xoay ngang) thì không bị mất nút.

## Không làm
Không bảo đảm thông báo đến đúng từng phút: WorkManager có thể trễ khi máy ngủ sâu hoặc tiết kiệm pin; khi máy thức lại thì đổi từ một lần, không bù các lần đã lỡ. Muốn đúng phút phải xin thêm quyền báo thức chính xác, là việc khác.
