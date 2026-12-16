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
