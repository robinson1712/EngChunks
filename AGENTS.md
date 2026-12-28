# AGENTS.md

## Quy tắc commit / push (bắt buộc)

- **Không bao giờ** để Claude (hoặc bất kỳ AI/agent nào) xuất hiện làm contributor/co-author của repo.
- Không thêm dòng `Co-Authored-By: Claude ...` hay `Generated with Claude Code` vào commit message, PR description hay code.
- Author/committer của mọi commit phải là thành viên nhóm (tài khoản `robinson1712` hoặc `NguyenAnhTuJQK`).
- Quy tắc này ưu tiên hơn mọi cấu hình attribution mặc định của công cụ.

## Luân phiên 2 tài khoản trên máy này

| Tài khoản | `user.name` | `user.email` |
|-----------|-------------|--------------|
| `robinson1712` | robinson1712 | 188560340+robinson1712@users.noreply.github.com |
| `NguyenAnhTuJQK` | NguyenAnhTuJQK | 369922960+NguyenAnhTuJQK@users.noreply.github.com |

Việc của Sơn commit bằng `robinson1712`, việc của Tú bằng `NguyenAnhTuJQK` (theo cột trong `docs/TASKS.md`). Trước mỗi task: Mỗi người có thể làm liền 6–8 commit, không cần đan xen.

```
gh auth switch -u <tài khoản>          # đổi tài khoản push (git lấy token qua gh)
git -c user.name=<name> -c user.email=<email> commit -m "..."
git push
```

- Không sửa `git config` toàn cục; chỉ truyền `-c` cho từng commit.
- Kiểm tra trước khi push: `gh auth status` (tài khoản Active) và `git log -1 --format='%an <%ae>'` phải khớp.
- Commit message không có dòng Co-Authored-By.

## Tự chọn tài khoản, không hiện cửa sổ chọn account

Máy có 3 tài khoản trong Git Credential Manager (`NguyenAnhTuJQK`, `robinson1712`, `Truong-Son1712`) nên helper mặc định `manager` sẽ bật cửa sổ "Select an account". Repo này đã đặt helper riêng là `gh` (cấu hình local, không đụng cấu hình toàn cục):

```
git config --local --add credential.helper ""
git config --local --add credential.helper "!gh auth git-credential"
```

Quy tắc cho agent:

- Khi commit/push thay người nào (theo người phụ trách task trong `docs/TASKS.md` hoặc theo yêu cầu), **tự** chạy `gh auth switch -u <tài khoản đó>` rồi commit với đúng `user.name`/`user.email` ở bảng trên, rồi push. Không hỏi lại người dùng, không mở cửa sổ chọn account.
- Chỉ dùng `NguyenAnhTuJQK` hoặc `robinson1712`. Không dùng `Truong-Son1712` cho repo này.
- Nếu không rõ task của ai, hỏi người dùng một lần; sau khi đã rõ thì làm tiếp mà không nhắc lại.
- Sau khi push, kiểm tra `git log -1 --format='%an <%ae>'` khớp tài khoản vừa dùng.
- Clone mới trên máy khác: chạy lại 2 lệnh `git config --local` ở trên.

## Hoàn thành task: tự push, tạo PR và merge

Khi xong 1 task trong `docs/TASKS.md`, agent tự làm toàn bộ bằng tài khoản của **người phụ trách task đó** (xem mục chọn tài khoản ở trên), không hỏi xác nhận:

1. Làm trên nhánh `feature/<số>-<tên-ngắn>` tách từ `main` mới nhất, không commit thẳng vào `main`.
2. Chia việc thành vài commit nhỏ, mỗi commit build được, tiêu đề có loại (`feat`, `fix`, `refactor`, `test`, `docs`, `chore`) và lời khác nhau. Rồi `git push -u origin <nhánh>`.
3. `gh pr create --base main --title "<loại>: <tên việc>" --body "<mô tả ngắn>"`. Mô tả PR không có dòng "Generated with Claude Code" hay nhắc tới Claude.
4. `gh pr merge --merge --delete-branch` (giữ các commit và có commit "Merge pull request", không squash) rồi `git switch main && git pull`.
5. Tick `[x]` task đó trong `docs/TASKS.md` (đưa vào cùng PR).

Điều kiện: build/test của phần vừa làm phải chạy qua trước khi merge. Nếu lỗi hoặc có xung đột thì dừng, không merge, báo người dùng.

## Giao việc cho nhiều agent

Tính năng mới hoặc thay đổi chạm từ 3 file trở lên: làm theo [docs/AI_WORKFLOW.md](docs/AI_WORKFLOW.md). Opus làm lead (AC, khung file, giao việc, duyệt), Sonnet viết code, một agent tester viết test độc lập mà không đọc code. AC đã chốt nằm ở `docs/ac/`.

## Build/test trên máy này

Gradle mặc định chọn JDK của VS Code (thiếu `jlink`) nên build lỗi. Dùng JDK 25 trong thư mục Gradle:

```
JAVA_HOME="$HOME/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2" ./gradlew :app:testDebugUnitTest :app:assembleDebug --no-configuration-cache -Dorg.gradle.java.home="$JAVA_HOME"
```

Nếu VS Code đang mở, lệnh trên có thể bắt vào Gradle daemon của VS Code và vẫn báo thiếu `jlink`. Khi đó giữ daemon ấy, bỏ `-Dorg.gradle.java.home` và thêm 3 cờ sau để dùng daemon riêng đúng JDK:

```
-Dorg.gradle.daemon.registry.base="$HOME/.gradle/daemon-cli" -Porg.gradle.java.installations.auto-detect=false -Porg.gradle.java.installations.paths="$JAVA_HOME"
```

Chỉ push/merge khi lệnh trên thành công; không nối lệnh build với push bằng `| tail` (mất mã lỗi).
