# FAST-RECHARGE · Fast Trạm Sạc Nhanh

Ứng dụng Android tìm trạm sạc xe điện, viết bằng **Kotlin + Jetpack Compose**.

- **Dữ liệu trạm:** 4.540 trạm từ EVCS, đóng gói trong `app/src/main/assets/stations_seed.json` và cache bằng Room.
- **Tài khoản & dữ liệu người dùng:** Firebase Authentication + Cloud Firestore.
- **Bản đồ:** MapLibre + OpenFreeMap.

## Tính năng

| Nhóm | Chức năng |
|---|---|
| Tài khoản | Đăng nhập email/Google, đăng ký, quên mật khẩu, xác minh email, chế độ khách |
| Bản đồ | Bản đồ trạm, marker, vị trí hiện tại, chỉ đường |
| Tìm kiếm | Tìm theo tên/địa chỉ/nhà vận hành, lọc DC nhanh, đang hoạt động, nhà vận hành |
| Trạm | Chi tiết trạm, công suất, số cổng, giờ mở, đánh giá, chia sẻ |
| Đã lưu | Nhiều danh sách, tạo/đổi tên/xóa, đồng bộ Firestore, cache Room |
| Đóng góp | Gửi trạm mới, theo dõi trạng thái chờ duyệt/từ chối |
| Đánh giá | Viết/sửa/xóa đánh giá, báo lỗi trạm |
| Quản trị | Dashboard, quản lý trạm, duyệt đóng góp, xử lý báo lỗi, phân quyền |

## Công nghệ

| Thành phần | Vai trò |
|---|---|
| Kotlin + Jetpack Compose (Material 3) | UI, điều hướng bằng Navigation Compose |
| Room | Cache trạm, danh sách đã lưu; đọc offline |
| Firebase Authentication | Đăng nhập email/mật khẩu, Google, khách |
| Cloud Firestore | Hồ sơ, trạm đã lưu, danh sách, đánh giá, báo lỗi, đóng góp |
| MapLibre + OpenFreeMap | Bản đồ, marker trạm |
| JSON seed | 4.540 trạm EVCS, nạp lần đầu vào Room |

## Giao diện

28 màn hình, chụp từ app thật trên emulator. Ảnh đã che thông tin tài khoản demo.

### Khởi động và tài khoản

<table>
<tr>
<td align="center" width="50%"><img src="screenshots/01_start.png" width="330"><br><sub><b>1.</b> Splash</sub></td>
<td align="center" width="50%"><img src="screenshots/02_login.png" width="330"><br><sub><b>2.</b> Đăng nhập</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/03_register.png" width="330"><br><sub><b>3.</b> Đăng ký</sub></td>
<td align="center"><img src="screenshots/04_otp-verify-email.png" width="330"><br><sub><b>4.</b> Xác minh email</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/05_reset-password.png" width="330"><br><sub><b>5.</b> Quên mật khẩu</sub></td>
<td align="center"><img src="screenshots/06_admin-home.png" width="330"><br><sub><b>6.</b> Trang quản trị</sub></td>
</tr>
</table>

### Bản đồ và trạm sạc

<table>
<tr>
<td align="center" width="50%"><img src="screenshots/07_normal-user-home.png" width="330"><br><sub><b>7.</b> Bản đồ</sub></td>
<td align="center" width="50%"><img src="screenshots/08_admin-product-list.png" width="330"><br><sub><b>8.</b> Admin – quản lý trạm</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/09_normal-user-product-list.png" width="330"><br><sub><b>9.</b> Danh sách trạm</sub></td>
<td align="center"><img src="screenshots/10_product-details.png" width="330"><br><sub><b>10.</b> Chi tiết trạm</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/11_cart.png" width="330"><br><sub><b>11.</b> Trạm đã lưu</sub></td>
<td align="center"></td>
</tr>
</table>

### Đóng góp, danh sách và đánh giá

<table>
<tr>
<td align="center" width="50%"><img src="screenshots/12_place-order.png" width="330"><br><sub><b>12.</b> Gửi đóng góp trạm</sub></td>
<td align="center" width="50%"><img src="screenshots/13_track-orders.png" width="330"><br><sub><b>13.</b> Đóng góp của tôi</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/14_order-details.png" width="330"><br><sub><b>14.</b> Chi tiết đóng góp</sub></td>
<td align="center"><img src="screenshots/15_manage-address.png" width="330"><br><sub><b>15.</b> Quản lý danh sách</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/16_add-address.png" width="330"><br><sub><b>16.</b> Thêm danh sách</sub></td>
<td align="center"><img src="screenshots/17_edit-address.png" width="330"><br><sub><b>17.</b> Sửa danh sách</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/18_manage-review.png" width="330"><br><sub><b>18.</b> Đánh giá của tôi</sub></td>
<td align="center"><img src="screenshots/19_add-review.png" width="330"><br><sub><b>19.</b> Viết đánh giá</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/20_edit-review.png" width="330"><br><sub><b>20.</b> Sửa đánh giá</sub></td>
<td align="center"></td>
</tr>
</table>

### Quản trị

<table>
<tr>
<td align="center" width="50%"><img src="screenshots/21_manage-product.png" width="330"><br><sub><b>21.</b> Quản lý trạm</sub></td>
<td align="center" width="50%"><img src="screenshots/22_add-product.png" width="330"><br><sub><b>22.</b> Thêm trạm</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/23_profile.png" width="330"><br><sub><b>23.</b> Hồ sơ</sub></td>
<td align="center"><img src="screenshots/24_admin-dashboard.png" width="330"><br><sub><b>24.</b> Tổng quan</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/25_admin-report.png" width="330"><br><sub><b>25.</b> Xử lý báo lỗi</sub></td>
<td align="center"><img src="screenshots/26_admin-report-filter.png" width="330"><br><sub><b>26.</b> Lọc báo cáo</sub></td>
</tr>
<tr>
<td align="center"><img src="screenshots/27_admin-update-order.png" width="330"><br><sub><b>27.</b> Cập nhật đóng góp</sub></td>
<td align="center"><img src="screenshots/28_admin-update-order-status.png" width="330"><br><sub><b>28.</b> Cập nhật báo lỗi</sub></td>
</tr>
</table>

## Cơ sở dữ liệu

<p align="center"><img src="screenshots/erd.png" width="820" alt="Sơ đồ ERD"></p>
<p align="center"><em>Sơ đồ ERD trên Cloud Firestore</em></p>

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

Quy tắc bảo mật: `firestore.rules`. Chi tiết: `docs/FIREBASE-SETUP.md` (thư mục `docs/` giữ cục bộ, không đưa lên git).

## Cấu trúc chính

```text
app/src/main/java/com/thinhnk/fastapp/
├── auth/                 Firebase Auth, hồ sơ
├── data/                 Room: stations, saved_lists, saved_items
│   └── remote/           Firestore: saved, stations, reviews, reports, contributions, users
└── ui/
    ├── AppRoot.kt        Splash → Onboarding → Auth → AppNavHost
    ├── AppNav.kt         Điều hướng 28 màn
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
    └── AdminScreens.kt   Dashboard + các màn quản trị
```

## Cài đặt

1. Mở project bằng Android Studio.
2. Đặt `app/google-services.json` của Firebase project (file này không đưa lên git).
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

## Nguồn dữ liệu

Dữ liệu trạm: Công ty Cổ phần EVCS (evcs.vn), dùng cho mục đích học tập.
