# AC việc 93: Gợi ý Gemini qua Firebase AI Logic, bỏ dán khoá

Gộp từ bản của lead và bản của coder (23 mục), viết độc lập; coder phản biện một lượt (AC-6, 10, 15, 17, 19, 21 sửa theo góp ý). Quy trình: [AI_WORKFLOW.md](../AI_WORKFLOW.md). Thay AC-7 của [việc 84](84-on-luyen-toan-dien-bai-hoc-cua-ban.md) và phần hỏi khi ngừng gõ, dán khoá của việc 80.

[Việc 103](103-luot-gemini-theo-tai-khoan.md) thay phần số lượt cho người đã đăng nhập.

## Vì sao có việc này
Người học tiếng Anh không nên phải đi tạo khoá Gemini. App không có server, còn để khoá trong Firestore hay Remote Config thì ai cũng lấy ra được. Firebase AI Logic đứng giữa app và Gemini: không khoá nào nằm trong app. Đổi lại, cả app dùng chung một hạn mức nên phải hỏi ít đi.

## Khác nhau giữa hai bản và cách chọn
| Điểm | Lead | Coder | Chọn |
|------|------|-------|------|
| Sang ngày mới | 00:00 giờ Việt Nam | 00:00 giờ của máy | Lead: streak, XP và lịch ôn của app đều tính ngày theo giờ Việt Nam |
| Từ đã lưu gợi ý | bấm nút mới hiện | hiện ngay khi gõ | Coder: không gửi gì, không tốn lượt |
| Kết quả rỗng ("không có cụm nào") | chỉ nhớ tới khi tắt app | lưu như kết quả khác | Lead: Gemini lỡ trả rỗng một lần thì từ đó không bao giờ được gợi ý nữa |
| Tắt đồng ý khi đang hỏi | không xét | huỷ lượt đang chờ | Lead: rời màn soạn bài hoặc đóng hộp thoại đã huỷ lượt rồi |

## Từ dùng
- **Lượt hỏi**: một yêu cầu gửi tới Google: một lần gợi ý cụm, một lần gợi ý câu, hoặc một nhóm tối đa 10 từ khi viết câu cho cả bài.
- **Ba nút hỏi**: "✨ Gợi ý cụm", "✨ Gợi ý câu" (soạn bài) và "✨ Để Gemini viết câu" (hộp thoại Ôn luyện toàn diện); "Thử lại" tính như bấm lại nút.

## Đường gọi
- **AC-1** Khi hỏi Gemini thì yêu cầu đi qua Firebase AI Logic (`GenerativeBackend.googleAI()`), vẫn model `gemini-3.5-flash-lite`, cùng câu lệnh, cấu trúc JSON và cách lọc kết quả như trước. Mã nguồn và app không chứa khoá Gemini nào; khoá Firebase nằm trong app thì không được gọi thẳng Gemini (Generative Language API phải từ chối khoá đó).
- **AC-2** Khi mở Hồ sơ thì không còn dòng "Khoá Gemini", hộp thoại dán khoá hay nút Thử/Xoá khoá.
- **AC-3** Khi cài đè bản cũ đang có khoá thì sau lần mở app đầu tiên tệp khoá không còn trên máy; dữ liệu và cài đặt khác giữ nguyên.
- **AC-4** Khi build không có `google-services.json` thì app vẫn build và chạy, không hiện ba nút hỏi và mục "Gợi ý AI" trong Hồ sơ.

## Project riêng cho Gemini (thêm sau khi thử thật)
Google không cho project chính (`studyheros-2a758`) dùng gói Gemini miễn phí: "The Gemini API free tier is not available for this project". Điều kiện này xét theo từng project, nên phần Gemini gọi sang một project Firebase khác; đăng nhập, Firestore và dữ liệu vẫn ở project chính.

