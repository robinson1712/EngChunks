# Prompt: comment và vẽ luồng cho toàn bộ app

Copy khối "Prompt" bên dưới, đưa cho leader. Mỗi lần chạy một luồng.

## Mẫu đã làm (luồng Nối cụm), phải đọc trước

| Loại | File mẫu |
|---|---|
| Màn hình | `app/src/main/java/com/example/studyheros/ui/games/LessonMatchScreen.kt` |
| Luật (domain) | `app/src/main/java/com/example/studyheros/domain/MatchGame.kt` |
| ViewModel (trong bài học) | `app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt`: `saveProgress`, `finishGame`, `skip` |
| ViewModel (Flash card) | `app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt`: `review` |
| Repository, Store | `app/src/main/java/com/example/studyheros/data/local/ScheduleStore.kt` |
| Tài liệu luồng | `docs/luong/noi-cum.md` |

## Prompt

````text
Mục tiêu: thêm comment tiếng Việt và viết tài liệu luồng để người mới đọc code (và thầy)
thấy ngay: màn hình có nút gì, bấm thì gọi hàm nào, dữ liệu đi qua đâu.

LÀM LUỒNG: <tên luồng trong bảng "Danh sách luồng" của docs/luong/PROMPT.md>

TRƯỚC KHI VIẾT
- Đọc các file mẫu liệt kê trong docs/luong/PROMPT.md và làm giống cách viết đó.
- Đọc hết code của luồng, kể cả nơi mở màn (ui/AppRoot.kt) và nơi lưu dữ liệu.

QUY TẮC BẮT BUỘC
- Chỉ thêm hoặc sửa comment. Không sửa, không xoá code.
- Chữ trên nút chép đúng như trong code. Không chắc thì hỏi, không đoán.
- Tên người gọi phải tìm bằng cách search cả project, không suy ra từ tên file.
- Không ghi số dòng. Không giải thích cú pháp Kotlin.
- Thấy comment cũ sai so với code thì sửa cho đúng và báo lại. Tên hàm dễ hiểu nhầm thì ghi chú, không đổi tên.
- File dùng chung cho nhiều luồng: chỉ comment hàm thuộc luồng đang làm.

MẪU 1 - ĐẦU FILE MÀN HÌNH (đặt trước @Composable, dạng /* ... */)
/*
 * MÀN: <tên hiện trên app> (<một câu màn này làm gì>)
 *
 * AI MỞ MÀN NÀY
 *  - <tình huống>: <nơi mở>. Kết quả giao cho <ViewModel> -> <Repository/Store> -> bảng <tên>.
 * <Màn này lấy dữ liệu từ đâu; tự lưu hay chỉ báo ra ngoài>
 *
 * THAO TÁC TRÊN MÀN        | CHẠY GÌ          | KẾT QUẢ
 * "<chữ trên nút>"         | <hàm>            | <đổi gì trên màn, lưu gì>
 */

MẪU 2 - NGAY TRÊN MỖI CHỖ BẤM
// [Nút "<chữ trên nút>"] -> <hàm>; <điều kiện nút hiện ra, nếu có>

MẪU 3 - VIEWMODEL (đầu class nếu cả class thuộc luồng, và trên từng hàm public)
// PHỤC VỤ MÀN: <các màn>
// GỌI: <Repository> để lấy <gì>, ghi <gì>
// STATE: <từng biến và nghĩa>

// Gọi khi: <nút hoặc sự kiện> | Đọc: <gì> | Ghi: <Store, bảng nào>

MẪU 4 - REPOSITORY (đầu class)
// AI GỌI: <mọi nơi gọi>
// ĐỌC/GHI: <Store, DAO, bảng Room, collection Firestore>
// LUẬT DÙNG (domain): <tên file, để làm gì>

MẪU 5 - LUẬT TRONG DOMAIN
// <một đến hai dòng: nhận gì, trả gì, điểm dễ hiểu nhầm>

MẪU 6 - TÀI LIỆU docs/luong/<ten-luong>.md
# Luồng <tên>
<một câu: người học làm gì>
## Code nằm ở đâu          (bảng: file | việc)
## Thao tác -> hàm -> kết quả   (bảng, một dòng cho mỗi chỗ bấm)
## Sơ đồ                    (Mermaid, từ lúc bấm đến lúc dữ liệu được lưu)
Ghi rõ dữ liệu nào chỉ ở trên máy, dữ liệu nào đồng bộ lên Firestore.

