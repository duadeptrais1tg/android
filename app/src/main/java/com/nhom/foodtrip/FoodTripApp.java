package com.nhom.foodtrip;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;

import com.nhom.foodtrip.util.Constants;

/**
 * Lớp Application: chạy 1 lần khi tiến trình app khởi động, trước mọi Activity.
 * - Tạo NotificationChannel (bắt buộc từ Android 8 / API 26 trước khi hiện thông báo).
 * - Áp dụng chế độ sáng/tối người dùng đã chọn trong Cài đặt.
 */
public class FoodTripApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        applySavedNightMode();
        createNotificationChannels();
    }

    private void applySavedNightMode() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_SETTINGS, MODE_PRIVATE);
        int mode = prefs.getInt(Constants.KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    private void createNotificationChannels() {
        // Dưới API 26 không có khái niệm channel
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm == null) return;

        NotificationChannel reminder = new NotificationChannel(
                Constants.CHANNEL_TOUR_REMINDER,
                getString(R.string.channel_tour_reminder_name),
                NotificationManager.IMPORTANCE_HIGH);
        reminder.setDescription(getString(R.string.channel_tour_reminder_desc));

        NotificationChannel service = new NotificationChannel(
                Constants.CHANNEL_TOUR_SERVICE,
                getString(R.string.channel_tour_service_name),
                NotificationManager.IMPORTANCE_LOW);
        service.setDescription(getString(R.string.channel_tour_service_desc));

        nm.createNotificationChannel(reminder);
        nm.createNotificationChannel(service);
    }
}
