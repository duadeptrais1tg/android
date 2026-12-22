package com.nhom.foodtrip.tour;

import android.Manifest;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.TourDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.model.TourStop;
import com.nhom.foodtrip.util.Constants;

/**
 * (Phần C) Nhận báo thức từ AlarmManager rồi hiện NOTIFICATION nhắc giờ ăn.
 * Receiver này đăng ký TĨNH trong Manifest (khác NetworkChangeReceiver của phần A đăng ký ĐỘNG)
 * vì báo thức có thể nổ khi app không mở.
 */
public class TourReminderReceiver extends BroadcastReceiver {
    private static final String TAG = "TourReminderReceiver";
    public static final String ACTION_REMIND = "com.nhom.foodtrip.action.TOUR_REMIND";

    @Override
    public void onReceive(Context context, Intent intent) {
        long stopId = intent.getLongExtra(Constants.EXTRA_TOUR_STOP_ID, -1);
        Log.d(TAG, "onReceive stopId=" + stopId);
        if (stopId < 0) return;

        // 1. Công tắc thông báo trong Cài đặt (phần A) đang tắt -> không hiện gì
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREFS_SETTINGS, Context.MODE_PRIVATE);
        if (!prefs.getBoolean(Constants.PREF_NOTIFY_ENABLED, true)) return;

        // 2. Android 13+: chưa được cấp POST_NOTIFICATIONS thì không thể hiện thông báo
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // 3. Điểm dừng có thể đã bị xóa trước khi báo thức nổ. Đặc biệt: chức năng "Xóa dữ liệu & đặt lại"
        //    (Cài đặt của A) xóa CSDL nhưng KHÔNG hủy báo thức AlarmManager -> báo thức "mồ côi" vẫn nổ.
        //    Khi đó điểm dừng/chuyến đi không còn trong CSDL -> thoát êm: không crash, không hiện thông báo.
        TourStop stop;
        Restaurant restaurant;
        try {
            TourDao tourDao = new TourDao(context);
            stop = tourDao.getStopById(stopId);
            if (stop == null) {
                Log.d(TAG, "Bỏ qua: điểm dừng " + stopId + " không còn trong CSDL");
                return;
            }
            // Chuyến đi chứa điểm dừng cũng phải còn tồn tại (tránh mở màn hình chi tiết của chuyến đã mất)
            if (tourDao.getById(stop.getTourId()) == null) {
                Log.d(TAG, "Bỏ qua: chuyến đi " + stop.getTourId() + " không còn trong CSDL");
                return;
            }
            restaurant = new RestaurantDao(context).getById(stop.getRestaurantId());
        } catch (RuntimeException e) {
            // CSDL đang bị xóa/tạo lại giữa chừng... -> không để receiver làm app crash
            Log.w(TAG, "Không đọc được CSDL, bỏ qua báo thức", e);
            return;
        }
        String restaurantName = restaurant != null ? restaurant.getName()
                : context.getString(R.string.tour_unknown_restaurant);

        // Bấm vào thông báo -> mở TourDetailActivity. PendingIntent phải FLAG_IMMUTABLE (Android 12+)
        Intent open = new Intent(context, TourDetailActivity.class);
        open.putExtra(Constants.EXTRA_TOUR_ID, stop.getTourId());
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(context, (int) stopId, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Channel đã được tạo ở FoodTripApp (bắt buộc từ Android 8)
        Notification notification = new NotificationCompat.Builder(context, Constants.CHANNEL_TOUR_REMINDER)
                .setSmallIcon(R.drawable.ic_nav_tour)
                .setContentTitle(context.getString(R.string.tour_notif_reminder_title))
                .setContentText(context.getString(R.string.tour_notif_reminder_text, restaurantName))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build();

        // Mỗi điểm dừng 1 notification id riêng để không đè nhau
        NotificationManagerCompat.from(context).notify((int) stopId, notification);
    }
}
