# AC việc 88: Mỗi từ một lịch ôn

> Sổ tay đã bỏ ở [việc 90](90-bo-so-tay.md), mỗi từ chỉ còn một nơi lưu lịch: AC-1 tới AC-7, AC-23, AC-27 tới AC-29, AC-31 (bộ lọc Sổ tay) thay bằng AC việc 90. Luật lịch, XP và các câu chuyện nhiều ngày giữ nguyên.

Bộ luật chung cho mọi chỗ có học hoặc ôn. Chỗ nào ở AC 82, 84, 86, 87 nói khác thì theo file này. Gộp từ bản của lead (28 mục) và bản của coder (33 mục), viết độc lập; coder phản biện một lượt (AC-3, 11, 12, 23, 35 sửa theo góp ý). Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md).

## Vì sao có việc này
Một từ có thể có hai lịch: ở thẻ Sổ tay (`cards`) và ở tiến độ Flash card (`vocab_progress`). Mỗi màn đọc và ghi một bên nên ôn xong vẫn bị đòi ôn, bị hỏi lặp, hai nơi hiện hai mức nhớ. Bài học thì không ghi từng từ đúng hay sai vào lịch nào.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Ôn sớm mà nhớ | đẩy ngày ôn, nhưng đủ khoảng ôn kể từ lúc lên mức thì được lên mức | đẩy ngày ôn; chấp nhận ngày nào cũng ôn thì không bao giờ lên mức | Lead: người dùng màn hình khoá hằng ngày sẽ không bao giờ "Đã thuộc" được từ nào |
| Gỡ lần sai | giữ mức, hẹn theo khoảng của mức | giữ mức, hẹn ngày mai | Lead: ngày ôn luôn = ngày trả lời + khoảng của mức, nên độ nhớ tính đúng trên cả máy vừa đồng bộ |
| Đúng nhờ gợi ý | lùi một mức, hẹn theo mức mới | giữ mức, hẹn ngày mai | Lead: cùng lý do trên |
| Luyện nói điểm thấp | không tính | dưới 50 điểm là chưa chắc | Lead: câu mẫu hiện sẵn, điểm thấp là do phát âm |
| Xoá thẻ của từ học trong bài chủ đề | hết lịch nếu chưa luyện ở Flash card | lịch vẫn còn | Lead: giữ như hiện nay, để người học bỏ được từ không muốn ôn |

## Từ dùng
- **Từ**: nhận theo id. Thẻ `chunk-<cụm>` / `vocab-<id>` và khoá tiến độ tương ứng là một từ; thẻ tự thêm là một từ riêng.
- **Nhớ / chưa chắc / sai**: `REMEMBERED` / `SHAKY` (đúng nhưng có gợi ý) / `FORGOT`.
- **Mức** 0–3 ứng với khoảng ôn 1, 3, 7, 14 ngày; trên mức 3 là **Đã thuộc**.
- **Đến hạn**: chưa thuộc và hôm nay ≥ ngày ôn; hoặc đã thuộc và hôm nay ≥ lần nhớ cuối + 60 ngày.
- **Từ mới**: chưa có lịch ở đâu, hoặc thẻ của bộ thẻ cũ chưa chấm lần nào (`Schedule.isNew`).

## Một lịch cho mỗi từ
- **AC-1** Khi một từ có cả thẻ và tiến độ thì Ôn tập, Sổ tay, Flash card, Chọn từ, màn hình khoá và nhắc học đều đọc ra cùng một lịch (mức, ngày ôn, số lần sai, độ nhớ).
- **AC-2** Khi chấm từ ở bất kỳ đâu thì lịch mới tính từ lịch chung và ghi vào mọi nơi đang giữ lịch của từ đó.
- **AC-3** Khi hai nơi đang lưu hai lịch khác nhau (dữ liệu trước việc 88, hoặc máy khác còn chạy bản cũ) thì chọn một, theo thứ tự: bên đã có kết quả (mức > 0, đã thuộc, hoặc còn lần sai) thắng bên còn ở vạch xuất phát (mức 0, không lần sai), và vạch xuất phát thắng thẻ chưa học (`isNew`); cùng loại thì bên có ngày trả lời gần nhất muộn hơn thắng (suy từ lịch như AC-19, không theo lúc ghi vì sửa chính tả thẻ cũng đổi lúc ghi); cùng ngày thì bên ghi sau; ghi cùng lúc thì bên đến hạn sớm hơn. Đổi chỗ hai bên không đổi kết quả.
- **AC-4** Khi lưu vào Sổ tay một từ đã có lịch (kể cả "Đã thuộc") thì thẻ mang đúng lịch đó. Từ chưa có lịch thì thẻ ở mức 0, mai ôn.
- **AC-5** Khi luyện trong Flash card thì luôn có dòng tiến độ, nên bỏ lưu thẻ sau đó không mất lịch. Khi chấm ở Ôn tập hoặc màn hình khoá thì chỉ ghi nơi đang có lịch; chưa có ở đâu thì tạo dòng tiến độ.
- **AC-6** Khi học thẻ Sổ tay mà thẻ đã bị xoá thì không ghi gì, thẻ không sống lại. Phiên ôn đang mở mà từ vừa mất hết lịch cũng vậy.
- **AC-7** Khi xoá thẻ thì từ trở lại là từ mới, trừ từ đã luyện ở Flash card vẫn còn lịch; hộp thoại xoá nói đúng điều này.

