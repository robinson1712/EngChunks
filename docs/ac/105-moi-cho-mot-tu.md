# AC việc 105: Mỗi chỗ hiện một từ khác nhau

Gộp từ bản của lead (14 mục) và bản của coder (30 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
Thông báo, widget và trang màn hình khoá luôn hiện cùng một từ. Người học muốn mỗi chỗ một từ khác nhau để gặp được nhiều từ hơn.

## Từ dùng trong file này
- **Chỗ**: thông báo (`NOTICE`), widget (`WIDGET`), trang màn hình khoá (`PAGE`). Đặt nhiều widget vẫn là một chỗ, các widget hiện cùng một từ.
- **Đang bật**: thông báo và trang tính theo công tắc trong Hồ sơ, kể cả khi còn thiếu quyền; widget tính là đã đặt ít nhất một cái.
- **Từ bị giữ** (đối với một chỗ): từ đang hiện ở các chỗ đang bật khác.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Bật thêm hoặc tắt một chỗ | mọi chỗ đổi từ | chỗ khác giữ nguyên từ | Coder: đúng tinh thần "bấm ở đâu đổi ở đó" |
| 3 từ tự chọn cho 3 chỗ, đến giờ đổi | không nêu | hoán vị | Coder: không thì có chỗ đứng yên |
| Nút còn sót từ bản app cũ | coi là của thông báo | bỏ qua, vẽ lại | Coder: không đoán, không ghi nhầm lịch ôn |
| Từ đang hiện của bản cũ | thông báo giữ | chỗ đang bật đầu tiên giữ | Lead: đơn giản hơn, widget hoặc trang chỉ đổi từ một lần khi cập nhật |

Coder phản biện bản gộp, lead đã sửa: AC-6 (chọn từ tiếp theo AC-1 đến AC-3, không hứa luôn khác từ), AC-9 (ưu tiên từ chưa chỗ nào hiện), AC-13 (từ bị đổi theo giờ vẫn vuốt lui lại được), thêm AC-21 (nút của chỗ đã tắt).

## Chọn từ
- **AC-1** Khi app chọn từ cho một chỗ thì bỏ từ chỗ đó vừa hiện và các từ bị giữ, rồi chọn theo đúng thứ tự cũ trên các từ còn lại: từ đến hạn, từ đang học (khi còn đủ 5 từ), từ mới. Nguồn "Từ mình chọn" cũng bỏ như vậy rồi chọn trong các từ đã chọn.
- **AC-2** Khi mọi từ khác từ vừa hiện đều bị giữ thì chỗ đó giữ từ vừa hiện, không lấy trùng. Ví dụ chọn 2 từ, bật 2 chỗ, bấm "Từ khác" thì từ đứng yên.
- **AC-3** Khi mọi từ trong nguồn đều bị giữ (ít từ hơn số chỗ) thì được trùng với chỗ khác, ưu tiên từ khác từ vừa hiện; không để chỗ nào trống. Nguồn rỗng thì không chọn từ nào và app không lỗi.
- **AC-4** Khi một chỗ đang tắt thì từ cũ của nó không bị giữ.

## Bấm nút
- **AC-5** Khi bấm "Hiện nghĩa", "Từ khác", "Đã nhớ" hoặc "Chưa nhớ" ở một chỗ thì chỉ chỗ đó đổi; từ và trạng thái mở nghĩa ở chỗ khác giữ nguyên, kể cả khi hai chỗ đang trùng từ.
- **AC-6** Khi chấm thì lịch ôn và XP ghi đúng một lần như trước, rồi chỗ đó chọn từ tiếp theo theo AC-1 đến AC-3. Phải giữ nguyên từ (AC-2) thì nghĩa được ẩn lại vì từ đã học. Bấm hai lần liền, hoặc bấm nút của từ chỗ đó không còn hiện, thì không ghi gì.
- **AC-7** Khi bấm nút thì lịch đổi từ chung không bị dời.
- **AC-8** Khi bấm nút không ghi rõ chỗ nào (còn sót từ bản app cũ) thì không ghi gì, các chỗ được vẽ lại với nút mới.

## Đổi theo giờ và đổi cài đặt
- **AC-9** Khi hết chu kỳ thì mọi chỗ đang bật đổi từ trong cùng một lượt: mỗi chỗ khác từ cũ của chính nó, các từ mới khác nhau. Ưu tiên từ chưa chỗ nào đang hiện; thiếu mới lấy từ cũ của chỗ khác. Hai chỗ đang trùng từ mà chỉ có 2 từ thì ưu tiên hai chỗ khác nhau, một chỗ được đứng yên.
- **AC-10** Khi số từ bằng số chỗ (2 từ 2 chỗ, 3 từ 3 chỗ) và hết chu kỳ thì các chỗ hoán vị từ, không chỗ nào đứng yên. Một từ một chỗ thì từ giữ nguyên.
- **AC-11** Khi ít từ hơn số chỗ và hết chu kỳ thì mỗi từ hiện ở ít nhất một chỗ, chỗ dư được trùng.
- **AC-12** Khi đổi "Đổi từ sau mỗi" hoặc "Lấy từ ở đâu" thì mọi chỗ đang bật đổi từ ngay như AC-9, lần sau tính đủ chu kỳ từ lúc đó.

## Vuốt trên trang
- **AC-13** Khi vuốt thì chỉ trang đổi từ. Vuốt lui chỉ gặp lại các từ trang đã hiện, không gặp từ chỉ hiện ở thông báo hay widget. Từ của trang bị đổi theo giờ cũng vuốt lui lại được.
- **AC-14** Khi từ kế bên đang bị giữ hoặc đã bị xoá thì bỏ qua, sang từ kế nữa cùng chiều; từ bị bỏ qua không còn trong danh sách vuốt. Hết từ thì chọn từ mới theo AC-1.

## Bật, tắt từng chỗ
- **AC-15** Khi bật một chỗ (kể cả đặt widget đầu tiên) thì chỗ đó nhận từ mới không bị giữ; chỗ khác giữ nguyên từ và trạng thái mở nghĩa, lịch đổi từ đang chạy không bị dời. Chưa có lịch thì hẹn lịch.
- **AC-16** Khi tắt một chỗ thì chỗ khác giữ nguyên từ. Tắt hết thì huỷ lịch đổi từ.
- **AC-17** Khi vừa được cấp quyền, mở lại app, khởi động lại máy hoặc trang được đặt lại lúc tắt màn hình thì mỗi chỗ giữ đúng từ và trạng thái mở nghĩa của mình.

## Nâng cấp và biên
- **AC-18** Khi cập nhật từ bản cũ thì thông báo giữ từ đang hiện và trạng thái mở nghĩa; widget và trang nhận từ khác ở lần vẽ đầu tiên.
- **AC-19** Khi từ đang hiện ở một chỗ đã bị xoá khỏi bộ từ thì lần vẽ sau chỗ đó nhận từ mới, chỗ khác giữ nguyên.
- **AC-20** Khi một chỗ hiện từ thì dòng ghi chú (nguồn, mức nhớ) và việc mở sẵn nghĩa cho từ mới tính theo đúng từ của chỗ đó.
- **AC-21** Khi bấm nút còn sót của một chỗ đã tắt thì không ghi gì và chỗ đó không hiện từ trở lại.

## Không làm
- Không thêm chu kỳ hay nguồn từ riêng cho từng chỗ.
- Trùng từ vì ít từ hơn số chỗ mà chấm ở cả hai chỗ thì tính như ôn lại từ đó trong app, không chặn riêng.
