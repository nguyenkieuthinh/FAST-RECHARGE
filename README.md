# FAST-RECHARGE · Fast Trạm Sạc Nhanh

Ứng dụng Android tìm trạm sạc xe điện, viết bằng Kotlin + Jetpack Compose.

- **Dữ liệu trạm:** 4.540 trạm từ EVCS, đóng gói trong `app/src/main/assets/stations_seed.json` và cache bằng Room.
- **Tài khoản & dữ liệu người dùng:** Firebase Authentication + Cloud Firestore.
- **Bản đồ:** MapLibre + OpenFreeMap.

## Chức năng

| Nhóm | Chức năng |
|---|---|
| Tài khoản | Đăng nhập email/Google, đăng ký, quên mật khẩu, xác minh email, chế độ khách |
| Bản đồ | Bản đồ trạm, marker/cluster, vị trí hiện tại, chỉ đường |
| Tìm kiếm | Tìm theo tên/địa chỉ/nhà vận hành, lọc DC nhanh, đang hoạt động, nhà vận hành |
| Trạm | Chi tiết trạm, công suất, số cổng, giờ mở, đánh giá, chia sẻ |
| Đã lưu | Nhiều danh sách, tạo/đổi tên/xóa, đồng bộ Firestore, cache Room |
| Đóng góp | Gửi trạm mới, theo dõi trạng thái chờ duyệt/từ chối |
| Đánh giá | Viết/sửa/xóa đánh giá, báo lỗi trạm |
| Quản trị | Dashboard, quản lý trạm, duyệt đóng góp, xử lý báo lỗi, phân quyền |

## Cài đặt

1. Mở project bằng Android Studio.
2. Đặt `app/google-services.json` (đã có trong repo này).
3. Bật **Authentication → Email/Password** và **Google** trong Firebase Console.
4. Tạo **Cloud Firestore**.
5. Deploy rules:

```bash
npm install -g firebase-tools
firebase login
firebase deploy --only firestore:rules
```

6. Build:

```bash
./gradlew :app:assembleDebug
# hoặc
./scripts/dev.sh
```

## Cấp quyền admin

Sau khi đăng nhập lần đầu, vào Firebase Console → Firestore → `users/{uid}` → sửa:

```json
{ "role": "admin" }
```

Đăng xuất/đăng nhập lại, mục **Quản trị hệ thống** sẽ hiện trong Hồ sơ.

## Firestore

| Collection | Nội dung |
|---|---|
| `users/{uid}` | Hồ sơ, `role`, `disabled` |
| `users/{uid}/saved/{stationId}` | Trạm đã lưu |
| `users/{uid}/lists/{listId}` | Tên danh sách đã lưu |
| `stations/{id}` | Trạm do admin thêm/sửa (seed nằm trong JSON) |
| `reviews/{id}` | Đánh giá trạm |
| `reports/{id}` | Báo lỗi trạm |
| `contributions/{id}` | Trạm người dùng đóng góp |
| `config/{id}` | Cấu hình phiên bản (tuỳ chọn) |

Quy tắc bảo mật: `firestore.rules`. Chi tiết: `docs/FIREBASE-SETUP.md`.

## Ảnh và video nộp bài

```bash
./scripts/dev.sh --clean
./scripts/ui.sh                 # xem text/toạ độ
./scripts/shot.sh 03_dang-nhap  # -> docs/review/03_dang-nhap.png (rộng 560 px)
./scripts/record.sh             # quay video demo
./scripts/video-frames.sh docs/review/demo.mp4 00:00:03 00:00:12
```

Danh sách 22 ảnh: `docs/review/CHECKLIST.md`.

## Cấu trúc chính

```text
app/src/main/java/com/thinhnk/fastapp/
├── auth/                 Firebase Auth, hồ sơ
├── data/                 Room: stations, saved_lists, saved_items
│   └── remote/           Firestore: saved, stations, reviews, reports, contributions, users
└── ui/
    ├── AppRoot.kt        Splash → Onboarding → Auth → AppNavHost
    ├── AppNav.kt         Điều hướng 22 màn
    ├── MapScreen.kt      Bản đồ + tìm kiếm nhanh
    ├── SearchScreen.kt   Tìm kiếm & lọc
    ├── StationDetailScreen.kt
    ├── SavedScreen.kt
    ├── ContributeScreen.kt
    ├── MyContributionsScreen.kt
    ├── WriteReviewScreen.kt
    ├── MyReviewsScreen.kt
    ├── ProfileScreen.kt
    ├── VerifyEmailScreen.kt
    └── AdminScreens.kt   Dashboard + 5 màn quản trị
```

## Nguồn dữ liệu

Dữ liệu trạm: Công ty Cổ phần EVCS (evcs.vn), dùng cho mục đích học tập.
