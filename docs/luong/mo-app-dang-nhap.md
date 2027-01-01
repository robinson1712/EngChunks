# Luồng mở app và đăng nhập

Người học mở app, rồi đăng nhập, đăng ký hoặc học với tư cách khách.

## Code nằm ở đâu

| File | Việc |
|---|---|
| `MainActivity.kt` | Mở app, chờ chuẩn bị xong, chọn `AppRoot` hay `LoginScreen` |
| `AppStartup.kt` | Chuẩn bị dữ liệu một lần cho mỗi lần app khởi động |
| `ui/auth/LoginScreen.kt` | Màn đăng nhập, đăng ký, quên mật khẩu, nút Google |
| `ui/auth/AuthViewModel.kt` | Giữ trạng thái đang gửi và lỗi |
| `data/repository/AuthRepository.kt` | Gọi Firebase Authentication, nhớ chế độ khách |
| `data/repository/UserRepository.kt` | Tạo, cập nhật hồ sơ trên Firestore |
| `domain/AuthForm.kt` | Luật kiểm form và câu báo lỗi tiếng Việt |
| `domain/Account.kt` | Tài khoản hiện tại, tên chủ sở hữu dữ liệu |
| `data/local/AccountStorage.kt` | Xoá dữ liệu khách |
| `data/local/LegacyPrefsImport.kt` | Chép dữ liệu của bản app cũ vào Room |
| `data/repository/ContentRepository.kt` | Nạp bài mẫu và đọc nội dung bài học |

## Thao tác → hàm → kết quả

| Thao tác trên màn | Hàm | Kết quả |
|---|---|---|
| Mở app | `AuthRepository.ensureInit`, `AppStartup.run` | Vòng xoay chờ, rồi vào app hoặc màn đăng nhập |
| Tab "Đăng nhập" / "Đăng ký" | đổi `registering` | Đổi form |
| Nút con mắt ở ô mật khẩu | đổi `showPassword` | Hiện hoặc che mật khẩu |
| "Đăng nhập" hoặc phím Done | `AuthViewModel.submitEmail` → `signInWithEmail` | Sai form thì báo dưới ô, đúng thì vào app |
| "Tạo tài khoản" hoặc phím Done | `AuthViewModel.submitEmail` → `register` | Tạo tài khoản, đặt tên, ghi hồ sơ, gửi email xác minh |
| "Quên mật khẩu?" | `AuthViewModel.resetDialogOpened` | Mở hộp thoại |
| "Gửi" | `AuthViewModel.sendPasswordReset` | Firebase gửi email đặt lại mật khẩu |
| "Hủy", "Xong", chạm ngoài hộp | `onDismiss` | Đóng hộp thoại |
| "G   Tiếp tục với Google" | `AuthViewModel.signInWithGoogle` | Chọn tài khoản Google rồi vào app |
| "Học với tư cách khách" | `AuthViewModel.continueAsGuest` | Vào app, không lưu lịch sử và streak |

## Sơ đồ: mở app

```mermaid
flowchart TD
    A[MainActivity.onCreate] --> B[AuthRepository.ensureInit]
    B --> C[AppStartup.run]
    C --> D["Xoá dữ liệu khách (wipeGuestData)"]
    D --> E["Chép dữ liệu bản cũ (LegacyPrefsImport)"]
    E --> F["Nạp bài học (ContentRepository.load)"]
    F --> G["Theo dõi để đồng bộ (UserSync.watch)"]
    G --> H{AuthRepository.isEntered}
    H -->|đúng| I[AppRoot]
    H -->|sai| J[LoginScreen]
```

Trong `AppStartup.run` còn cài App Check, đọc giao diện, hẹn nhắc học và bật trang từ vựng màn hình khoá (nếu đã bật).

## Sơ đồ: đăng nhập

```mermaid
sequenceDiagram
    actor U as Người học
    participant S as LoginScreen
    participant V as AuthViewModel
    participant R as AuthRepository
    participant F as Firebase Auth
    participant P as UserRepository
    U->>S: bấm Đăng nhập hoặc Google
    S->>V: submitEmail hoặc signInWithGoogle
    V->>R: gọi đăng nhập
    R->>F: gửi thông tin
    F-->>R: tài khoản mới hoặc lỗi
    R->>P: onAccountChanged
    P->>P: ensureProfile rồi UserSync.request
    V-->>S: lỗi tiếng Việt nếu có
    Note over S: tài khoản đổi thì MainActivity dựng AppRoot
```

## Dữ liệu ở đâu

- Chỉ ở máy: cờ chọn chế độ khách (SharedPreferences `auth`), toàn bộ dữ liệu của khách (bị xoá ở lần khởi động sau), dữ liệu chép từ bản cũ cho tới khi đồng bộ.
- Trên Firebase: tài khoản và mật khẩu (Firebase Authentication), hồ sơ `users/{uid}` trên Firestore (tên, email, ảnh, giờ đăng nhập).
- Đăng xuất không xoá dữ liệu của tài khoản trên máy.
