# Luồng Hồ sơ, cài đặt, màn hình khoá

Người học xem số liệu, đổi cài đặt trong Hồ sơ, và học từ ngay trên màn hình khoá qua trang toàn màn hình, thông báo hoặc widget.

## Code nằm ở đâu

Đường dẫn tính từ `app/src/main/java/com/example/studyheros/`.

| File | Việc |
|---|---|
| `ui/profile/ProfileScreen.kt` | Màn Hồ sơ |
| `ui/profile/LockVocabCard.kt` | Cài đặt từ vựng trên màn hình khoá |
| `ui/profile/TimeDialogs.kt` | Hộp thoại chọn giờ nhắc, nhập chu kỳ đổi từ |
| `ui/profile/AppearanceCard.kt` | Chế độ sáng tối, màu, phông chữ |
| `ui/profile/AiCard.kt` | Công tắc "Gợi ý bằng Gemini" |
| `ui/profile/SettingsUi.kt` | Khung chung của các dòng cài đặt |
| `ui/profile/ProfileViewModel.kt` | Nhận thao tác của Hồ sơ |
| `ui/theme/Appearance.kt` | Giữ lựa chọn giao diện và lưu lại |
| `data/local/SettingsStore.kt` | Cài đặt (DataStore `settings`) |
| `work/ReminderWorker.kt` | Thông báo nhắc học hằng ngày |
| `work/LockScreenWorker.kt` | `LockScreenNotifier` (điều phối từ đang hiện ở từng chỗ), nút thông báo, đổi từ theo chu kỳ |
| `work/VocabWidget.kt` | Widget |
| `work/OpenApp.kt` | Bấm thông báo hoặc widget thì mở app vào đâu: trang Ôn tập hay màn đang để |
| `work/SoloNotification.kt` | Giữ cho các thông báo đứng riêng, không bị Android gộp |
| `work/LockPageService.kt` | Chờ tắt màn hình để mở trang từ vựng, `BootReceiver` |
| `ui/lock/LockScreenVocabActivity.kt`, `LockScreenVocabScreen.kt`, `LockScreenVocabViewModel.kt` | Trang từ vựng toàn màn hình |
| `domain/LockScreenVocab.kt`, `WordTrail.kt`, `LockSpot.kt` | Chọn từ, nhớ từ trước và sau khi vuốt, ba chỗ hiện từ |
| `domain/DailyReminder.kt`, `ReminderSchedule.kt`, `ReminderTime.kt` | Nội dung và giờ nhắc |

## Thao tác → hàm → kết quả

### Màn Hồ sơ

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Mũi tên trái / phải trên lịch học | `calendarMonth = it` | Xem tháng khác |
| Công tắc "Nhắc học hằng ngày" | `ProfileViewModel.setReminderEnabled` | Lưu, hẹn hoặc huỷ lần nhắc |
| Nút giờ, ví dụ "20:00" | mở `ReminderTimeDialog` | Chọn giờ và phút |
| "Lưu" trong hộp thoại giờ | `setReminderMinutes` | Lưu, hẹn lại lần nhắc |
| Công tắc "Nhắc giữ chuỗi" | `setStreakReminderEnabled` | Nhắc cả khi hôm nay chưa học |
| "Cập nhật" | `refreshContent` | Tải bài học mới |
| "Đăng nhập bằng Google" (khách) | `AuthViewModel.signInWithGoogle` | Đăng nhập |
| "Đồng bộ" | `syncNow` | Đồng bộ dữ liệu học |
| Dòng "Quản lý bài học" (chỉ admin) | `onOpenAdmin` | Mở màn quản lý, xem [quan-ly-bai-hoc.md](quan-ly-bai-hoc.md) |
| "Đăng xuất" | `signOut` | Về màn đăng nhập |

### Giao diện và Gợi ý AI

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| "Theo máy" / "Sáng" / "Tối" | `Appearance.select` | Đổi sáng tối cả app |
| Chấm màu "Màu chủ đạo" | `Appearance.select` | Đổi màu cả app |
| Dòng "Phông chữ" | `Appearance.select` | Đổi phông cả app. Trừ "Mặc định", phông nhúng trong `res/font` |
| Bật "Gợi ý bằng Gemini" | `AiConsentDialog` | Hỏi đồng ý. "Đồng ý" thì lưu, "Để sau" thì thôi |
| Tắt "Gợi ý bằng Gemini" | `AiConsentViewModel.set(false)` | Ngừng gửi chữ cho Google |

