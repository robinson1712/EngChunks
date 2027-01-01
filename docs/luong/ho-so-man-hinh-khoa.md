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
| `work/LockScreenWorker.kt` | `LockScreenNotifier` (điều phối từ đang hiện), nút thông báo, đổi từ theo chu kỳ |
| `work/VocabWidget.kt` | Widget |
| `work/LockPageService.kt` | Chờ tắt màn hình để mở trang từ vựng, `BootReceiver` |
| `ui/lock/LockScreenVocabActivity.kt`, `LockScreenVocabScreen.kt`, `LockScreenVocabViewModel.kt` | Trang từ vựng toàn màn hình |
| `domain/LockScreenVocab.kt`, `WordTrail.kt` | Chọn từ, nhớ từ trước và sau khi vuốt |
| `domain/DailyReminder.kt`, `ReminderSchedule.kt`, `ReminderTime.kt` | Nội dung và giờ nhắc |

## Thao tác → hàm → kết quả

### Màn Hồ sơ

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Nút quay lại | `onBack` | Về Trang chủ |
| "‹" / "›" trên lịch học | `calendarMonth = it` | Xem tháng khác |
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
| Dòng "Phông chữ" | `Appearance.select` | Đổi phông cả app |
| Bật "Gợi ý bằng Gemini" | `AiConsentDialog` | Hỏi đồng ý. "Đồng ý" thì lưu, "Để sau" thì thôi |
| Tắt "Gợi ý bằng Gemini" | `AiConsentViewModel.set(false)` | Ngừng gửi chữ cho Google |

Nhóm "Gợi ý AI" chỉ hiện khi app có cấu hình Firebase.

### Cài đặt màn hình khoá

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Công tắc "Trang từ vựng khi bật màn hình" | `setLockPageEnabled` | Bật hoặc tắt `LockPageService`. Thiếu quyền thì mở Cài đặt |
| "Cấp quyền" | `openSettings` | Trang "Hiển thị trên ứng dụng khác" |
| "Mở" | `startActivity` | Cài đặt máy để gỡ chặn |
| Công tắc "Từ vựng trên màn hình khoá" | `setLockVocabEnabled` | Hiện hoặc ẩn thông báo, xin quyền nếu cần |
| "Thêm" | `pinWidget` | Thêm widget |
| "🧠 App gợi ý" / "✍️ Từ mình chọn" | `setLockVocabSource` | Đổi nguồn từ |
| "15 phút" / "30 phút" / "1 giờ" / "3 giờ" | `setLockVocabMinutes` | Đổi chu kỳ đổi từ |
| "✏️ Tự nhập" hoặc "✏️ 45 phút" | mở `IntervalDialog` | Nhập số phút, từ 1 đến 1440 |
| "Lưu" trong hộp thoại số phút | `setLockVocabMinutes` | Đổi chu kỳ đổi từ |

Sau mỗi thay đổi ở bảng này, `LockScreenNotifier.apply` áp dụng lại cài đặt.

### Trang từ vựng toàn màn hình

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Vuốt sang trái, "Từ khác" | `LockScreenVocabViewModel.turn(true)` | Từ sau |
| Vuốt sang phải | `turn(false)` | Từ trước |
| "Hiện nghĩa" | `reveal` | Hiện nghĩa |
| "Chưa nhớ" / "Đã nhớ" | `answer` | Ghi lịch ôn, sang từ tiếp |
| Vuốt lên, nút Back | `LockScreenVocabActivity.askPassword` | Điện thoại hỏi mật khẩu. App không tự mở khoá |

### Thông báo và widget

| Chỗ bấm | Hàm trong `LockScreenNotifier` | Kết quả |
|---|---|---|
| "Hiện nghĩa" | `reveal` | Hiện nghĩa |
| "Chưa nhớ" / "Đã nhớ" | `answer` | Ghi lịch ôn, đổi từ |
| "Từ khác" (thông báo), "Từ khác ›" (widget) | `showNext` | Đổi từ, không chấm |
| Chạm chỗ còn lại | `openApp` | Mở app |
| Chạm thông báo "Trang từ vựng đang bật" | `openApp` | Mở app |
| Chạm thông báo nhắc học | `MainActivity` | Khi app chưa mở: vào "Ôn hôm nay" nếu có thẻ đến hạn, không thì mở app như thường |

## Sơ đồ: đổi cài đặt màn hình khoá

```mermaid
flowchart TD
    A[Công tắc hoặc ô chọn trong Hồ sơ] --> B[ProfileViewModel]
    B --> C[(DataStore settings)]
    B --> D[LockScreenNotifier.apply]
    D --> E[LockPageService.sync]
    D --> F{Còn chỗ nào hiện từ}
    F -->|không| G[Huỷ lần đổi từ đã hẹn]
    F -->|có| H[scheduleNext hẹn LockScreenWorker]
    H -->|hết chu kỳ| I[showNext]
    I -->|worker hẹn lần sau| H
    D --> I
    I --> J[Thông báo, widget, trang toàn màn hình]
```

## Sơ đồ: trang từ vựng khi bật màn hình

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

Sau khi khởi động lại máy hoặc cập nhật app, `BootReceiver` gọi `LockPageService.sync` để bật lại service.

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

- Nguồn "Từ mình chọn": ưu tiên từ dễ quên và từ mới trong các từ đã chọn. Chưa chọn từ nào thì dùng gợi ý của app.
- Nguồn "App gợi ý": từ đến hạn, rồi từ đang học, rồi từ mới (`LockScreenVocab.next`).
- Từ chưa học thì hiện nghĩa luôn, từ đã học thì hỏi trước.

## Dữ liệu ở đâu

| Dữ liệu | Trên máy | Firestore |
|---|---|---|
| Nhắc ôn, giao diện, cài đặt màn hình khoá, từ đang hiện | DataStore `settings` | không gửi |
| Đồng ý Gemini, số lượt hỏi trong ngày | DataStore `ai_suggest` | không gửi |
| Từ trước và sau khi vuốt | bộ nhớ, mất khi app bị tắt | không gửi |
| Mức, ngày ôn, đã thuộc (chấm trên màn hình khoá) | `vocab_progress` | `users/{uid}/vocab` |
| Số lần sai, ngày lên mức | `vocab_progress` | không gửi |
| Streak, XP, XP theo ngày | `progress`, `day_xp` | `users/{uid}`, `users/{uid}/days`, `leaderboard` |

Phần lên Firestore chỉ xảy ra khi đã đăng nhập (`UserSync`). Đăng xuất không xoá dữ liệu trên máy.
