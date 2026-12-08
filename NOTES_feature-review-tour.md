# NOTES – nhánh `feature/review-tour` (Thành viên C)

## 1. Cần báo cả nhóm (mình KHÔNG được tự sửa các file chung)

### 1.1 AndroidManifest.xml chưa khai báo `BootReceiver` (yêu cầu của phần C)
Class `tour/BootReceiver.java` đã viết xong nhưng chỉ chạy khi Manifest có khai báo. Cần người giữ Manifest thêm:

```xml
<!-- Quyền nhận BOOT_COMPLETED để đặt lại báo thức nhắc lịch trình sau khi khởi động máy -->
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />

<!-- trong <application>, cạnh TourReminderReceiver -->
<receiver
    android:name=".tour.BootReceiver"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.BOOT_COMPLETED" />
    </intent-filter>
</receiver>
```
(`exported="true"` vì broadcast BOOT_COMPLETED do hệ thống gửi; receiver chỉ xử lý đúng action đó.)

### 1.2 Khác biệt giữa prompt và code khung (mình đã bám theo code khung)
| Prompt nói | Code thật | Cách mình xử lý |
|---|---|---|
| `Constants.PREF_NOTIFY_ENABLED` | `Constants.PREFS_SETTINGS` + `KEY_NOTIFICATIONS_ENABLED` | Receiver đọc `getSharedPreferences(PREFS_SETTINGS).getBoolean(KEY_NOTIFICATIONS_ENABLED, true)` (mặc định BẬT). **A cần ghi đúng khóa này** khi làm công tắc ở Cài đặt. |
| `ImageUtils.copyToInternalStorage` | không có (ImageUtils là file chung) | Viết hàm riêng `copyToInternalStorage` trong `WriteReviewActivity`, chép ảnh vào `filesDir/review_images/`, lưu `file://...` vào cột `image`. |

### 1.3 Gợi ý cho B
- `ReviewListFragment` có chiều cao `wrap_content` và RecyclerView không tự cuộn → nên đặt fragment trong **`NestedScrollView`** của trang chi tiết quán.
- Fragment có sẵn nút **"Viết đánh giá"** (tự mở `WriteReviewActivity`, tự nạp lại ở `onResume`). Nếu B cũng có nút viết review thì nên bỏ 1 trong 2 để khỏi trùng.
- Nút "Thêm vào lịch trình" của B: mở `AddTourStopActivity` với extra `Constants.EXTRA_RESTAURANT_ID`.

### 1.4 Gợi ý cho A
- Mở `MyReviewsActivity` từ trang Cá nhân bằng `startActivity(new Intent(ctx, MyReviewsActivity.class))`.
- Các màn hình của C cần `SessionManager.isLoggedIn()` / `getCurrentUserId()` đã cài đặt (hiện là khung trả `false`/`-1` nên C sẽ báo "Vui lòng đăng nhập").
- `UserDao.getById` đang trả `null` → tên người viết hiện "Người dùng ẩn danh" cho tới khi A cài đặt.

## 2. Cách test từng chức năng
(Cần A đăng nhập được và B có dữ liệu quán thì test đầy đủ.)
1. **Danh sách đánh giá**: mở chi tiết 1 quán (B nhúng `ReviewListFragment`) → thấy điểm TB, thanh 5→1 sao, danh sách; bấm chip sao để lọc; quán chưa có review → "Chưa có đánh giá – hãy là người đầu tiên!".
2. **Viết/sửa/xóa review**: bấm "Viết đánh giá" → chọn sao, nhập < 10 ký tự → báo lỗi; chọn ảnh; gõ rồi bấm Back → hộp thoại xác nhận; Lưu → quay về danh sách đã cập nhật. Viết lần 2 cho cùng quán → chuyển sang sửa. Review của mình có ⋮ → Sửa/Xóa (có xác nhận).
3. **Đánh giá của tôi**: Cá nhân → Đánh giá của tôi → bấm dòng mở chi tiết quán; nút Up quay lại.
4. **Tạo chuyến**: tab Lịch trình → FAB → nhập tên, chọn ngày → Lưu. Vuốt dòng để xóa → Snackbar "Hoàn tác".
5. **Thêm điểm dừng + nhắc giờ**: vào chuyến → Thêm điểm dừng → chọn giờ cách hiện tại **> 15 phút** (vd +17 phút) → lần đầu hiện xin quyền thông báo (Android 13+) → sau ~2 phút sẽ có thông báo "Sắp đến giờ ăn tại …". Bấm thông báo mở chi tiết chuyến.
6. **Foreground service**: chi tiết chuyến → "Bắt đầu food tour" → thông báo cố định (không vuốt xóa được) với nút "Kết thúc". Xem Logcat tag `TourService` (onCreate/onStartCommand/onDestroy). Cần chuyến có điểm dừng với giờ ghé còn ở tương lai.
7. **Boot**: (sau khi Manifest có BootReceiver) đặt nhắc, khởi động lại emulator, xem Logcat tag `BootReceiver`.