Nhóm "Gợi ý AI" chỉ hiện khi app có cấu hình Firebase.

### Cài đặt màn hình khoá

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Công tắc "Từ vựng màn hình khoá" | `setLockPageEnabled` | Bật hoặc tắt `LockPageService`. Thiếu quyền thì mở Cài đặt |
| "Cấp quyền" | `openSettings` | Trang "Hiển thị trên ứng dụng khác" |
| "Mở" | `startActivity` | Cài đặt máy để gỡ chặn |
| Công tắc "Từ vựng trên thanh thông báo" | `setLockVocabEnabled` | Hiện hoặc ẩn thông báo, xin quyền nếu cần |
| "Thêm" | `pinWidget` | Thêm widget |
| "🧠 App gợi ý" / "✍️ Từ mình chọn" | `setLockVocabSource` | Đổi nguồn từ |
| Ô số phút, ví dụ "✏️ 45 phút" | mở `IntervalDialog` | Nhập số phút, từ 1 đến 1440 |
| "Lưu" trong hộp thoại số phút | `setLockVocabMinutes` | Đổi chu kỳ đổi từ |

Đổi nguồn từ hoặc số phút thì `LockScreenNotifier.apply` đổi từ ở mọi chỗ đang bật và hẹn lại lịch. Bật, tắt công tắc, cấp quyền, đặt hoặc gỡ widget thì `LockScreenNotifier.sync`: chỗ đang có từ giữ nguyên, chỗ mới bật nhận từ riêng.

### Trang từ vựng toàn màn hình

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Vuốt sang trái, "Từ khác" | `LockScreenVocabViewModel.turn(true)` | Từ sau |
| Vuốt sang phải | `turn(false)` | Từ trước |
| "Hiện nghĩa" | `reveal` | Hiện nghĩa |
| "Chưa nhớ" / "Đã nhớ" | `answer` | Ghi lịch ôn, sang từ tiếp |
| Vuốt lên, nút Back | `LockScreenVocabActivity.askPassword` | Điện thoại hỏi mật khẩu. App không tự mở khoá |

### Thông báo và widget

Mỗi nút chỉ tác động chỗ được bấm; lịch ôn và XP tính chung.

| Chỗ bấm | Hàm trong `LockScreenNotifier` | Kết quả |
|---|---|---|
| "Hiện nghĩa" | `reveal` | Hiện nghĩa |
| "Chưa nhớ" / "Đã nhớ" | `answer` | Ghi lịch ôn, đổi từ |
| "Từ khác" (thông báo), "Từ khác ›" (widget) | `showNext` | Đổi từ, không chấm |
| Chạm thân thông báo từ vựng | `OpenApp.review` | Mở trang Ôn tập, không chấm từ |
| Chạm chỗ còn lại của widget | `OpenApp.home` | Mở app ở màn đang để |
| Chạm thông báo "Từ vựng màn hình khoá đang bật" | `OpenApp.review` | Mở trang Ôn tập |
| Chạm thông báo nhắc học | `OpenApp.review` hoặc `OpenApp.home` | Có thẻ đến hạn thì mở trang Ôn tập, không thì mở app ở màn đang để |

