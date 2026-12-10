# Script chụp ảnh / quay video review

Bộ script lấy ý tưởng từ `ecomer-vku-app`, đã đổi package sang FAST-RECHARGE.

## Yêu cầu

- Điện thoại/emulator đã bật **USB debugging** và hiện trong `adb devices`.
- Có `adb`, `ffmpeg` (đã kiểm tra trên máy này).
- App đã cài: `./scripts/dev.sh`.

## 1. Chụp ảnh trực tiếp

```bash
adb devices
./scripts/emu.sh start             # bật emulator 2 GB RAM
./scripts/dev.sh --clean          # build + cài + mở
./scripts/ui.sh                   # xem text + toạ độ đang hiện
./scripts/tap.sh "Đăng nhập"      # bấm theo text
./scripts/tap.sh --field 1        # bấm ô nhập thứ 1
./scripts/type.sh "abc@gmail.com" # nhập chữ
./scripts/shot.sh 03_dang-nhap    # -> docs/review/03_dang-nhap.png
./scripts/log.sh errors           # kiểm tra lỗi
```

Tắt emulator khi không dùng:

```bash
./scripts/emu.sh stop
```

Chạy cả kịch bản:

```bash
./scripts/flow.sh scripts/flows/chup-anh.txt
```

## 2. Quay video rồi trích ảnh

```bash
./scripts/record.sh
# thao tác trên máy, bấm Ctrl+C để dừng
# -> docs/review/demo.mp4

./scripts/video-frames.sh docs/review/demo.mp4 00:00:03 00:00:12 00:00:25
# -> docs/review/frames/01_00-00-03.png ...
```

Nếu video quay cả màn hình desktop, cắt đúng vùng điện thoại:

```bash
CROP="720:1280:180:0" ./scripts/video-frames.sh docs/review/demo.mp4 00:00:05
```

## 3. Quy chuẩn ảnh

- Rộng **560 px**, cao tự động → mỗi ảnh khoảng **0,7 MP** (< 1 MP).
- Định dạng PNG, tên `số_thứ-tự_ten-man.png`.
- Đủ 22 ảnh theo `docs/review/CHECKLIST.md`.
- Ảnh màn chưa làm: dùng wireframe Figma/Excalidraw, cùng khung điện thoại.

## 4. Đưa vào báo cáo

Mục II dùng bảng 2 cột như mẫu:

| Screen | Screen Design |
|---|---|
| 3. Đăng nhập | `docs/review/03_dang-nhap.png` |
| 8. Trang chủ – Bản đồ | `docs/review/08_ban-do.png` |

Mục III chèn thêm `firestore.png` và `auth-nguoi-dung.png`.

## 5. Lưu ý

- `adb shell input text` không nhập tốt tiếng Việt có dấu; dùng email/mật khẩu ASCII.
- `screenrecord` tối đa 180 giây mỗi lần.
- `shot.sh` tự resize bằng ffmpeg; không cần chỉnh tay.
