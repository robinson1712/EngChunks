# Luồng Xếp hạng tuần

Người học xem mình đứng thứ mấy theo XP của tuần này hoặc tuần trước.

## Code nằm ở đâu

| File | Việc |
|---|---|
| `ui/leaderboard/LeaderboardScreen.kt` | Vẽ bảng và thẻ "Hạng của bạn" |
| `ui/leaderboard/LeaderboardViewModel.kt` | Chọn tuần, gửi điểm của mình lên rồi tải bảng |
| `data/repository/LeaderboardRepository.kt` | Đọc top 20 trên Firestore |
| `data/sync/UserSync.kt` | Ghi điểm của mình lên bảng (`pushLeaderboard`) |
| `domain/Leaderboard.kt` | Xếp hạng, người cần vượt, khoảng ngày của tuần |
| `firebase/firestore.rules` | Phải đăng nhập mới đọc được; mỗi lần ghi XP tăng tối đa 100 |

## Thao tác → hàm → kết quả

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Mũi tên quay lại | `onBack` | Về Trang chủ |
| "Tuần này" / "Tuần trước" | `LeaderboardViewModel.selectLastWeek` | Tải bảng của tuần đã chọn |
| "Làm mới" | `LeaderboardViewModel.load` | Đồng bộ (nếu xem tuần này) rồi tải lại |
| "Thử lại" (chưa tải được gì) | `LeaderboardViewModel.load` | Tải lại |
| "Đăng nhập" (khách) | `onLogin` | Mở Hồ sơ |

## Sơ đồ

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as LeaderboardScreen
    participant V as LeaderboardViewModel
    participant Y as UserSync
    participant R as LeaderboardRepository
    participant F as Firestore
    U->>S: mở màn hoặc bấm Làm mới
    S->>V: load
    V->>Y: sync (chỉ tuần này, chờ tối đa 6 giây)
    Y->>F: ghi leaderboard/tuần/entries/uid
    V->>V: tính myXp từ progress trên máy
    V->>R: load(tuần, tài khoản, myXp)
    R->>F: top 20 theo xp
    F-->>R: từ máy chủ hoặc bộ nhớ đệm
    R-->>V: LeaderboardData
    V-->>S: state
```

Luật đáng chú ý (`domain/Leaderboard.kt`):

- Cùng XP thì cùng hạng, người 0 XP không lên bảng.
- Điểm của mình lấy số lớn hơn giữa máy và máy chủ.
- Ngoài top 20 thì đếm số người hơn điểm để ra hạng; mất mạng thì hạng hiện "Chưa rõ".

## Dữ liệu ở đâu

- Chỉ ở máy: giờ tải bảng gần nhất (SharedPreferences `leaderboard`), bộ nhớ đệm của Firestore để xem khi mất mạng.
- Trên Firestore: `leaderboard/{tuần}/entries/{uid}` gồm tên, ảnh, XP tuần. Người đã đăng nhập đều đọc được.
- Khách không xem được bảng và không lên bảng.
