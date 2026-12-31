# AC việc 86: Từ sai trong Flash card vào Ôn tập, độ nhớ tính theo số lần sai

> Sổ tay đã bỏ ở [việc 90](90-bo-so-tay.md); các ý nhắc tới thẻ Sổ tay không còn.

> Đã thay một phần bởi [việc 88](88-moi-tu-mot-lich-on.md), bộ luật lịch ôn chung: AC-1 tới AC-6, AC-14, AC-20, AC-25, AC-26 và dòng "Chấm Flash card cập nhật luôn thẻ sổ tay" trong bảng. Công thức độ nhớ và thứ tự ôn giữ nguyên.

Gộp từ bản của lead và bản của coder (23 mục), viết độc lập. Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Nguyên nhân
- Trả lời sai đặt ngày ôn là ngày mai (`SpacedRepetition.review`) nên từ vừa sai chưa đến hạn, không vào Ôn tập trong ngày.
- `ForgettingCurve` suy ngày ôn cuối từ ngày ôn tiếp theo, nên từ vừa sai được tính là nhớ 100%.
- Không lưu số lần sai: sai 1 lần hay 5 lần như nhau, hôm sau đều hiện đúng 80%.
- Nối từ: nhầm một cặp thì cả vòng 5 từ bị ghi "chưa nhớ", thoát giữa vòng thì không ghi gì. Gõ chữ: chỉ ghi khi sang từ sau, thoát lúc đang hiện đáp án thì mất.
- Danh sách "Từ dễ quên nhất" chỉ xét từ Flash card, bỏ sót thẻ sổ tay đã trễ hạn, nên khác với thứ tự của phiên ôn.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Sai nhiều lần trong một phiên | mỗi lần sai cộng 1 | cộng 1 cho cả phiên | Lead: yêu cầu là "sai nhiều thì hạ độ nhớ" |
| Độ nhớ của từ sai | nhân 0,6 mỗi lần sai, giảm tiếp theo ngày | 60 − 10n, không giảm theo ngày | Lead: một công thức cho mọi từ |
| Làm đúng lại trong Flash card cùng ngày sai | chỉ xét trong cùng phiên | vẫn ở lại Ôn tập | Coder: vừa thấy đáp án xong thì chưa phải là nhớ |
| Ngày ôn của từ sai | hôm nay | ngày mai, thêm điều kiện "đang sai" | Lead: các truy vấn đến hạn sẵn có dùng được luôn |
| Đồng bộ số lần sai | chỉ lưu trên máy | gửi lên, sửa Security Rules | Lead: rules chưa deploy mà gửi trường mới thì hỏng cả lần đồng bộ |
| Chấm Flash card cập nhật luôn thẻ sổ tay | không | có | Lead: giữ như cũ, khi ôn vẫn gộp một mục |

## Từ dùng
- **Sai** (`Recall.FORGOT`): gõ sai, bấm "Hiện đáp án", nối sai, bấm "Chưa nhớ".
- **Chưa chắc** (`Recall.SHAKY`): đúng nhưng có dùng gợi ý; hoặc cả lượt Ôn luyện toàn diện điểm thấp (không biết sai ở từ nào).
- **Nhớ** (`Recall.REMEMBERED`): đúng, không gợi ý.
- **Số lần sai** (`lapses`): số lần sai chưa gỡ, từ 0 tới 5. **Lúc sai** (`lapsedAt`): lần sai gần nhất.

## Lịch ôn
- **AC-1** Khi sai thì từ về mức 0, ngày ôn là **hôm nay** (đến hạn ngay), số lần sai +1 (tối đa 5), lúc sai = bây giờ, hết "Đã thuộc". Áp dụng cho mọi mức, kể cả từ mới và từ chưa đến hạn.
- **AC-2** Khi nhớ một từ đến hạn còn số lần sai n > 0 thì số lần sai còn n − 1, mức 0, ngày ôn là ngày mai. Về 0 thì xoá lúc sai; còn > 0 thì giữ lúc sai cũ.
- **AC-3** Khi nhớ một từ đến hạn không có lần sai nào thì như cũ: lên mức 1 → 3 → 7 → 14 ngày rồi "Đã thuộc".
- **AC-4** Khi chưa chắc thì mức 0, ngày ôn là ngày mai, số lần sai và lúc sai giữ nguyên, hết "Đã thuộc".
- **AC-5** Khi ôn thêm (`practice`) mà nhớ một từ chưa đến hạn thì lịch không đổi gì.
- **AC-6** Khi luyện trong Flash card (`drill`) mà từ đã sai trong chính ngày hôm nay thì nhớ hoặc chưa chắc đều không đổi lịch: từ vẫn ở trong Ôn tập tới khi ôn ở đó hoặc sang ngày khác. Sai thêm thì vẫn cộng. Các trường hợp khác giống `practice`. Ôn luyện toàn diện và lượt "Gặp lại lần nữa" trong một phiên ôn cũng theo luật này; "Ôn tiếp" và "Ôn lại lượt nữa" là phiên mới nên tính như `practice`.

