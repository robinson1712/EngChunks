# AC việc 103: 30 lượt Gemini mỗi ngày theo tài khoản

Gộp từ bản của lead (17 mục) và bản của coder (38 mục), viết độc lập; coder phản biện một lượt (AC-3, 8, 11, 12 sửa theo góp ý). Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). Với người đã đăng nhập, việc này thay phần số lượt trong AC-8, AC-17, AC-19 và phần Security Rules trong AC-25 của [việc 93](93-gemini-firebase-ai-logic.md); khách vẫn theo việc 93.

## Vì sao có việc này
Việc 93 đếm 30 lượt theo máy: hai người dùng chung máy thì chung lượt, một người hai máy thì được 60 lượt, cài lại app là có lại đủ lượt. Đếm theo tài khoản trên Firestore thì mỗi người có phần riêng và phần đó đi theo họ.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Đồng hồ máy sai ngày | máy chủ từ chối, không gửi | hỏi ngày của máy chủ rồi đếm theo ngày đó | Lead: không tốn thêm một vòng mạng ở mọi lượt chỉ vì trường hợp hiếm |
| Nhiều lượt cùng lúc | giao dịch | giao dịch, lượt nào cũng phải được đếm | Coder: thử trên emulator thấy giao dịch thua bị rules từ chối và SDK không thử lại, nên app phải tự thử lại |
| Đổi tài khoản trong lúc chờ | không xét | bỏ lượt đó | Lead: rời màn đã huỷ lượt rồi |
| Chỗ lưu | `usage/ai` | `ai/usage` | Lead: sau này đếm việc khác thì thêm tài liệu cạnh đó |

## Từ dùng
- **Bộ đếm tài khoản**: tài liệu Firestore `users/{uid}/usage/ai` ở project chính, gồm `day` (chuỗi `yyyy-MM-dd`) và `used` (số nguyên).
- **Bộ đếm máy**: `day`, `used` trong DataStore `ai_suggest` như việc 93.
- **Hôm nay**: ngày theo giờ Việt Nam. **Lượt hỏi**: như việc 93, kể cả soạn cả bài của việc 100.

## Đếm theo tài khoản
- **AC-1** Khi người đã đăng nhập gửi một lượt hỏi thì trước khi gửi, `used` của bộ đếm tài khoản tăng đúng 1; bộ đếm máy không đổi.
- **AC-2** Khi tài khoản chưa có bộ đếm, hoặc bộ đếm ghi ngày trước hôm nay, thì lượt đó được gửi và bộ đếm thành `day` = hôm nay, `used` = 1.
- **AC-3** Khi bộ đếm của hôm nay đã là 30 thì không gửi, không ghi gì và báo như AC-18 việc 93 (không kèm "Thử lại").
- **AC-4** Khi xoá dữ liệu app, cài lại hoặc sang máy khác trong cùng ngày thì số lượt đã dùng của tài khoản giữ nguyên.
- **AC-5** Khi nhiều lượt của cùng tài khoản chạy cùng lúc (nhiều máy hoặc nhiều việc) thì mỗi lượt được gửi đều được đếm, tổng trong ngày không quá 30. Đang là 29 mà có hai lượt thì đúng một lượt được gửi, lượt kia báo hết lượt.
- **AC-6** Khi máy chủ từ chối một lần trừ lượt thì app đọc lại bộ đếm và thử lại, tối đa 3 lần cả thảy, vì lượt thua trong AC-5 cũng bị báo là từ chối.
- **AC-7** Thứ tự xét vẫn như AC-6 việc 93: gợi ý đã lưu, mạng, đồng ý, số lượt. Dừng trước bước số lượt thì không đọc, không ghi bộ đếm nào.

## Khách và đổi tài khoản
- **AC-8** Khi chưa đăng nhập thì đếm bằng bộ đếm máy đúng như việc 93 và không đọc, không ghi bộ đếm nào trên Firestore.
- **AC-9** Khi đăng xuất, đăng nhập hay đổi tài khoản giữa ngày thì mỗi tài khoản và khách có số lượt riêng, quay lại thì đếm tiếp số cũ.