- **AC-26** Khi build có `app/google-services-ai.json` (tệp cấu hình Android tải từ project thứ hai, cùng `applicationId`) thì mọi lượt hỏi Gemini đi qua project đó; đăng nhập, Firestore và đồng bộ vẫn dùng project trong `google-services.json`.
- **AC-27** Khi không có `google-services-ai.json` thì build vẫn được và Gemini gọi qua project chính như trước.
- **AC-28** Khi có `google-services-ai.json` mà không có `google-services.json` thì app coi như chưa cấu hình Firebase (giống AC-4), không báo nhầm là đã nối máy chủ và không văng.
- **AC-29** App Check được cài cho cả hai project trước lượt gọi đầu tiên của mỗi project. Bản debug in ra Logcat debug token riêng của từng project.
- **AC-30** Khi `google-services-ai.json` thiếu trường cần dùng hoặc không có `applicationId` của app thì build dừng và nói rõ tệp nào sai, không tạo ra app gọi nhầm project. `google-services-ai.json` không được đưa lên git.
- **AC-31** (thêm ở việc 94) Khi build bản debug với `-PaiDebugToken=<token>` thì máy nào cài APK đó cũng dùng token này ở project gọi Gemini, không phải đăng ký từng máy. Build không có tham số này, hoặc bản release, thì APK không chứa token nào.

## Đồng ý trước khi gửi
- **AC-5** Khi chưa đồng ý mà bấm một trong ba nút hỏi thì hiện hộp thoại nói rõ: chữ bạn gõ, từ và nghĩa trong bài được gửi tới Google; Google có thể dùng để cải thiện sản phẩm và có người đọc; đừng nhập thông tin riêng tư; đồng ý rồi thì app tự gửi mỗi khi ngừng gõ, tắt được trong Hồ sơ. Trước khi bấm "Đồng ý" thì không gửi gì.
- **AC-6** Khi bấm nút hỏi thì xét lần lượt: gợi ý đã lưu, mạng, đồng ý, số lượt; vướng bước nào thì dừng ở bước đó (mất mạng thì chưa hỏi đồng ý). Khi bấm "Đồng ý" thì lựa chọn được nhớ qua các lần mở app và việc vừa bấm chạy tiếp luôn. Khi bấm "Để sau", Back hoặc bấm ra ngoài thì không gửi, không trừ lượt, nút hỏi hiện lại và lần bấm sau hỏi lại. Xoay màn hình khi hộp thoại đang mở thì hộp thoại và việc đang chờ còn nguyên.
- **AC-7** Khi mở Hồ sơ thì mục "Gợi ý AI" có công tắc, tắt khi chưa đồng ý. Bật thì hiện đúng hộp thoại ở AC-5, bấm "Đồng ý" mới bật. Tắt thì lần hỏi sau phải đồng ý lại.
- **AC-8** Lựa chọn đồng ý và số lượt đã dùng là của máy, không theo tài khoản và không vào bản sao lưu Google.

## Gợi ý cụm: đồng ý rồi thì tự hỏi, chưa thì bấm mới hỏi
Bản đầu của việc 93 lúc nào cũng phải bấm. Việc 95 đổi theo yêu cầu người dùng: đã đồng ý thì ngừng gõ là tự hỏi.

- **AC-9** Khi chưa đồng ý mà gõ ô "Tiếng Anh", dù ngừng bao lâu, thì không gửi gì và không tự bật hộp thoại.
- **AC-9b** Khi đã đồng ý, gõ chữ hợp lệ (như AC-10) chưa có gợi ý lưu và ngừng gõ 1 giây thì tự hỏi, hiện như AC-11. Chưa đủ 1 giây mà gõ sang từ khác thì tính lại từ đầu; xoá ô hoặc xoá dòng thì không hỏi. Trong lúc chờ không hiện gì.
- **AC-10** Khi chưa đồng ý và người học vừa gõ vào ô của một dòng, chữ hợp lệ (từ 2 ký tự, có chữ cái, không quá 80) và chưa có gợi ý lưu thì dưới ô của riêng dòng đó hiện nút "✨ Gợi ý cụm". Chữ không hợp lệ hoặc ô trống thì không có nút. Mở bài để sửa hay vừa chọn một cụm thì không tự hiện nút.
- **AC-11** Khi bấm nút, hoặc "Thử lại", thì nút đổi thành "Đang tìm cụm từ…" ngay (bấm nhiều lần cũng chỉ một lượt), rồi hiện tối đa 6 cụm, hoặc "Không có cụm nào để gợi ý cho từ này."
- **AC-12** Khi đổi sang từ khác, xoá dòng, chọn một cụm hoặc rời màn thì gợi ý của từ cũ mất ngay, lượt đang hỏi bị huỷ và kết quả của nó không bao giờ hiện ra. Chỉ đổi hoa/thường, dấu câu, khoảng trắng (`Vocab.normalize` không đổi) thì giữ nguyên. Mỗi lúc chỉ một dòng có nút hoặc gợi ý.
- **AC-13** Khi xoay màn hình thì nút, gợi ý hoặc lượt đang hỏi giữ nguyên, không hỏi thêm.

