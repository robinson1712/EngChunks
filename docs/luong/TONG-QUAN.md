# Bản đồ luồng dữ liệu EngChunks

Mỗi luồng có: sơ đồ, ảnh màn hình, và bảng "bấm nút nào thì chạy gì". Mở bằng **Preview của VS Code (Ctrl+Shift+V)** để nhấp được.

- **Nhấp ảnh màn hình**: mở file giao diện của màn đó.
- **Nhấp chữ màu xanh**: nhảy tới đúng dòng code.
- Số ①②③ trong dòng "Nhấp để tới code" khớp với số trên sơ đồ ngay phía trên.

> Ảnh chụp trước đợt làm lại giao diện (việc 107), nên biểu tượng và màu khác app hiện tại một chút. Nút và chức năng vẫn vậy. Số dòng đúng tại lúc viết; sửa code thì có thể lệch vài dòng, khi đó tìm theo tên hàm.

<a id="muc-luc"></a>

## Mục lục

Nhấp ảnh để nhảy tới luồng. Đọc lần đầu thì bắt đầu từ [1. Bức tranh chung](#tong-quan).

<table><tr><td align="center"><a href="#lay-du-lieu"><img src="../../images/LessonPickerScreen.jpg" width="125" alt="2. Lấy dữ liệu bài học"></a><br><a href="#lay-du-lieu"><b>2. Lấy dữ liệu bài học</b></a></td><td align="center"><a href="#ghi-du-lieu"><img src="../../images/LessonResultScreen.jpg" width="125" alt="3. Ghi dữ liệu"></a><br><a href="#ghi-du-lieu"><b>3. Ghi dữ liệu</b></a></td><td align="center"><a href="#sync"><img src="../../images/ProfileScreen.jpg" width="125" alt="4. Firestore sync"></a><br><a href="#sync"><b>4. Firestore sync</b></a></td><td align="center"><a href="#streak"><img src="../../images/HomeScreen.jpg" width="125" alt="5. Streak, XP"></a><br><a href="#streak"><b>5. Streak, XP</b></a></td><td align="center"><a href="#hoc-bai"><img src="../../images/LessonMatchScreen.jpg" width="125" alt="6. Học bài"></a><br><a href="#hoc-bai"><b>6. Học bài</b></a></td></tr></table>

<table><tr><td align="center"><a href="#on-tap"><img src="../../images/ReviewHomeScreen.jpg" width="125" alt="7. Ôn tập"></a><br><a href="#on-tap"><b>7. Ôn tập</b></a></td><td align="center"><a href="#flash-card"><img src="../../images/FlashCardHomeScreen.jpg" width="125" alt="8. Flash card, bài tự tạo"></a><br><a href="#flash-card"><b>8. Flash card, bài tự tạo</b></a></td><td align="center"><a href="#dang-nhap"><img src="../../images/LoginScreen.jpg" width="125" alt="9. Đăng nhập"></a><br><a href="#dang-nhap"><b>9. Đăng nhập</b></a></td><td align="center"><a href="#xep-hang"><img src="../../images/LeaderboardScreen.jpg" width="125" alt="10. Xếp hạng"></a><br><a href="#xep-hang"><b>10. Xếp hạng</b></a></td><td align="center"><a href="#tao-bo-tu"><img src="../../images/MyLessonEditScreen.jpg" width="125" alt="11. Tạo bộ từ riêng"></a><br><a href="#tao-bo-tu"><b>11. Tạo bộ từ riêng</b></a></td></tr></table>

<a id="tong-quan"></a>

## 1. Bức tranh chung

Một câu để nhớ: **màn hình đọc và ghi Room trên máy, còn `UserSync` và `ContentSync` chạy nền để Room khớp với Firestore.** Riêng bài tự tạo đi thẳng Firestore.

![Sơ đồ](so-do/1-tong-quan.svg)

**Nhấp để tới code:** [① Điều hướng các màn](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L250) · [④ Các bảng Room](../../app/src/main/java/com/example/studyheros/data/local/db/AppDatabase.kt#L46) · [⑤ UserSync](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L72) · [⑥ ContentSync](../../app/src/main/java/com/example/studyheros/data/sync/ContentSync.kt#L34) · [⑦ MyLessonRepository](../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L49) · [⑧ Cloud.firestore](../../app/src/main/java/com/example/studyheros/data/remote/Cloud.kt#L69) · [quyền đọc ghi](../../firebase/firestore.rules#L64)

So với web: màn hình là component React, ViewModel là custom hook, Repository là service, Room là IndexedDB, `firestore.rules` là lớp kiểm quyền ở backend.

| Dữ liệu | Trên máy | Trên Firestore | Luồng |
|---|---|---|---|
| Bài học, cụm | `topics`, `questions`, `chunks` | `topics`, `questions`, `chunks` | [2](#lay-du-lieu) |
| Streak, XP | `progress`, `day_xp` | `users/{uid}`, `users/{uid}/days` | [5](#streak) |
| Lịch ôn từng từ | `vocab_progress` | `users/{uid}/vocab` | [7](#on-tap) |
| Lịch sử lượt học | `session_results` | `users/{uid}/results` | [6](#hoc-bai) |
| Lượt học đang dở | `lesson_session` | không gửi | [6](#hoc-bai) |
| Từ tự chọn để ôn | `vocab_picks` | không gửi | [7](#on-tap) |
| Bài tự tạo | bản đệm của Firestore | `users/{uid}/lessons` | [8](#flash-card) |
| Điểm xếp hạng | tính từ `progress` | `leaderboard/{tuần}/entries/{uid}` | [10](#xep-hang) |

[⬆ Về mục lục](#muc-luc)

---

<a id="lay-du-lieu"></a>

## 2. Lấy dữ liệu bài học

Màn hình không chờ mạng: nó đọc `snapshot` trong bộ nhớ, `snapshot` đọc từ Room, còn Room được tải mới từ Firestore ở nền.

![Sơ đồ](so-do/2-lay-du-lieu.svg)

**Nhấp để tới code:** [② pull](../../app/src/main/java/com/example/studyheros/data/sync/ContentSync.kt#L54) · [② fetch: ba lệnh đọc Firestore](../../app/src/main/java/com/example/studyheros/data/sync/ContentSync.kt#L90) · [③ ghi Room](../../app/src/main/java/com/example/studyheros/data/sync/ContentSync.kt#L76) · [④ snapshot](../../app/src/main/java/com/example/studyheros/data/repository/ContentRepository.kt#L37) · [④ refresh](../../app/src/main/java/com/example/studyheros/data/repository/ContentRepository.kt#L60) · [bài mẫu lần đầu](../../app/src/main/java/com/example/studyheros/data/repository/ContentRepository.kt#L64)

| Màn | Lấy gì | Dòng lấy |
|---|---|---|
| Trang chủ | streak, số thẻ cần ôn, chủ đề, bài đang dở | [HomeViewModel.state](../../app/src/main/java/com/example/studyheros/ui/home/HomeViewModel.kt#L42) |
| Chọn bài | chủ đề và bài | [LessonPickerViewModel.content](../../app/src/main/java/com/example/studyheros/ui/questions/LessonPickerViewModel.kt#L13) |
| Chọn cụm | cụm của bài | [LessonViewModel.chunks](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L91) |
| Chọn cụm | nhãn "đã học" | [LessonChunkPickerViewModel.learned](../../app/src/main/java/com/example/studyheros/ui/chunks/LessonChunkPickerViewModel.kt#L20) |
| 4 bài luyện | các cụm đã chọn | [AppRoot picked()](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L288) |
| Flash card | chủ đề, bài, từ | [topics](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L71), [lessonDecks](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L80) |
| Ôn tập | mọi từ: cụm chủ đề + từ tự tạo | [VocabRepository.all](../../app/src/main/java/com/example/studyheros/data/repository/VocabRepository.kt#L21) |

**Khi nào tải từ Firestore:** [mở app hoặc có mạng lại](../../app/src/main/java/com/example/studyheros/MainActivity.kt#L71), [quyền admin đổi](../../app/src/main/java/com/example/studyheros/data/repository/UserRepository.kt#L87), [nút "Cập nhật" ở Hồ sơ](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L183). Các lần tự gọi trong vòng 1 phút chỉ tải một lần.

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L72"><img src="../../images/HomeScreen.jpg" width="170" alt="Trang chủ"></a><br><b>Trang chủ</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L72">mở code</a> · <a href="../../images/HomeScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/questions/LessonPickerScreen.kt#L61"><img src="../../images/LessonPickerScreen.jpg" width="170" alt="Chọn bài"></a><br><b>Chọn bài</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/questions/LessonPickerScreen.kt#L61">mở code</a> · <a href="../../images/LessonPickerScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/chunks/LessonChunkPickerScreen.kt#L59"><img src="../../images/LessonChunkPickerScreen.jpg" width="170" alt="Chọn cụm"></a><br><b>Chọn cụm</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/chunks/LessonChunkPickerScreen.kt#L59">mở code</a> · <a href="../../images/LessonChunkPickerScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardTopicsScreen.kt#L32"><img src="../../images/FlashCardTopicsScreen.jpg" width="170" alt="Flash card: chủ đề"></a><br><b>Flash card: chủ đề</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardTopicsScreen.kt#L32">mở code</a> · <a href="../../images/FlashCardTopicsScreen.jpg">ảnh lớn</a></td></tr></table>

### Trang chủ: bấm gì

| Bấm gì | Chạy hàm | Kết quả |
|---|---|---|
| [Thẻ một chủ đề](../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L156) | [onOpenTopic](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L300) | Mở Chọn bài của chủ đề đó |
| ["Tiếp tục bài đang học"](../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L120) | [onContinue](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L301) | Mở đúng bước đang dở |
| ["Ôn ngay"](../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L189) | [onOpenReview](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L303) | Mở Ôn tập |
| ["Flash card"](../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L134) | [onOpenVocab](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L304) | Mở Flash card |
| ["Xếp hạng tuần"](../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L140) | [onOpenLeaderboard](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L305) | Mở Xếp hạng |
| [Ảnh đại diện](../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L104) | [onOpenProfile](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L302) | Mở Hồ sơ |

[⬆ Về mục lục](#muc-luc)

---

<a id="ghi-du-lieu"></a>

## 3. Ghi dữ liệu

Bấm xong là ghi vào Room ngay, mất mạng vẫn lưu. `UserSync` gửi lên Firestore sau đó khoảng 8 giây.

![Sơ đồ](so-do/3-ghi-du-lieu.svg)

**Nhấp để tới code:** [① finish](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L181) · [② answer](../../app/src/main/java/com/example/studyheros/data/repository/ReviewRepository.kt#L56) · [③ review](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L141) · [④ toggle](../../app/src/main/java/com/example/studyheros/data/repository/VocabRepository.kt#L50) · [⑤ save](../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L128)

| Nơi ghi | Dòng ghi | Ghi gì |
|---|---|---|
| ScheduleStore | [answer](../../app/src/main/java/com/example/studyheros/data/local/ScheduleStore.kt#L37), [learn](../../app/src/main/java/com/example/studyheros/data/local/ScheduleStore.kt#L44) | mức nhớ, ngày hẹn ôn |
| ProgressStore | [record](../../app/src/main/java/com/example/studyheros/data/local/AccountStorage.kt#L70) → [save](../../app/src/main/java/com/example/studyheros/data/local/AccountStorage.kt#L80) | streak, XP |
| SessionResultStore | [add](../../app/src/main/java/com/example/studyheros/data/local/SessionResultStore.kt#L19) | điểm, cụm đã dùng, lời đọc |
| SessionStore | [save](../../app/src/main/java/com/example/studyheros/data/local/SessionStore.kt#L26) | lượt học đang dở |
| MyLessonRepository | [save](../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L77) → [lệnh set Firestore](../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L186) | bài tự tạo |

**Khách** (chưa đăng nhập): streak, XP và lịch sử bị bỏ qua ở [canSaveHistory](../../app/src/main/java/com/example/studyheros/data/local/AccountStorage.kt#L41). Lịch ôn có ghi, nhưng bị xoá ở lần mở app sau tại [wipeGuestData](../../app/src/main/java/com/example/studyheros/data/local/AccountStorage.kt#L32).

[⬆ Về mục lục](#muc-luc)

---

<a id="sync"></a>

## 4. Firestore sync

Hai chiều: lấy phần máy còn thiếu về Room, gửi phần server còn thiếu lên. Streak và lịch ôn **không realtime**, chỉ cập nhật khi hàm này chạy.

![Sơ đồ](so-do/4-firestore-sync.svg)

**Nhấp để tới code:** [② đọc Firestore](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L131) · [③ gộp](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L171) · [④ ghi Room](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L173) · [⑤ gửi lên](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L188) · [⑤ pushProgress](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L251) · [⑤ pushLeaderboard](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L269)

| ① Khi nào chạy | Chờ | Dòng gọi |
|---|---|---|
| Đăng nhập, hoặc mở app khi đã đăng nhập | ngay | [UserRepository](../../app/src/main/java/com/example/studyheros/data/repository/UserRepository.kt#L63) |
| Có mạng (lại) | 1 giây | [MainActivity](../../app/src/main/java/com/example/studyheros/MainActivity.kt#L72) |
| Bảng dữ liệu học trên máy đổi | 8 giây | [UserSync.watch](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L96) |
| Mở Xếp hạng tuần này | ngay | [LeaderboardViewModel](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardViewModel.kt#L62) |
| Nút "Đồng bộ" ở Hồ sơ | ngay | [syncNow](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileViewModel.kt#L106) |

| ③ Hai bên khác nhau thì lấy | Luật |
|---|---|
| Lịch ôn từng từ | [bản sửa sau cùng](../../app/src/main/java/com/example/studyheros/data/sync/UserSyncMerge.kt#L32) |
| Lịch sử lượt học | [giữ cả hai bên](../../app/src/main/java/com/example/studyheros/data/sync/UserSyncMerge.kt#L43) |
| XP từng ngày | [số lớn hơn](../../app/src/main/java/com/example/studyheros/data/sync/UserSyncMerge.kt#L49) |
| Streak | [bên học gần đây hơn](../../app/src/main/java/com/example/studyheros/data/sync/UserSyncMerge.kt#L57) |
| XP tổng, kỷ lục streak | [số lớn hơn](../../app/src/main/java/com/example/studyheros/data/sync/UserSyncMerge.kt#L74) |

**Cái nào realtime?** Chỉ hai thứ nghe Firestore liên tục: [role của tài khoản](../../app/src/main/java/com/example/studyheros/data/repository/UserRepository.kt#L82) và [bài tự tạo](../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L164).

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L98"><img src="../../images/ProfileScreen.jpg" width="170" alt="Hồ sơ: Đồng bộ, Cập nhật"></a><br><b>Hồ sơ: Đồng bộ, Cập nhật</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L98">mở code</a> · <a href="../../images/ProfileScreen.jpg">ảnh lớn</a></td></tr></table>

| Bấm gì | Chạy hàm | Kết quả |
|---|---|---|
| ["Đồng bộ"](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L204) | [syncNow → UserSync.sync](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileViewModel.kt#L106) | Đồng bộ dữ liệu học ngay |
| ["Cập nhật"](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L183) | [refreshContent → ContentSync.pull](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileViewModel.kt#L99) | Tải bài học mới ngay |
| ["Đăng xuất"](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L223) | [AuthRepository.signOut](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L131) | Về màn đăng nhập, dữ liệu vẫn ở trên máy |

[⬆ Về mục lục](#muc-luc)

---

<a id="streak"></a>

## 5. Streak và XP

Màn hình lấy streak từ **Room**, không lấy thẳng từ Firestore. Chỉ cần **bước vào** một bài luyện là hôm nay đã được tính streak.

![Sơ đồ](so-do/5-streak-xp.svg)

**Nhấp để tới code:** [① record](../../app/src/main/java/com/example/studyheros/data/local/AccountStorage.kt#L70) · [② save](../../app/src/main/java/com/example/studyheros/data/local/AccountStorage.kt#L80) · [③ observe](../../app/src/main/java/com/example/studyheros/data/local/AccountStorage.kt#L67) · [③ UserStatsRepository](../../app/src/main/java/com/example/studyheros/data/repository/UserStatsRepository.kt#L35) · [④ UserSync](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L169) · [Trang chủ nhận số](../../app/src/main/java/com/example/studyheros/ui/home/HomeViewModel.kt#L43) · [Hồ sơ nhận số](../../app/src/main/java/com/example/studyheros/ui/profile/ProfileViewModel.kt#L41)

| Làm gì | Dòng gọi | Streak | XP |
|---|---|---|---|
| Vào Nối cụm, Điền cụm, Ghép câu hoặc Luyện nói | [markStudiedToday](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L162) | có | 0 |
| Học xong bài | [finish](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L197) | có | mỗi trò: 10 nếu không lỗi, không gợi ý; còn lại 5; bỏ qua thì 0. Cộng 5 cho mỗi cụm đọc đúng |
| Chấm một thẻ Ôn tập | [ReviewRepository.answer](../../app/src/main/java/com/example/studyheros/data/repository/ReviewRepository.kt#L60) | có | 2, chỉ khi từ [đã đến lúc ôn và hôm nay chưa sai](../../app/src/main/java/com/example/studyheros/domain/SpacedRepetition.kt#L137) |
| Nối từ, Gõ chữ, Lật thẻ | [FlashCardViewModel.review](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L145) | có | 0 |

**Luật streak:** [onStudied](../../app/src/main/java/com/example/studyheros/domain/XpStreak.kt#L28) tính số mới (hôm qua có học thì +1, bỏ ngày thì về 1). [displayStreak](../../app/src/main/java/com/example/studyheros/domain/XpStreak.kt#L36) là số hiện ra: bỏ lỡ trọn ngày hôm qua thì hiện 0. Số XP nằm ở [sessionXp](../../app/src/main/java/com/example/studyheros/domain/XpStreak.kt#L15) và [reviewXp](../../app/src/main/java/com/example/studyheros/domain/XpStreak.kt#L18).

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L72"><img src="../../images/HomeScreen.jpg" width="170" alt="Trang chủ"></a><br><b>Trang chủ</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/home/HomeScreen.kt#L72">mở code</a> · <a href="../../images/HomeScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L98"><img src="../../images/ProfileScreen.jpg" width="170" alt="Hồ sơ: lịch học"></a><br><b>Hồ sơ: lịch học</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/profile/ProfileScreen.kt#L98">mở code</a> · <a href="../../images/ProfileScreen.jpg">ảnh lớn</a></td></tr></table>

[⬆ Về mục lục](#muc-luc)

---

<a id="hoc-bai"></a>

## 6. Học bài

Các màn không tự lưu. Chúng báo cho `AppRoot`, `AppRoot` gọi `LessonViewModel` rồi đổi màn.

![Sơ đồ](so-do/6-hoc-bai.svg)

**Nhấp để tới code:** [① openQuestion](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L133) · [② startGames](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L137) · [③④⑤ finishGame](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L151) · [skip](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L154) · [⑦ finish](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L181) · [đổi màn trong AppRoot](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L351)

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/questions/LessonPickerScreen.kt#L61"><img src="../../images/LessonPickerScreen.jpg" width="170" alt="① Chọn bài"></a><br><b>① Chọn bài</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/questions/LessonPickerScreen.kt#L61">mở code</a> · <a href="../../images/LessonPickerScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/chunks/LessonChunkPickerScreen.kt#L59"><img src="../../images/LessonChunkPickerScreen.jpg" width="170" alt="② Chọn cụm"></a><br><b>② Chọn cụm</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/chunks/LessonChunkPickerScreen.kt#L59">mở code</a> · <a href="../../images/LessonChunkPickerScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/games/LessonMatchScreen.kt#L72"><img src="../../images/LessonMatchScreen.jpg" width="170" alt="③ Nối cụm"></a><br><b>③ Nối cụm</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/games/LessonMatchScreen.kt#L72">mở code</a> · <a href="../../images/LessonMatchScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/games/LessonFillBlankScreen.kt#L68"><img src="../../images/LessonFillBlankScreen.jpg" width="170" alt="④ Điền cụm"></a><br><b>④ Điền cụm</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/games/LessonFillBlankScreen.kt#L68">mở code</a> · <a href="../../images/LessonFillBlankScreen.jpg">ảnh lớn</a></td></tr></table>

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/games/LessonSentenceBuildScreen.kt#L76"><img src="../../images/LessonSentenceBuildScreen.jpg" width="170" alt="⑤ Ghép câu"></a><br><b>⑤ Ghép câu</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/games/LessonSentenceBuildScreen.kt#L76">mở code</a> · <a href="../../images/LessonSentenceBuildScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/speaking/LessonSpeakingScreen.kt#L193"><img src="../../images/LessonSpeakingScreen.jpg" width="170" alt="⑥ Luyện nói"></a><br><b>⑥ Luyện nói</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/speaking/LessonSpeakingScreen.kt#L193">mở code</a> · <a href="../../images/LessonSpeakingScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/result/LessonResultScreen.kt#L60"><img src="../../images/LessonResultScreen.jpg" width="170" alt="⑧ Kết quả"></a><br><b>⑧ Kết quả</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/result/LessonResultScreen.kt#L60">mở code</a> · <a href="../../images/LessonResultScreen.jpg">ảnh lớn</a></td></tr></table>

| Màn | Bấm gì | Chạy hàm | Kết quả |
|---|---|---|---|
| ① Chọn bài | [Thẻ bài học](../../app/src/main/java/com/example/studyheros/ui/questions/LessonPickerScreen.kt#L110) | đổi `selectedId` | Chỉ đánh dấu, chưa lưu |
|  | ["Tiếp tục chọn cụm"](../../app/src/main/java/com/example/studyheros/ui/questions/LessonPickerScreen.kt#L114) | [openQuestion](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L133) | Tạo lượt mới, sang Chọn cụm |
| ② Chọn cụm | [Thẻ cụm, nút loa](../../app/src/main/java/com/example/studyheros/ui/chunks/LessonChunkPickerScreen.kt#L80) | [ChunkSelection](../../app/src/main/java/com/example/studyheros/domain/ChunkSelection.kt#L4) | Chọn 3 đến 6 cụm; loa đọc câu ví dụ |
|  | ["Bắt đầu luyện"](../../app/src/main/java/com/example/studyheros/ui/chunks/LessonChunkPickerScreen.kt#L94) | [startGames](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L137) | Sang Nối cụm |
| ③ Nối cụm | [Ô cụm rồi ô nghĩa](../../app/src/main/java/com/example/studyheros/ui/games/LessonMatchScreen.kt#L123) | [answered](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L158), [saveProgress](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L145) | Chấm cặp, lưu ngay lượt dở |
| ④ Điền cụm | [Ô đáp án](../../app/src/main/java/com/example/studyheros/ui/games/LessonFillBlankScreen.kt#L120) | [answered](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L158) | Đúng thì đọc cụm, sai thì tô đỏ |
| ⑤ Ghép câu | [Ô từ](../../app/src/main/java/com/example/studyheros/ui/games/LessonSentenceBuildScreen.kt#L139) | [answered](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L158) | Từ đúng vào câu |
| ③④⑤ | [Nút trong cửa sổ điểm](../../app/src/main/java/com/example/studyheros/ui/games/LessonScoreUi.kt#L78) | [finishGame](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L151) | Ghi điểm, sang trò kế |
| ③④⑤ | ["Bỏ qua"](../../app/src/main/java/com/example/studyheros/ui/games/LessonMatchScreen.kt#L158) | [skip](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L154) | Không có điểm, sang trò kế |
| ⑥ Luyện nói | [Nút micro](../../app/src/main/java/com/example/studyheros/ui/speaking/LessonSpeakingScreen.kt#L286) | nhận dạng giọng nói | Ra chữ để chấm |
|  | ["Xem kết quả"](../../app/src/main/java/com/example/studyheros/ui/speaking/LessonSpeakingScreen.kt#L268) | [finish](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L181) | Lưu cả lượt, mở Kết quả |
| ⑧ Kết quả | ["Học bài khác"](../../app/src/main/java/com/example/studyheros/ui/result/LessonResultScreen.kt#L102) | [onNextQuestion](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L409) | Về Chọn bài |

**Học xong thì Ôn tập đổi ra sao?** `finish` gọi [ScheduleStore.learn](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L199) cho các cụm đã chọn. Cụm mới được hẹn ôn vào **ngày mai**; cụm trả lời sai thì **đến hạn ngay hôm nay**. Luật ở [SpacedRepetition.learn](../../app/src/main/java/com/example/studyheros/domain/SpacedRepetition.kt#L126).

**Tắt app giữa bài?** Mỗi lần chạm đều ghi bảng `lesson_session`. Mở lại thì [đọc lượt dở](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L61) rồi [mở đúng màn](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L257).

[⬆ Về mục lục](#muc-luc)

---

<a id="on-tap"></a>

## 7. Ôn tập

Ôn tập không có danh sách riêng. Nó **tính ra** từ bảng `vocab_progress`: từ nào tới ngày hẹn thì hiện.

![Sơ đồ](so-do/7-on-tap.svg)

**Nhấp để tới code:** [② chọn thẻ](../../app/src/main/java/com/example/studyheros/domain/ReviewPlan.kt#L62) · [② thứ tự ưu tiên](../../app/src/main/java/com/example/studyheros/domain/ReviewPlan.kt#L38) · [③ lấy danh sách](../../app/src/main/java/com/example/studyheros/data/repository/ReviewRepository.kt#L33) · [④ chấm](../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionViewModel.kt#L70) · [⑤ tính lịch mới](../../app/src/main/java/com/example/studyheros/domain/SpacedRepetition.kt#L94) · [⑥ ghi](../../app/src/main/java/com/example/studyheros/data/local/ScheduleStore.kt#L37) · [số thẻ tự đổi](../../app/src/main/java/com/example/studyheros/data/repository/ReviewRepository.kt#L47)

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/review/ReviewHomeScreen.kt#L64"><img src="../../images/ReviewHomeScreen.jpg" width="170" alt="Ôn tập"></a><br><b>Ôn tập</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/review/ReviewHomeScreen.kt#L64">mở code</a> · <a href="../../images/ReviewHomeScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionScreen.kt#L61"><img src="../../images/ReviewSessionScreen.jpg" width="170" alt="Phiên ôn"></a><br><b>Phiên ôn</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionScreen.kt#L61">mở code</a> · <a href="../../images/ReviewSessionScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/review/ReviewWordPickerScreen.kt#L66"><img src="../../images/ReviewWordPickerScreen.jpg" width="170" alt="Chọn từ muốn ôn"></a><br><b>Chọn từ muốn ôn</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/review/ReviewWordPickerScreen.kt#L66">mở code</a> · <a href="../../images/ReviewWordPickerScreen.jpg">ảnh lớn</a></td></tr></table>

| Màn | Bấm gì | Chạy hàm | Kết quả |
|---|---|---|---|
| Ôn tập | ["Ôn ngay n thẻ"](../../app/src/main/java/com/example/studyheros/ui/review/ReviewHomeScreen.kt#L84) | [start](../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionViewModel.kt#L49) | Phiên các từ đến hạn |
|  | ["Ôn n từ đã chọn"](../../app/src/main/java/com/example/studyheros/ui/review/ReviewHomeScreen.kt#L92) | [start](../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionViewModel.kt#L49) | Phiên các từ tự chọn |
|  | ["Chọn từ"](../../app/src/main/java/com/example/studyheros/ui/review/ReviewHomeScreen.kt#L94) | [onPick](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L315) | Mở Chọn từ |
| Phiên ôn | ["Hiện nghĩa"](../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionScreen.kt#L117) | [reveal](../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionViewModel.kt#L66) | Lật nghĩa, chưa ghi gì |
|  | ["Chưa nhớ" / "Đã nhớ"](../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionScreen.kt#L119) | [answer](../../app/src/main/java/com/example/studyheros/ui/review/ReviewSessionViewModel.kt#L70) | Ghi lịch ôn, streak, XP; sang thẻ sau |
| Chọn từ | [Chạm thẻ từ](../../app/src/main/java/com/example/studyheros/ui/review/ReviewWordPickerScreen.kt#L112) | [toggle](../../app/src/main/java/com/example/studyheros/ui/review/ReviewWordPickerViewModel.kt#L63) | Lưu ngay vào `vocab_picks`, tối đa 50 |

### Chấm xong thì lịch đổi thế nào

| Trả lời | Lịch mới |
|---|---|
| Đã nhớ, đủ ngày | Lên 1 mức: 1 → 3 → 7 → 14 ngày → "Đã thuộc", 60 ngày nhắc lại |
| Đã nhớ, còn lần sai chưa gỡ | Gỡ 1 lần sai, chưa lên mức |
| Đã nhớ, ôn quá sớm | Không lên mức, có thể dời ngày hẹn xa hơn |
| Chưa nhớ lần đầu | Xuống 1 mức, đến hạn ngay hôm nay |
| Chưa nhớ khi đang có lần sai | Về mức đầu, đến hạn ngay hôm nay |

Khoảng ngày nằm ở [INTERVALS](../../app/src/main/java/com/example/studyheros/domain/SpacedRepetition.kt#L53). Phần trăm còn nhớ hiện trên thẻ do [ForgettingCurve.retention](../../app/src/main/java/com/example/studyheros/domain/ForgettingCurve.kt#L33) ước lượng, nó chỉ dùng để xếp thứ tự và hiển thị.

[⬆ Về mục lục](#muc-luc)

---

<a id="flash-card"></a>

## 8. Flash card và bài tự tạo

Hai nguồn từ (bài chủ đề và bài tự tạo) gặp nhau ở màn **Bộ từ**, rồi dùng chung các cách luyện.

![Sơ đồ](so-do/8-flash-card.svg)

Ô ⑤ lưu bài lên Firestore thế nào: xem [luồng 11](#tao-bo-tu).

**Nhấp để tới code:** [②③ topics](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L71) · [④ myDecks](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L90) · [⑤ save](../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L128) · [⑥ deck](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L98) · [⑦ lấy từ để luyện](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L111) · [⑧ openMine](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L107) · [⑨ review](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L141)

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardHomeScreen.kt#L86"><img src="../../images/FlashCardHomeScreen.jpg" width="170" alt="① Flash card"></a><br><b>① Flash card</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardHomeScreen.kt#L86">mở code</a> · <a href="../../images/FlashCardHomeScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardTopicsScreen.kt#L32"><img src="../../images/FlashCardTopicsScreen.jpg" width="170" alt="② Theo chủ đề"></a><br><b>② Theo chủ đề</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardTopicsScreen.kt#L32">mở code</a> · <a href="../../images/FlashCardTopicsScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardLessonsScreen.kt#L32"><img src="../../images/FlashCardLessonsScreen.jpg" width="170" alt="③ Các bài"></a><br><b>③ Các bài</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardLessonsScreen.kt#L32">mở code</a> · <a href="../../images/FlashCardLessonsScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L38"><img src="../../images/MyLessonsScreen.jpg" width="170" alt="④ Bài học của bạn"></a><br><b>④ Bài học của bạn</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L38">mở code</a> · <a href="../../images/MyLessonsScreen.jpg">ảnh lớn</a></td></tr></table>

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L81"><img src="../../images/MyLessonEditScreen.jpg" width="170" alt="⑤ Thêm / sửa bài"></a><br><b>⑤ Thêm / sửa bài</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L81">mở code</a> · <a href="../../images/MyLessonEditScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L85"><img src="../../images/FlashCardWordListScreen.jpg" width="170" alt="⑥ Bộ từ: chủ đề"></a><br><b>⑥ Bộ từ: chủ đề</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L85">mở code</a> · <a href="../../images/FlashCardWordListScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L85"><img src="../../images/FlashCardWordListScreen_BaiTuTao.jpg" width="170" alt="⑥ Bộ từ: tự tạo"></a><br><b>⑥ Bộ từ: tự tạo</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L85">mở code</a> · <a href="../../images/FlashCardWordListScreen_BaiTuTao.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardMatchScreen.kt#L50"><img src="../../images/FlashCardMatchScreen.jpg" width="170" alt="⑦ Nối từ"></a><br><b>⑦ Nối từ</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardMatchScreen.kt#L50">mở code</a> · <a href="../../images/FlashCardMatchScreen.jpg">ảnh lớn</a></td></tr></table>

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardTypingScreen.kt#L94"><img src="../../images/FlashCardTypingScreen.jpg" width="170" alt="⑦ Gõ chữ"></a><br><b>⑦ Gõ chữ</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardTypingScreen.kt#L94">mở code</a> · <a href="../../images/FlashCardTypingScreen.jpg">ảnh lớn</a></td><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardFlipScreen.kt#L74"><img src="../../images/FlashCardFlipScreen.jpg" width="170" alt="⑦ Lật thẻ"></a><br><b>⑦ Lật thẻ</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardFlipScreen.kt#L74">mở code</a> · <a href="../../images/FlashCardFlipScreen.jpg">ảnh lớn</a></td></tr></table>

| Màn | Bấm gì | Chạy hàm | Kết quả |
|---|---|---|---|
| ① Flash card | [Cột biểu đồ "Mức ghi nhớ"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardHomeScreen.kt#L145) | [ReviewPlan.byLevel](../../app/src/main/java/com/example/studyheros/domain/ReviewPlan.kt#L83) | Xem các từ ở mức đó |
| ④ Bài của bạn | ["Thêm bài học"](../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L67) | [onAdd](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L329) | Mở form thêm bài |
| ⑤ Thêm / sửa | ["Gợi ý câu"](../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L141) | [suggestExample](../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L101) | Gemini viết câu ví dụ, tốn 1 lượt |
|  | ["Lưu bài học"](../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L159) | [MyLessonRepository.save](../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L77) | Ghi Firestore, sang Bộ từ |
| ⑥ Bộ từ | [Dòng từ](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L161) | [WordPick.toggle](../../app/src/main/java/com/example/studyheros/domain/WordPick.kt#L22) | Bỏ hoặc tick lại, giữ ít nhất 3 từ |
|  | ["Nối từ"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L176), ["Gõ chữ"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L178), ["Lật thẻ"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L180) | [onMode](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L335) | Mở cách luyện |
|  | ["Ôn luyện toàn diện"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L170) | [openMine](../../app/src/main/java/com/example/studyheros/ui/lesson/LessonViewModel.kt#L107) | Biến bài tự tạo thành một bài học, đi [luồng 6](#hoc-bai) |
|  | ["Xoá"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L206) | [MyLessonRepository.delete](../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L100) | Xoá trên Firestore |
| ⑦ Nối từ | [Nối sai](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardMatchScreen.kt#L93) | [review(FORGOT)](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L141) | Ghi "quên" ngay |
|  | ["Tiếp tục"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardMatchScreen.kt#L80) | [review](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L141) | Có gợi ý: "chưa chắc"; không: "nhớ" |
| ⑦ Gõ chữ | ["Kiểm tra"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardTypingScreen.kt#L195) | [review](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L141) | Chấm và ghi lịch ôn |
| ⑦ Lật thẻ | ["Đã nhớ" / "Chưa nhớ"](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardFlipScreen.kt#L169) | [review](../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L141) | "Chưa nhớ" thì gặp lại cuối phiên |

Luyện Flash card có đổi lịch ôn nên số thẻ ở Ôn tập cũng đổi theo. Khác Ôn tập ở chỗ: từ **đã sai trong ngày** mà giờ làm đúng thì vẫn ở lại danh sách ôn ([SpacedRepetition.drill](../../app/src/main/java/com/example/studyheros/domain/SpacedRepetition.kt#L118)).

[⬆ Về mục lục](#muc-luc)

---

<a id="dang-nhap"></a>

## 9. Đăng nhập

Firebase kiểm mật khẩu và giữ token. App chỉ lấy `uid` từ `currentUser`. Thành công thì không có lệnh chuyển trang: `account` đổi, `MainActivity` tự vẽ lại.

![Sơ đồ](so-do/9-dang-nhap.svg)

**Nhấp để tới code:** [① submit](../../app/src/main/java/com/example/studyheros/ui/auth/LoginScreen.kt#L167) · [② submitEmail](../../app/src/main/java/com/example/studyheros/ui/auth/AuthViewModel.kt#L45) · [③ signInWithEmail](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L95) · [⑤ listener](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L68) · [⑤ lấy uid](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L157) · [⑥ chọn màn](../../app/src/main/java/com/example/studyheros/MainActivity.kt#L78) · [⑧ onAccountChanged](../../app/src/main/java/com/example/studyheros/data/repository/UserRepository.kt#L53) · [⑧ ensureProfile](../../app/src/main/java/com/example/studyheros/data/repository/UserRepository.kt#L68) · [⑨ gọi UserSync](../../app/src/main/java/com/example/studyheros/data/repository/UserRepository.kt#L63)

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/auth/LoginScreen.kt#L115"><img src="../../images/LoginScreen.jpg" width="170" alt="Đăng nhập"></a><br><b>Đăng nhập</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/auth/LoginScreen.kt#L115">mở code</a> · <a href="../../images/LoginScreen.jpg">ảnh lớn</a></td></tr></table>

| Bấm gì | Chạy hàm | Kết quả |
|---|---|---|
| ["Đăng nhập" / "Tạo tài khoản"](../../app/src/main/java/com/example/studyheros/ui/auth/LoginScreen.kt#L207) | [signInWithEmail](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L95) / [register](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L102) | Vào app, hoặc hiện lỗi dưới form |
| ["Tiếp tục với Google"](../../app/src/main/java/com/example/studyheros/ui/auth/LoginScreen.kt#L95) | [signInWithGoogle](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L82) | Chọn tài khoản Google rồi vào app |
| ["Quên mật khẩu?"](../../app/src/main/java/com/example/studyheros/ui/auth/LoginScreen.kt#L209) | [sendPasswordReset](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L119) | Firebase gửi email |
| ["Học với tư cách khách"](../../app/src/main/java/com/example/studyheros/ui/auth/LoginScreen.kt#L138) | [continueAsGuest](../../app/src/main/java/com/example/studyheros/data/repository/AuthRepository.kt#L77) | Vào app, không lưu streak, XP |

[⬆ Về mục lục](#muc-luc)

---

<a id="xep-hang"></a>

## 10. Xếp hạng tuần

Gửi điểm của mình lên trước, rồi mới tải bảng, để hạng hiện đúng.

![Sơ đồ](so-do/10-xep-hang.svg)

**Nhấp để tới code:** [② load](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardViewModel.kt#L52) · [③ gửi điểm](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardViewModel.kt#L62) · [③ ghi lên bảng](../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L269) · [④ XP của mình](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardViewModel.kt#L63) · [⑤ đọc top 20](../../app/src/main/java/com/example/studyheros/data/repository/LeaderboardRepository.kt#L44) · [⑤ xếp hạng](../../app/src/main/java/com/example/studyheros/domain/Leaderboard.kt#L21)

<table><tr><td align="center" valign="top"><a href="../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardScreen.kt#L71"><img src="../../images/LeaderboardScreen.jpg" width="170" alt="Xếp hạng tuần"></a><br><b>Xếp hạng tuần</b><br><a href="../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardScreen.kt#L71">mở code</a> · <a href="../../images/LeaderboardScreen.jpg">ảnh lớn</a></td></tr></table>

| Bấm gì | Chạy hàm | Kết quả |
|---|---|---|
| ["Tuần này" / "Tuần trước"](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardScreen.kt#L83) | [selectLastWeek](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardViewModel.kt#L45) | Tải bảng của tuần đó |
| ["Làm mới"](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardScreen.kt#L112) | [load](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardViewModel.kt#L52) | Đồng bộ rồi tải lại |
| ["Đăng nhập" (khách)](../../app/src/main/java/com/example/studyheros/ui/leaderboard/LeaderboardScreen.kt#L91) | [onLogin](../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L307) | Mở Hồ sơ |

Server chỉ cho mỗi lần ghi tăng tối đa 100 XP ([rules](../../firebase/firestore.rules#L157)), nên app ghi thành nhiều bước ở [weeklySteps](../../app/src/main/java/com/example/studyheros/data/sync/UserSyncMerge.kt#L85).

[⬆ Về mục lục](#muc-luc)

---

<a id="tao-bo-tu"></a>

## 11. Tạo bộ từ riêng và lưu lên Firestore

Phóng to ô ⑤ của [luồng 8](#flash-card). **Bấm vào ô bất kỳ để mở code.**

<div style="position:relative;max-width:1076px"><img src="so-do/11-tao-bo-tu.svg" alt="Sơ đồ tạo bộ từ riêng và lưu lên Firestore" style="display:block;width:100%">
<a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L38" title="Mở MyLessonsScreen.kt" aria-label="Bài học của bạn" style="position:absolute;left:2.42%;top:13.53%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L62" title="Mở MyLessonEditViewModel.kt" aria-label="start(null)" style="position:absolute;left:27.70%;top:13.53%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L81" title="Mở MyLessonEditScreen.kt" aria-label="Thêm / sửa bài" style="position:absolute;left:52.97%;top:13.53%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L128" title="Mở MyLessonEditViewModel.kt" aria-label="save()" style="position:absolute;left:78.25%;top:13.53%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L77" title="Mở MyLessonRepository.kt" aria-label="save()" style="position:absolute;left:78.25%;top:36.47%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L186" title="Mở MyLessonRepository.kt" aria-label="CloudLessons.put()" style="position:absolute;left:52.97%;top:36.47%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/data/remote/Cloud.kt#L76" title="Mở Cloud.kt" aria-label="Bộ nhớ đệm Firestore" style="position:absolute;left:27.70%;top:36.47%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L85" title="Mở FlashCardWordListScreen.kt" aria-label="Bộ từ" style="position:absolute;left:2.42%;top:36.47%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L143" title="Mở MyLessonRepository.kt" aria-label="Khách: MemoryLessons" style="position:absolute;left:78.25%;top:59.41%;width:19.33%;height:13.53%"></a>
<a href="../../firebase/firestore.rules#L91" title="Mở firestore.rules" aria-label="Máy chủ Firestore" style="position:absolute;left:27.70%;top:59.41%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L38" title="Mở MyLessonsScreen.kt" aria-label="Máy khác, cùng tài khoản" style="position:absolute;left:2.42%;top:59.41%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/data/local/WaitingLessons.kt#L59" title="Mở WaitingLessons.kt" aria-label="Giữ bài chờ" style="position:absolute;left:52.97%;top:59.41%;width:19.33%;height:13.53%"></a>
<a href="../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L224" title="Mở UserSync.kt" aria-label="sendWaitingLessons()" style="position:absolute;left:52.97%;top:82.35%;width:19.33%;height:13.53%"></a>
</div>

### Màn hình

<div style="display:flex;gap:16px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L38" title="Mở MyLessonsScreen.kt" style="flex:0 1 170px;text-align:center;color:inherit;text-decoration:none"><img src="../../images/MyLessonsScreen.jpg" alt="① Bài học của bạn" style="width:100%;border-radius:10px"><br><b>① Bài học của bạn</b></a><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L81" title="Mở MyLessonEditScreen.kt" style="flex:0 1 170px;text-align:center;color:inherit;text-decoration:none"><img src="../../images/MyLessonEditScreen.jpg" alt="③ Thêm / sửa bài" style="width:100%;border-radius:10px"><br><b>③ Thêm / sửa bài</b></a><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L85" title="Mở FlashCardWordListScreen.kt" style="flex:0 1 170px;text-align:center;color:inherit;text-decoration:none"><img src="../../images/FlashCardWordListScreen_BaiTuTao.jpg" alt="⑧ Bộ từ" style="width:100%;border-radius:10px"><br><b>⑧ Bộ từ</b></a></div>

### Bấm gì thì chạy gì

<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">① "Thêm bài học"</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L67" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonsScreen.kt</span><br><b>nút Thêm bài học</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L329" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">AppRoot.kt</span><br><b>onAdd</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L62" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>start(null)</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L36" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>draft</b></a><div style="font-size:13px;opacity:.85">Tạo bản nháp, chưa ghi gì</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">③ Gõ các ô</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L111" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditScreen.kt</span><br><b>các ô nhập</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L75" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>setTitle()</b></a> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L87" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>setWord()</b></a> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L78" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>setRow()</b></a><div style="font-size:13px;opacity:.85">Chỉ đổi bản nháp</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">③ "Gợi ý câu"</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L141" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditScreen.kt</span><br><b>nút Gợi ý câu</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L101" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>suggestExample()</b></a><div style="font-size:13px;opacity:.85">Chỉ đổi bản nháp; có thể tốn 1 lượt Gemini</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">③ "Thêm từ"</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L154" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditScreen.kt</span><br><b>nút Thêm từ</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L117" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>addRow()</b></a><div style="font-size:13px;opacity:.85">Chỉ đổi bản nháp, tối đa 50 dòng</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">③ "Lưu bài học"</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditScreen.kt#L159" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditScreen.kt</span><br><b>nút Lưu bài học</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L128" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>save()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/domain/FlashDeck.kt#L55" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">FlashDeck.kt</span><br><b>validate()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L77" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonRepository.kt</span><br><b>save()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L52" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonRepository.kt</span><br><b>shelf: chọn nơi lưu</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L186" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonRepository.kt</span><br><b>put()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/remote/MyLessonDocs.kt#L19" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonDocs.kt</span><br><b>toMap()</b></a> <span style="opacity:.7">→</span> <a href="../../firebase/firestore.rules#L91" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #ea580c;border-radius:8px;background:#ffedd5;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">Firestore</span><br><b>users/{uid}/lessons</b></a><div style="font-size:13px;opacity:.85">Không chờ máy chủ, sang Bộ từ ngay. Khách thì shelf là MemoryLessons, chỉ vào bộ nhớ</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">⑧ Mở Bộ từ</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L85" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">FlashCardWordListScreen.kt</span><br><b>mở màn</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L98" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">FlashCardViewModel.kt</span><br><b>deck()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L74" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonRepository.kt</span><br><b>get()</b></a><div style="font-size:13px;opacity:.85">Đọc bài vừa lưu từ bộ nhớ đệm</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">⑧ "Sửa bài"</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L148" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">FlashCardWordListScreen.kt</span><br><b>nút Sửa bài</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/AppRoot.kt#L342" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">AppRoot.kt</span><br><b>onEdit</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonEditViewModel.kt#L62" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonEditViewModel.kt</span><br><b>start(id)</b></a><div style="font-size:13px;opacity:.85">Lưu thì ghi đè cả tài liệu, giữ nguyên id bài và id từ</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">⑧ "Xoá"</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardWordListScreen.kt#L206" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">FlashCardWordListScreen.kt</span><br><b>nút Xoá</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L105" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">FlashCardViewModel.kt</span><br><b>deleteLesson()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L100" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonRepository.kt</span><br><b>delete()</b></a> <span style="opacity:.7">→</span> <a href="../../firebase/firestore.rules#L91" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #ea580c;border-radius:8px;background:#ffedd5;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">Firestore</span><br><b>users/{uid}/lessons</b></a><div style="font-size:13px;opacity:.85">Xoá tài liệu và bài chờ nếu có</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">⑪ Máy khác đổi bài</div><div style="flex:1 1 320px"><a href="../../firebase/firestore.rules#L91" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #ea580c;border-radius:8px;background:#ffedd5;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">Firestore</span><br><b>users/{uid}/lessons</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L164" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonRepository.kt</span><br><b>listener</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/FlashCardViewModel.kt#L90" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">FlashCardViewModel.kt</span><br><b>myDecks</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/ui/vocab/MyLessonsScreen.kt#L38" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonsScreen.kt</span><br><b>danh sách bài</b></a><div style="font-size:13px;opacity:.85">Realtime khi đang mở &quot;Bài học của bạn&quot;</div></div></div>
<div style="display:flex;flex-wrap:wrap;gap:4px 16px;padding:10px 0;border-top:1px solid rgba(128,128,128,.35)"><div style="flex:0 0 150px;font-weight:600">⑫ Máy chủ từ chối</div><div style="flex:1 1 320px"><a href="../../app/src/main/java/com/example/studyheros/data/repository/MyLessonRepository.kt#L111" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">MyLessonRepository.kt</span><br><b>report()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/local/WaitingLessons.kt#L59" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">WaitingLessons.kt</span><br><b>add()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/local/WaitingLessons.kt#L23" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #16a34a;border-radius:8px;background:#dcfce7;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">Room</span><br><b>meta</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L224" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">UserSync.kt</span><br><b>sendWaitingLessons()</b></a> <span style="opacity:.7">→</span> <a href="../../app/src/main/java/com/example/studyheros/data/sync/UserSync.kt#L234" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #94a3b8;border-radius:8px;background:#f8fafc;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">UserSync.kt</span><br><b>toSend()</b></a> <span style="opacity:.7">→</span> <a href="../../firebase/firestore.rules#L91" style="display:inline-block;vertical-align:middle;margin:3px 0;padding:3px 9px;border:1px solid #ea580c;border-radius:8px;background:#ffedd5;color:#0f172a;text-decoration:none;font-size:13px;line-height:1.35"><span style="font:700 11px Consolas,monospace;color:#b91c1c">Firestore</span><br><b>users/{uid}/lessons</b></a><div style="font-size:13px;opacity:.85">Gửi lại ở lần đồng bộ sau, chỉ bài chưa có trên máy chủ</div></div></div>

### Một bài trên Firestore

`users/{uid}/lessons/{id bài}` (dữ liệu ví dụ)

```json
{
  "title": "Từ đi phỏng vấn",
  "words": [
    {
      "id": 1834502917,
      "word": "work overtime",
      "meaning": "làm thêm giờ",
      "example": "I sometimes work overtime on Fridays.",
      "exampleVi": "Thỉnh thoảng tôi làm thêm giờ vào thứ Sáu."
    }
  ],
  "updatedAt": 1798876800000
}
```

### Cần nhớ

- **Riêng từng người:** chỉ chủ tài khoản đọc và sửa được bài của mình.
- **Form còn lỗi:** không ghi gì, ô lỗi tô đỏ và màn hình cuộn tới đó.
- **Mất mạng:** vẫn lưu và học được, có mạng lại thì Firestore tự gửi.
- **Máy chủ từ chối bài mới:** bài được giữ trong Room, vẫn hiện, gửi lại ở lần đồng bộ sau.
- **Máy chủ từ chối bản sửa:** app hiện lại bản cũ, bản sửa không được gửi lại.
- **`updatedAt`:** lúc bấm Lưu, tính bằng mili giây; bài mới lưu xếp trước.
- **Lịch ôn không nằm trong bài** mà ở `users/{uid}/vocab/{id từ}`, do `UserSync` gửi riêng ([luồng 4](#sync)).

[⬆ Về mục lục](#muc-luc)

---

## Đọc sâu hơn

Tài liệu chi tiết từng luồng: [trang chủ](trang-chu.md), [bài học](bai-hoc.md), [nối cụm](noi-cum.md), [ôn tập](on-tap.md), [flash card](flash-card.md), [đồng bộ](dong-bo.md), [mở app, đăng nhập](mo-app-dang-nhap.md), [xếp hạng](xep-hang.md), [gợi ý Gemini](goi-y-gemini.md), [hồ sơ, màn hình khoá](ho-so-man-hinh-khoa.md), [quản lý bài học (admin)](quan-ly-bai-hoc.md).