## Đồng hồ máy sai
- **AC-10** Khi đồng hồ bị lùi mà bộ đếm đang ghi đúng hôm nay thì vẫn đếm tiếp vào ngày đó (như AC-19 việc 93).
- **AC-11** Khi ngày app định ghi không phải hôm nay theo giờ máy chủ thì máy chủ từ chối, app không gửi và báo như AC-12: chỉnh giờ không có thêm lượt. Đồng hồ sai mà bộ đếm đã 30 thì báo câu của AC-3 hay AC-12 đều được, miễn là không gửi.

## Không trừ được lượt
- **AC-12** Khi không trừ được lượt (rớt mạng, quá 10 giây tính cả các lần thử lại, rules từ chối, lỗi khác của Firestore) thì không gửi và báo "Chưa lấy được gợi ý, bạn vẫn tự nhập được." kèm "Thử lại". Không chuyển sang bộ đếm máy, không dùng bản đệm offline, app không văng. Quá giờ thì lượt đó có thể đã bị trừ và không hoàn lại.
- **AC-13** Khi lượt bị huỷ (đổi từ, rời màn, đóng hộp thoại) trong lúc đang trừ thì không gửi; lượt đó có thể đã bị trừ và không hoàn lại.
- **AC-14** Khi viết câu cho cả bài mà hết lượt hoặc không trừ được lượt giữa chừng thì giữ các câu đã viết và báo đúng câu của AC-3 hoặc AC-12.

## Security Rules
- **AC-15** Chỉ chủ tài khoản đọc được bộ đếm của mình (kể cả khi chưa có); người khác, admin và người chưa đăng nhập không đọc, không ghi được. Không ai xoá được.
- **AC-16** Bộ đếm phải có đúng hai trường `day` và `used`, đúng kiểu, `day` là hôm nay theo giờ máy chủ, `used` từ 1 đến 30.
- **AC-17** Tạo mới hoặc sang ngày mới thì `used` phải bằng 1. Cùng ngày thì `used` phải bằng số cũ cộng 1; giữ nguyên, giảm hoặc nhảy cóc đều bị từ chối.
- **AC-18** Tài liệu khác trong `users/{uid}/usage` không ai đọc, ghi được.

## Lên bản mới và phần còn lại
- **AC-19** Khi cài đè bản mới thì tài khoản bắt đầu từ 0 lượt, không chép số từ bộ đếm máy; lựa chọn đồng ý, gợi ý đã lưu và bộ đếm máy giữ nguyên.
- **AC-20** Rules phải được đưa lên trước khi cài bản app mới, nếu không người đã đăng nhập không dùng được gợi ý (AC-12); `firebase/README.md` ghi điều này. Bản app cũ vẫn chạy bình thường với rules mới.
- **AC-21** Firestore chỉ nhận ngày và số lượt, không nhận từ đã hỏi hay kết quả. Nội dung gửi cho Gemini không đổi, không kèm uid.
- **AC-22** Có hay không có `google-services-ai.json` thì bộ đếm tài khoản luôn ở project chính. Không có `google-services.json` thì vẫn như AC-4 việc 93.
- **AC-23** README, `docs/luong/goi-y-gemini.md` và KDoc không còn nói 30 lượt là của máy đối với người đã đăng nhập.

## Ngoài phạm vi
Chặn app đã bị sửa (rules chỉ giữ con số, không chặn được lượt gọi thẳng sang Gemini; muốn chặn thì phải gọi Gemini qua Cloud Functions), chặn một người tạo nhiều tài khoản hoặc dùng thêm 30 lượt khách, hạn mức riêng cho admin, hoàn lượt khi lỗi, hiện số lượt còn lại, báo riêng khi đồng hồ máy sai.