Cách app tới trang Ôn tập: xem [on-tap.md](on-tap.md#mở-từ-thông-báo).

Từ Android 16, hệ thống gộp các thông báo cùng app không có thông báo tổng thành một khối; bấm khối đó chỉ mở app như bấm biểu tượng và các nút bị ẩn. `SoloNotification` kèm cho mỗi thông báo một thông báo tổng riêng (không hiện ra) nên không bị gộp. Thông báo mới nào cần bấm đúng đích thì cũng đăng qua đây.

## Sơ đồ: đổi cài đặt màn hình khoá

```mermaid
flowchart TD
    A[Công tắc hoặc ô chọn trong Hồ sơ] --> B[ProfileViewModel]
    B --> C[(DataStore settings)]
    B -->|bật, tắt, cấp quyền| S[LockScreenNotifier.sync]
    B -->|đổi số phút, nguồn từ| D[LockScreenNotifier.apply]
    S --> E[LockPageService.sync]
    S --> F[Giữ từ đang có, chỗ mới chọn từ]
    S --> H[Hẹn LockScreenWorker nếu chưa có]
    D --> R[Hẹn lại LockScreenWorker]
    D --> I[rotate: mọi chỗ đổi từ]
    H -->|hết chu kỳ| I
    R -->|hết chu kỳ| I
    I --> J[Thông báo, widget, trang toàn màn hình]
```

Không còn chỗ nào bật thì lần đổi từ đã hẹn bị huỷ.

## Sơ đồ: từ vựng màn hình khoá

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as LockPageService
    participant A as LockScreenVocabActivity
    participant N as LockScreenNotifier
    participant R as ReviewRepository
    U->>S: tắt màn hình
    S->>A: show
    A->>N: refresh (qua LockScreenVocabViewModel)
    N-->>A: từ đang hiện
    U->>A: bấm Đã nhớ hoặc Chưa nhớ
    A->>N: answer
    N->>R: answer (vocab_progress, XP)
    N-->>A: từ tiếp theo
    U->>A: vuốt lên
    A-->>U: màn nhập mật khẩu của máy
```

Sau khi khởi động lại máy hoặc cập nhật app, `BootReceiver` gọi `LockScreenNotifier.sync` để bật lại service và hiện lại thông báo từ vựng với đúng từ cũ.

## Sơ đồ: nhắc học hằng ngày

```mermaid
flowchart TD
    A[Mở app, bật nhắc hoặc đổi giờ] --> B[ReminderWorker.schedule]
    B --> C[WorkManager chờ tới giờ]
    C --> D[ReminderWorker.doWork]
    D --> E[ReviewRepository.dueCount]
    D --> F[DailyReminder.note]
    F -->|có nội dung| G[Thông báo]
    D --> B
```

## Chọn từ trên màn hình khoá

- Có ba chỗ hiện từ (`LockSpot`): thông báo, widget (nhiều widget vẫn là một chỗ), trang toàn màn hình. Mỗi chỗ giữ một từ riêng.
- Nguồn "Từ mình chọn": ưu tiên từ dễ quên và từ mới trong các từ đã chọn. Chưa chọn từ nào thì dùng gợi ý của app.
- Nguồn "App gợi ý": từ đến hạn, rồi từ đang học, rồi từ mới (`LockScreenVocab.next`).
- Chọn từ cho một chỗ thì bỏ từ chỗ đó vừa hiện và từ các chỗ đang bật khác đang giữ. Không còn từ nào khác thì giữ từ cũ; ít từ hơn số chỗ mới được trùng.
- Hết chu kỳ thì mọi chỗ đổi cùng lượt (`LockScreenVocab.rotate`); vừa đủ từ thì các chỗ hoán vị cho nhau.
- Vuốt lui chỉ gặp lại từ trang đã hiện; từ đang hiện ở chỗ khác hoặc đã bị xoá thì bỏ qua.
- Từ chưa học thì hiện nghĩa luôn, từ đã học thì hỏi trước.

## Dữ liệu ở đâu

| Dữ liệu | Trên máy | Firestore |
|---|---|---|
| Nhắc ôn, giao diện, cài đặt màn hình khoá, từ đang hiện và trạng thái mở nghĩa của từng chỗ | DataStore `settings` | không gửi |
| Đồng ý Gemini, số lượt hỏi trong ngày | DataStore `ai_suggest` | không gửi |
| Từ trước và sau khi vuốt trên trang | bộ nhớ, mất khi app bị tắt | không gửi |
| Mức, ngày ôn, đã thuộc (chấm trên màn hình khoá) | `vocab_progress` | `users/{uid}/vocab` |
| Số lần sai, ngày lên mức | `vocab_progress` | không gửi |
| Streak, XP, XP theo ngày | `progress`, `day_xp` | `users/{uid}`, `users/{uid}/days`, `leaderboard` |

Phần lên Firestore chỉ xảy ra khi đã đăng nhập (`UserSync`). Đăng xuất không xoá dữ liệu trên máy.
