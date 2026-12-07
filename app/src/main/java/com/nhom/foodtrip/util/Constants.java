package com.nhom.foodtrip.util;

/**
 * Hằng số dùng chung giữa các phần. Muốn thêm hằng số mới: báo nhóm
 * (hoặc đặt hằng số riêng trong class của phần mình).
 */
public final class Constants {
    private Constants() {
    }

    // ===== Khóa extra truyền giữa các màn hình =====
    public static final String EXTRA_RESTAURANT_ID = "extra_restaurant_id";
    public static final String EXTRA_DESTINATION_ID = "extra_destination_id";
    public static final String EXTRA_TOUR_ID = "extra_tour_id";
    public static final String EXTRA_TOUR_STOP_ID = "extra_tour_stop_id";
    public static final String EXTRA_REVIEW_ID = "extra_review_id";

    // ===== Kênh thông báo (tạo trong FoodTripApp) =====
    public static final String CHANNEL_TOUR_REMINDER = "tour_reminder";
    public static final String CHANNEL_TOUR_SERVICE = "tour_service";

    // ===== SharedPreferences cài đặt (phần A ghi, FoodTripApp đọc khi khởi động) =====
    public static final String PREFS_SETTINGS = "foodtrip_settings";
    /** Giá trị kiểu int: AppCompatDelegate.MODE_NIGHT_NO / YES / FOLLOW_SYSTEM */
    public static final String KEY_NIGHT_MODE = "night_mode";
    /**
     * boolean (mặc định true): bật/tắt thông báo nhắc lịch trình.
     * A ghi ở SettingsActivity; C đọc trước khi đặt/hiện nhắc:
     * ctx.getSharedPreferences(PREFS_SETTINGS, MODE_PRIVATE).getBoolean(PREF_NOTIFY_ENABLED, true)
     */
    public static final String PREF_NOTIFY_ENABLED = "notify_enabled";

    // ===== Tham số sortBy cho RestaurantDao.search(...) =====
    public static final String SORT_NAME = "name";
    public static final String SORT_NEWEST = "newest";
}
