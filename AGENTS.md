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

Việc của Sơn commit bằng `robinson1712`, việc của Tú bằng `NguyenAnhTuJQK` (theo cột trong `docs/TASKS.md`). Trước mỗi task:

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
