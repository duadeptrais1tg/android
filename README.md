# FoodTrip – Đồ án Lập trình di động (nhóm 3 người)

Java + XML Views + SQLite (SQLiteOpenHelper) + Material 3 + Glide. minSdk 24, package `com.nhom.foodtrip`.

## Bắt đầu
```bash
git clone https://github.com/duadeptrais1tg/android.git
cd android
git checkout -b feature/<phan-cua-ban>     # feature/auth (A), feature/restaurant (B), feature/review-tour (C)
```
Mở bằng Android Studio, Sync Gradle, chạy `./gradlew assembleDebug`.

## Phân công
| Phần | Package | Strings | Prefix layout |
|---|---|---|---|
| A – Tài khoản | `auth/`, `receiver/`, `UserDao`, `FavoriteDao`, `SessionManager`, `PasswordUtils` | `strings_auth.xml` (`auth_`) | `activity_auth_*`, `fragment_auth_*` |
| B – Quán ăn & điểm đến | `restaurant/`, `RestaurantDao`, `DestinationDao`, `DishDao` | `strings_restaurant.xml` (`rest_`) | `activity_rest_*`, `item_rest_*`, `activity_dest_*` |
| C – Đánh giá & lịch trình | `review/`, `tour/`, `ReviewDao`, `TourDao` | `strings_review.xml` (`review_`, `tour_`) | `activity_review_*`, `item_review_*`, `activity_tour_*` |

## Quy ước
- KHÔNG sửa file chung: `AndroidManifest.xml`, `*.gradle.kts`, `DatabaseHelper`, `MainActivity`, `FoodTripApp`, `themes.xml`, `colors.xml`, `strings.xml`, `model/*`, `Constants`, `ImageUtils`. Cần đổi → ghi vào `NOTES_<nhánh>.md` và báo nhóm.
- Mỗi người chỉ sửa hàm `seedXxx()` của bảng mình trong `SeedData`.
- Gọi chức năng của người khác chỉ qua các hàm "hợp đồng" (đã có sẵn chữ ký trong các file khung).
- Ảnh: luôn dùng `ImageUtils.load(context, image, imageView)`. Ảnh người dùng chọn (GetContent) thì gọi `ImageUtils.copyToInternalStorage(context, uri)` rồi lưu chuỗi `file://...` trả về vào CSDL.
- Cài đặt thông báo: C đọc `getSharedPreferences(Constants.PREFS_SETTINGS, MODE_PRIVATE).getBoolean(Constants.PREF_NOTIFY_ENABLED, true)` trước khi nhắc lịch trình.
- `MainActivity` đã có `MaterialToolbar` chung (Options Menu ⋮ do A gắn). Các Fragment tab (Home, Destination, Tour, Profile) KHÔNG tự thêm toolbar riêng; muốn đổi tiêu đề thì gọi `requireActivity().setTitle(...)`.
- Các file đang ghi `KHUNG` / `TODO phần X` là chỗ để từng phần cài đặt; layout tạm `activity_placeholder` / `fragment_placeholder` sẽ được thay.
- Commit nhỏ theo từng chức năng trên nhánh của mình; merge vào `main` qua Pull Request.