## Độ nhớ
- **AC-7** Độ nhớ = 0,6^(số lần sai) × 0,8^(d / khoảng ôn), với d là số ngày từ lần trả lời gần nhất; khoảng ôn 1/3/7/14 ngày theo mức, 60 nếu "Đã thuộc". Lần trả lời gần nhất = ngày ôn − khoảng ôn ("Đã thuộc" thì là ngày ôn), nhưng khi còn lần sai thì không sớm hơn ngày của lúc sai.
- **AC-8** Vừa sai 1, 2, 3, 4, 5 lần thì hiện 60, 36, 22, 13, 8%. Để thêm 1 ngày không ôn thì sai 1 lần còn 48%.
- **AC-9** Vừa gỡ một lần sai thì tính từ hôm đó: còn 2 lần sai hiện 36%, ngày mai (đến hạn) 29%.
- **AC-10** Từ không có lần sai nào thì như cũ: vừa ôn 100%, đúng ngày đến hạn 80%.

## Thứ tự ôn
- **AC-11** Từ còn lần sai đứng trước mọi từ chỉ đến hạn theo lịch, kể cả từ trễ lâu có độ nhớ thấp hơn.
- **AC-12** Trong nhóm còn lần sai: độ nhớ thấp trước; bằng nhau thì sai gần đây hơn đứng trước. Trong nhóm còn lại: độ nhớ thấp trước như cũ.
- **AC-13** Thứ tự này dùng cho phiên App gợi ý (20 mục đầu), nhóm đến hạn của "Từ bạn chọn" và 10 từ ứng viên của màn hình khoá.
- **AC-14** Từ có cả tiến độ Flash card lẫn thẻ sổ tay đều đến hạn thì chỉ hỏi một lần, độ nhớ và thứ tự lấy theo bên cần ôn gấp hơn.

## Ghi nhận trong Flash card
- **AC-15** Nối từ: mỗi lần nối sai ghi ngay một lần sai cho **từ ở ô bên trái đang chọn**, không ghi cho từ khác. Thoát giữa vòng vẫn còn.
- **AC-16** Nối xong vòng thì các từ còn lại được ghi theo từng từ: có dùng gợi ý cho từ đó là chưa chắc, không thì là nhớ. Từ đã sai trong vòng vẫn ở lại Ôn tập (AC-6).
- **AC-17** Gõ chữ: ghi ngay khi bấm "Kiểm tra" hoặc "Hiện đáp án", mỗi từ một lần; thoát ngay sau đó vẫn còn. Xoay màn hình không ghi lần hai.
- **AC-18** Lật thẻ: "Chưa nhớ" là sai; gặp lại cuối phiên mà "Đã nhớ" thì từ vẫn ở lại Ôn tập (AC-6), "Chưa nhớ" tiếp thì cộng thêm một lần sai.

## Màn Ôn tập
- **AC-19** Còn mục cần ôn thì danh sách là 5 mục đầu của phiên sắp ôn (gồm cả thẻ sổ tay), tiêu đề "Cần ôn trước". Hết mục cần ôn thì hiện 5 từ chưa thuộc có độ nhớ thấp nhất, tiêu đề "Từ dễ quên nhất".
- **AC-20** Mỗi dòng có lý do dưới tên từ (`ReviewPlan.reason`): "Sai N lần" (N = 5 thì "Sai từ 5 lần"), không sai thì "Đến hạn hôm nay", "Trễ N ngày", "Ôn sau N ngày" hoặc "Đã thuộc".
- **AC-21** Vừa sai trong Flash card rồi mở Ôn tập thì thấy từ đó, số "N thẻ cần ôn hôm nay" đã tính nó.
- **AC-22** Trong phiên App gợi ý, bấm "Chưa nhớ" thì từ vẫn đến hạn: cuối phiên báo "còn N thẻ đến hạn" có tính các từ đó và có nút "Ôn tiếp". "Ôn tiếp" đợi lần ghi cuối xong rồi mới lấy danh sách.

## XP và dữ liệu
- **AC-23** Từ đã sai trong hôm nay thì ôn lại trong hôm nay không có XP, để không cố ý làm sai lấy điểm; mục gộp cả thẻ và từ thì một bên đã sai hôm nay là không có XP. Sai lần đầu lúc đang đến hạn vẫn có 2 XP như cũ; sang ngày khác thì tính như từ đến hạn.
- **AC-24** Nâng từ Room v8 lên v9 giữ nguyên dữ liệu, số lần sai cũ là 0 (không suy ngược được).
- **AC-25** Số lần sai và lúc sai chỉ lưu trên máy, dữ liệu gửi lên Firestore giữ đúng các trường cũ. Khi bản trên máy chủ mới hơn: mức 0 và chưa thuộc thì giữ số lần sai và lúc sai đang có trên máy, còn lại thì về 0.
- **AC-26** Sửa nội dung thẻ sổ tay thì giữ số lần sai. Trò chơi trong bài học chủ đề không ghi số lần sai; Ôn luyện toàn diện không cộng số lần sai.

Thay cho AC-9 của [việc 85](85-gioi-han-sai-flash-card.md): vòng nối từ được ghi theo từng từ, không ghi cả vòng là "chưa nhớ".

## Coder phản biện
Nhận cả năm điểm: cách suy ngày trả lời gần nhất (AC-7), lượt gặp lại và Ôn luyện toàn diện theo `drill` (AC-6), XP của mục gộp (AC-23), đợi ghi xong mới lấy danh sách (AC-22).

## Ngoài phạm vi
Đồng bộ số lần sai giữa các máy (cần deploy Security Rules trước), ghi từng từ sai trong Ôn luyện toàn diện, đổi 4 mức 1/3/7/14 ngày.