## Luật lịch
- **AC-8** Từ mới: nhớ hoặc chưa chắc thì mức 0, mai ôn; sai thì mức 0, đến hạn hôm nay, 1 lần sai. Như nhau ở bài học, Flash card, Ôn tập, màn hình khoá.
- **AC-9** Nhớ khi đến hạn và không còn lần sai: lên một mức, ngày ôn = hôm nay + khoảng của mức mới; đang ở mức 3 thì thành "Đã thuộc".
- **AC-10** Nhớ khi chưa đến hạn: giữ mức và số lần sai, ngày ôn = hôm nay + khoảng của mức (không bao giờ sớm hơn ngày đang hẹn).
- **AC-11** Ôn sớm không làm từ đứng mức mãi: khi đã đủ khoảng ôn kể từ lúc lên mức hiện tại thì lần nhớ đó tính như đến hạn. Ngày nào cũng tự ôn thì lên mức đúng các ngày 1, 4, 11, 25 như ôn đúng hẹn. Lên mức, lùi mức, gỡ một lần sai hoặc chưa chắc thì đếm lại từ hôm đó; chưa lưu ngày bắt đầu mức (dữ liệu cũ, vừa đồng bộ) thì lấy ngày trả lời gần nhất.
- **AC-12** Trong một ngày, sau khi đã nhớ hoặc chưa chắc mà nhớ thêm lần nữa thì lịch không đổi. Sai xen giữa thì tính lại từ lần sai đó (AC-15, AC-17).
- **AC-13** Sai khi không còn lần sai nào: lùi một mức ("Đã thuộc" về mức 3, mức 0 giữ 0), đến hạn hôm nay, 1 lần sai, lúc sai = bây giờ.
- **AC-14** Sai khi vẫn còn lần sai chưa gỡ (cùng ngày hay khác ngày): về mức 0, đến hạn hôm nay, số lần sai +1 (tối đa 5).
- **AC-15** Nhớ từ đến hạn còn n lần sai: còn n − 1, giữ mức, ngày ôn = hôm nay + khoảng của mức. Về 0 thì xoá lúc sai, còn > 0 thì giữ lúc sai cũ.
- **AC-16** Chưa chắc: lùi một mức ("Đã thuộc" về mức 3), ngày ôn = hôm nay + khoảng của mức mới, số lần sai và lúc sai giữ nguyên. Hôm nay đã trả lời từ này rồi (nhớ, chưa chắc hoặc sai) thì không đổi gì.
- **AC-17** Từ đã sai trong hôm nay mà đúng lại ở Flash card, Học thẻ, bài học hoặc lượt "Gặp lại lần nữa" thì lịch không đổi: từ vẫn ở trong Ôn tập. Ôn ở phiên Ôn tập mới hoặc màn hình khoá thì gỡ được (AC-15).
- **AC-18** "Đã thuộc" thì 60 ngày sau lần nhớ cuối lại đến hạn. Nhớ (lúc đến hạn hay tự ôn sớm) thì vẫn "Đã thuộc", mức nhớ về 100% và đếm lại 60 ngày.
- **AC-19** Độ nhớ giữ công thức của việc 86: 0,6^(số lần sai) × 0,8^(số ngày từ lần trả lời gần nhất / khoảng ôn). Vừa nhớ hoặc vừa chưa chắc mà không còn lần sai thì hiện 100%; đúng ngày đến hạn hiện 80%.

## Kết quả bài học vào lịch của từng từ
Áp dụng cho bài chủ đề, Ôn luyện toàn diện của bài tự tạo và của Sổ tay. Bỏ cách tính "trung bình từ 50 điểm là nhớ cả bài" (AC-17 của việc 84, AC-23 của việc 87).
- **AC-20** Nối cụm và Điền cụm: trả lời sai là sai (tính cho cụm đang hỏi, ở Nối cụm là cụm đang chọn bên trái); đúng mà đã dùng gợi ý cho cụm đó là chưa chắc; đúng không gợi ý là nhớ.
- **AC-21** Ghép câu: bị tính một lỗi (2 lần chạm sai) hoặc dùng gợi ý thì cụm của câu đó là chưa chắc, xếp đúng thì nhớ; không bao giờ là sai. Luyện nói không ảnh hưởng tới lịch.
- **AC-22** Kết quả của một từ là kết quả xấu nhất trong mọi lần trả lời của lượt học (sai > chưa chắc > nhớ), kể cả ở trò sau đó bỏ qua, trượt hoặc chơi lại. Từ khác không bị ảnh hưởng.
- **AC-23** Khi xong bài thì mỗi từ đã trả lời được ghi theo luật ở trên, kể cả AC-17. Bài chủ đề ghi vào thẻ và vào dòng tiến độ nếu đã có, không tạo dòng tiến độ mới. Từ chưa trả lời ở trò nào thì giữ nguyên lịch; riêng bài chủ đề, từ mới vẫn được thêm vào Sổ tay, mai ôn.
- **AC-24** Bỏ dở giữa chừng thì chưa ghi gì. Xoay màn hình hoặc tắt app rồi học tiếp thì kết quả từng từ vẫn còn.
- **AC-25** Điểm các bài, XP, streak, lịch sử và màn kết quả như cũ.