XONG KHI
- Mọi chỗ bấm của luồng có trong bảng đầu file và có comment ngay trên nó.
- Lệnh sau (Git Bash) không in ra dòng nào (mọi dòng thêm hay bớt đều là comment):
  git diff -U0 -- '*.kt' | grep -E '^[+-]' | grep -vE '^(\+\+\+|---)' | grep -vE '^[+-]\s*(//|/\*|\*)'
- Build và unit test chạy qua, hoặc ghi rõ là chưa chạy và vì sao.
- Báo lại: đã làm file nào, chỗ nào không chắc, comment cũ nào đang sai.
- Làm theo quy tắc nhánh và commit trong AGENTS.md. Chưa commit, để người giao xem trước.
````

## Danh sách luồng

Đánh dấu `[x]` khi xong. Đường dẫn tính từ `app/src/main/java/com/example/studyheros/`. Sổ tay đã bỏ ở việc 90 nên không có trong bảng.

| Xong | Luồng | Màn hình | Nơi xử lý chính | Tài liệu |
|---|---|---|---|---|
| [x] | Nối cụm (mẫu) | `LessonMatchScreen`, `FlashCardMatchScreen` (phần gọi) | `LessonViewModel`, `FlashCardViewModel` | [noi-cum.md](noi-cum.md) |
| [x] | Mở app, đăng nhập | `LoginScreen` | `MainActivity`, `AppStartup`, `AuthViewModel`, `AuthRepository`, `UserRepository` | [mo-app-dang-nhap.md](mo-app-dang-nhap.md) |
| [x] | Trang chủ | `HomeScreen` | `HomeViewModel`, `UserStatsRepository` | [trang-chu.md](trang-chu.md) |
| [x] | Bài học | `LessonPickerScreen`, `LessonChunkPickerScreen`, `LessonFillBlankScreen`, `LessonSentenceBuildScreen`, `LessonSpeakingScreen`, `LessonResultScreen` | `LessonViewModel`, `LessonPickerViewModel`, `LessonChunkPickerViewModel`, `RecordingViewModel` | [bai-hoc.md](bai-hoc.md) |
| [x] | Flash card | `FlashCardHomeScreen`, `FlashCardTopicsScreen`, `FlashCardLessonsScreen`, `MyLessonsScreen`, `FlashCardWordListScreen`, `FlashCardFlipScreen`, `FlashCardTypingScreen`, `FlashCardMatchScreen`, `MyLessonEditScreen` | `FlashCardViewModel`, `MyLessonEditViewModel`, `VocabRepository`, `PhraseRepository` | [flash-card.md](flash-card.md) |
| [x] | Gợi ý từ bằng Gemini | `PhraseSuggestions` trong `MyLessonEditScreen` và `AdminLessonEditScreen`, `FullPracticeDialog`, `AiConsentDialog` | `PhraseHinter`, `ExampleAsker`, `LessonAsker`, `PhraseRepository`, `GeminiApi` | [goi-y-gemini.md](goi-y-gemini.md) |
| [x] | Ôn tập | `ReviewHomeScreen`, `ReviewDueListScreen`, `ReviewGameScreen`, `ReviewSessionScreen`, `ReviewWordPickerScreen` | `ReviewHomeViewModel`, `ReviewGameViewModel`, `ReviewSessionViewModel`, `ReviewWordPickerViewModel`, `ReviewRepository` | [on-tap.md](on-tap.md) |
| [x] | Xếp hạng | `LeaderboardScreen` | `LeaderboardViewModel`, `LeaderboardRepository` | [xep-hang.md](xep-hang.md) |
| [x] | Hồ sơ, cài đặt, màn hình khoá | `ProfileScreen`, `LockScreenVocabScreen` | `ProfileViewModel`, `LockScreenVocabViewModel`, `LockScreenVocabActivity`, `LockPageService`, `LockScreenWorker` | [ho-so-man-hinh-khoa.md](ho-so-man-hinh-khoa.md) |
| [x] | Quản lý bài học (admin) | `AdminLessonListScreen`, `AdminLessonEditScreen` | `AdminLessonListViewModel`, `AdminLessonEditViewModel`, `AdminRepository` | [quan-ly-bai-hoc.md](quan-ly-bai-hoc.md) |
| [x] | Đồng bộ (không có màn) | không | `ContentSync`, `UserSync`, `UserSyncMerge` | [dong-bo.md](dong-bo.md) |