## 3. Kiến thức Android → file (để vấn đáp)
| Kiến thức | File |
|---|---|
| Fragment + Bundle arguments + vòng đời | `review/ReviewListFragment.java` (`newInstance`, `onCreate`, `onViewCreated`, `onResume`, `onDestroyView`); `tour/TourFragment.java` (`onHiddenChanged`) |
| RecyclerView + Adapter + ViewHolder | `review/ReviewAdapter.java`, `tour/TourAdapter.java`, `tour/TourStopAdapter.java` |
| ItemTouchHelper vuốt xóa + Snackbar Hoàn tác | `tour/TourFragment.java` (`attachSwipeToDelete`, `deleteWithUndo`) |
| RatingBar (stepSize 0.5) | `res/layout/activity_review_write.xml`, `review/WriteReviewActivity.java` |
| ChipGroup + LinearProgressIndicator | `res/layout/fragment_review_list.xml`, `review/ReviewListFragment.java` |
| PopupMenu | `review/ReviewAdapter.java` (`showPopup`), `tour/TourStopAdapter.java` |
| AlertDialog | `ReviewListFragment` (xóa), `WriteReviewActivity` (xác nhận Back), `TourFragment` (tạo chuyến), `AddTourStopActivity` (giải thích quyền) |
| DatePickerDialog / TimePickerDialog | `tour/TourFragment.java` / `tour/AddTourStopActivity.java` |
| registerForActivityResult (chọn ảnh, xin quyền) | `WriteReviewActivity` (`GetContent`), `AddTourStopActivity` (`RequestPermission`) |
| setResult / finish | `WriteReviewActivity.save()`, `AddTourStopActivity.saveStop()` |
| OnBackPressedDispatcher | `WriteReviewActivity` (`backCallback`) |
| SQLite: AVG, COUNT, GROUP BY | `db/ReviewDao.java` (`getAverageRating`, `countByRestaurant`, `getStarCounts`) |
| SQLite: JOIN, CASCADE | `db/TourDao.java` (`getUpcomingStops`, `delete`) |
| AlarmManager + PendingIntent (FLAG_IMMUTABLE) | `tour/TourAlarmHelper.java` |
| BroadcastReceiver đăng ký tĩnh | `tour/TourReminderReceiver.java`, `tour/BootReceiver.java` (comment so sánh tĩnh/động) |
| Notification + NotificationChannel | `tour/TourReminderReceiver.java`, `tour/TourForegroundService.java` (channel tạo ở `FoodTripApp`) |
| Foreground Service + vòng đời | `tour/TourForegroundService.java` |
| Handler (không chặn main thread) | `tour/TourForegroundService.java` (`ticker`) |
| Quyền runtime POST_NOTIFICATIONS | `tour/AddTourStopActivity.java` (`onSaveClicked`) |

## 4. Chưa kiểm tra được
Môi trường làm việc của mình không tải được Android SDK/Gradle nên **chưa chạy `./gradlew assembleDebug` và chưa test trên emulator**. Cần chạy trên máy thật của nhóm; lỗi biên dịch (nếu có) gửi lại để sửa.
