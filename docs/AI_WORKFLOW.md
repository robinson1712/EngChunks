# Quy trình giao việc cho AI

Áp dụng cho tính năng mới hoặc thay đổi chạm từ 3 file trở lên. Việc nhỏ hơn thì làm thẳng, không cần quy trình này.

## Ba vai

| Vai | Model | Làm | Không làm |
|-----|-------|-----|-----------|
| **Lead** | Opus | Viết AC riêng, chốt AC chung, viết khung file, giao việc, duyệt diff, chạy build/test, commit | Không viết phần thân code thay coder, trừ sửa nhỏ khi duyệt |
| **Coder** | Sonnet ([.claude/agents/coder.md](../.claude/agents/coder.md)) | Viết AC riêng, điền code vào khung, tự build | Không sửa AC, không sửa test của tester, không commit |
| **Tester** | Sonnet ([.claude/agents/tester.md](../.claude/agents/tester.md)) | Viết test chỉ từ AC và chữ ký hàm | Không đọc phần cài đặt, không hỏi coder |

## Luồng

```
yêu cầu
  ├─► Lead viết AC ──┐
  └─► Coder viết AC ─┴─► Lead gộp ─► Coder phản biện ─► AC chung (docs/ac/)
                                                           │
                                          Lead viết khung (chữ ký + TODO)
                                                           │
                              ┌────────────────────────────┴───────────┐
                              ▼                                        ▼
                    Coder điền code vào khung            Tester viết test từ AC + khung
                              └────────────────────────────┬───────────┘
                                                           ▼
                              Lead ghép, chạy test ─► đỏ: đối chiếu AC ─► sửa ─► chạy lại
                                                           ▼
                                        duyệt diff ─► build ─► PR ─► merge
```

## Từng bước

1. **AC độc lập.** Lead và coder mỗi người viết một bản, không xem bản của nhau. Mỗi AC một dòng, kiểm chứng được, dạng "Khi … thì …".
2. **Thống nhất AC.** Lead gộp hai bản, ghi rõ chỗ khác nhau và lý do chọn. Coder phản biện một lượt rồi lead chốt vào `docs/ac/<số việc>-<tên>.md`. Sau đó chỉ lead được sửa file này.
3. **Khung.** Lead tạo file mới với chữ ký hàm, KDoc và `TODO()`, kèm danh sách file cũ cần sửa. Khung phải build được.
4. **Code và test song song.** Coder làm trên nhánh. Tester làm trong thư mục riêng chỉ có AC và khung, và được dặn không mở file nào ngoài đó (công cụ không chặn cứng, nên lead kiểm lại danh sách file tester đã đọc).
5. **Ghép và chạy.** Test đỏ thì đối chiếu AC:
   - code sai AC → coder sửa code;
   - test hiểu sai AC → tester sửa test, ghi lại lý do;
   - AC mơ hồ → lead sửa AC trước, rồi mới sửa code hoặc test.

   Không sửa test chỉ để cho xanh. Test xanh ngay lần đầu thì phá thử một chốt trong code để chắc test có đỏ, rồi trả lại.
6. **Duyệt và merge.** Lead đọc toàn bộ diff, chạy build + test theo [AGENTS.md](../AGENTS.md), rồi commit bằng tài khoản người phụ trách và mở PR.

## Quy ước code khi giao việc

- Đúng lớp `ui → data → domain` (xem README). Luật nghiệp vụ nằm ở `domain`, thuần Kotlin, có unit test.
- KDoc tiếng Việt cho class và hàm public. Trong thân hàm chỉ comment **lý do** (vì sao phải làm vậy), không diễn lại code. Luồng đi qua nhiều lớp thì mô tả một lần ở đầu class điều phối.
- Dùng lại thành phần có sẵn trước khi viết mới.