## Chọn từ, Ôn tập, màn hình khoá
- **AC-26** Khi học xong bài chủ đề thì các từ đó nằm trong "Đã học" ở màn "Chọn từ muốn ôn", không còn trong "Từ mới gợi ý".
- **AC-27** Thẻ tự thêm trong Sổ tay hiện trong "Đã học", tìm được, chọn được, ôn được ở "Từ bạn chọn" và hiện được trên màn hình khoá. Mỗi từ chỉ có một dòng.
- **AC-28** Từ có thẻ mà người học đã sửa cụm hoặc nghĩa thì Ôn tập, Chọn từ và màn hình khoá hiện theo thẻ.
- **AC-29** Thẻ mà nội dung gốc không còn (chủ đề bị ẩn, từ đã gỡ khỏi bài tự tạo) vẫn được ôn. Tiến độ không còn cả nội dung lẫn thẻ thì không tính vào số cần ôn.
- **AC-30** Chấm trên màn hình khoá hoặc ở "Từ bạn chọn" thì số cần ôn giảm như ôn ở App gợi ý.
- **AC-31** Từ "Đã thuộc" tới hạn 60 ngày có trong App gợi ý và bộ lọc "Đến hạn" của Sổ tay, lý do ghi "Đã thuộc, kiểm tra lại". Chưa tới hạn thì lý do vẫn là "Đã thuộc", Sổ tay ghi "kiểm tra lại ngày dd/MM".
- **AC-32** Cuối phiên ôn, nếu không từ nào đổi lịch (ví dụ ôn lại lượt nữa trong ngày) thì ghi "hôm nay đã ôn rồi, lịch ôn giữ nguyên", không ghi "lịch ôn đã được cập nhật".

## XP
- **AC-33** Có 2 XP khi chấm từ chưa từng có lịch, từ đến hạn, hoặc lần ôn sớm được tính như đến hạn (AC-11). Ôn sớm, ôn lặp trong ngày, từ đã sai hôm nay, thẻ `isNew` thì không có XP.

## Dữ liệu
- **AC-34** Nâng từ Room v9 lên v10 không mất dữ liệu. Không đổi Security Rules; dữ liệu gửi lên Firestore giữ đúng các trường cũ, ngày bắt đầu mức chỉ lưu trên máy.
- **AC-35** Khi nhận bản máy chủ mới hơn: chưa thuộc, mức không cao hơn và ngày ôn không muộn hơn trên máy thì giữ số lần sai và lúc sai của máy, còn lại thì về 0; ngày bắt đầu mức chỉ giữ khi cùng mức và chưa thuộc.

## Câu chuyện nhiều ngày (ngày 0 = ngày học, mọi lần ôn ở Ôn tập đều nhớ nếu không nói khác)
- **AC-36** Học bài đúng hết ngày 0, luyện lại Flash card ngay ngày 0: bị hỏi đúng các ngày 1, 4, 11, 25, 85. Không bị hỏi ngày nào khác.
- **AC-37** Học ngày 0, tự chọn ôn ngày 1: ngày 1 không bị hỏi lại, lần sau là ngày 4.
- **AC-38** Từ hẹn ngày 4, tự ôn ngày 2: ngày 4 không hỏi, ngày 5 hỏi.
- **AC-39** Tự ôn mỗi ngày từ ngày 1: không ngày nào bị hỏi thêm sau khi đã ôn, và "Đã thuộc" vào ngày 25.
- **AC-40** Mức 3 (14 ngày) đến hạn, nối nhầm một lần, rồi nhớ trong Ôn tập cùng ngày: 7 ngày sau hỏi, 14 ngày sau nữa hỏi rồi "Đã thuộc", tổng 21 ngày (trước là khoảng 26). Nhầm hai lần liền thì về mức đầu, phải nhớ hai lần mới gỡ hết.
- **AC-41** "Đã thuộc" ngày 25, ngày 85 bị sai: đến hạn ngay, mức 3, không về đầu.
- **AC-42** Làm bài có 4 từ, sai một từ ở trò Nối: từ đó đến hạn ngay hôm nay, ba từ kia theo luật của từ trả lời đúng.
- **AC-43** Học lại cả bài đúng ngày đến hạn và làm đúng: các từ lên mức, hôm đó không còn bị đòi ôn.

## Ngoài phạm vi
Gộp hai từ trùng chữ nhưng khác id (cùng cụm ở chủ đề và ở bài tự tạo), đồng bộ số lần sai giữa các máy, đổi các khoảng 1/3/7/14.