## Lưu gợi ý cụm trên máy
- **AC-14** Khi từ đang gõ (so theo `Vocab.normalize`) đã có gợi ý lưu thì gợi ý hiện ngay, không cần bấm, không trừ lượt, kể cả sau khi mở lại app, khi mất mạng, hết lượt hoặc chưa đồng ý.
- **AC-15** Gợi ý lấy từ chỗ lưu vẫn lọc theo lúc hiện: bỏ cụm các chủ đề đã dạy và cụm nằm ở dòng khác của bài. Lọc xong không còn cụm nào thì hiện "Không có cụm nào để gợi ý cho từ này.", không hiện nút và không hỏi lại; kết quả rỗng còn nhớ trong lần mở app này cũng vậy.
- **AC-16** Lưu tối đa 200 từ; thêm từ thứ 201 thì bỏ từ lâu không dùng nhất. Kết quả rỗng chỉ nhớ tới khi tắt app. Lượt lỗi thì không lưu. Tệp lưu hỏng thì coi như chưa có gì, app không văng; mục hỏng thì bỏ mục đó.

## Giới hạn mỗi ngày
- **AC-17** Mỗi máy được 30 lượt hỏi mỗi ngày, chung cho cả ba nút và lượt tự hỏi khi ngừng gõ. Lượt đã gửi đi thì trừ, kể cả khi Google báo lỗi, rớt mạng giữa chừng, quá 30 giây hoặc bị huỷ. Lấy từ chỗ lưu, máy không có mạng lúc bấm hoặc chưa đồng ý thì không gửi, không trừ.
- **AC-18** Khi hết 30 lượt thì không gửi nữa và báo "Hôm nay đã dùng hết 30 lượt gợi ý, mai bạn dùng tiếp nhé." không kèm "Thử lại"; vẫn tự nhập và Lưu được.
- **AC-19** Sang ngày mới theo giờ Việt Nam thì có lại đủ 30 lượt. Mở lại app hay đổi tài khoản trong ngày thì số lượt đã dùng giữ nguyên. Chỉ khi hôm nay sau ngày đã ghi thì mới đếm lại từ 0; đồng hồ máy bị lùi về trước thì đếm tiếp số cũ và giữ nguyên ngày đã ghi, nên chỉnh lại đúng ngày cũng không có thêm lượt.
- **AC-20** Khi viết câu cho cả bài mà hết lượt giữa chừng thì giữ các câu đã viết và báo như AC-18 trong hộp thoại.

## Lỗi
- **AC-21** Khi Firebase từ chối và thông điệp lỗi có nhắc "App Check" (không phân biệt hoa/thường) thì báo "Máy này chưa được xác nhận nên chưa dùng được gợi ý, bạn vẫn tự nhập được." kèm "Thử lại". Thông điệp có cả "App Check" lẫn "quota" thì tính là App Check. Lỗi từ chối khác thì dùng câu chung ở AC-22.
- **AC-22** Khi hết hạn mức của Google (thông điệp lỗi có "quota" hoặc "exhausted", không phân biệt hoa/thường) thì báo "Hết lượt gợi ý miễn phí, thử lại sau."; mất mạng thì "Cần có mạng để lấy gợi ý."; lỗi khác, kể cả AI Logic chưa bật hoặc quá 30 giây, thì "Chưa lấy được gợi ý, bạn vẫn tự nhập được." Cả ba kèm "Thử lại", app không văng.

## Không làm hỏng tính năng cũ
- **AC-23** Chọn một cụm vẫn điền cả bốn ô; các luật khác của việc 84 giữ nguyên.
- **AC-24** README và chữ trong app không còn hướng dẫn tạo hay dán khoá; README ghi cách bật AI Logic, App Check, đăng ký debug token, và dữ liệu nào được gửi tới Google.
- **AC-25** Không đổi database Room, đồng bộ và Security Rules.

## Ngoài phạm vi
Giới hạn lượt ở phía máy chủ (xoá dữ liệu app thì có lại 30 lượt; hạn mức mỗi người mỗi phút chỉnh trong Google Cloud Console), bắt đăng nhập mới được dùng, lưu câu ví dụ đã hỏi, đồng bộ gợi ý và số lượt giữa các máy, hiện số lượt còn lại, đổi model từ xa, cấu hình ký bản release.
