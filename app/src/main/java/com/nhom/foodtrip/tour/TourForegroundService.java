package com.nhom.foodtrip.tour;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.TourDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.model.TourStop;
import com.nhom.foodtrip.util.Constants;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/**
 * (Phần C) Foreground service chạy khi bấm "Bắt đầu food tour".
 * Hiện notification cố định "Đang food tour: điểm tiếp theo là ..." và cập nhật mỗi phút.
 *
 * VÒNG ĐỜI SERVICE (xem Log tag "TourService"):
 *   onCreate() -> onStartCommand() [mỗi lần startService/startForegroundService] -> onDestroy()
 *
 * Manifest khai báo foregroundServiceType="specialUse" nên từ Android 14 (API 34)
 * phải truyền ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE khi gọi startForeground.
 */
public class TourForegroundService extends Service {
    private static final String TAG = "TourService";
    public static final String ACTION_START = "com.nhom.foodtrip.action.TOUR_START";
    public static final String ACTION_STOP = "com.nhom.foodtrip.action.TOUR_STOP";
    private static final int NOTIFICATION_ID = 2001;
    /** Cập nhật notification mỗi 1 phút. */
    private static final long UPDATE_INTERVAL_MILLIS = 60_000L;

    /** Cờ cho Activity biết tour đang chạy (service chạy trong cùng tiến trình với app). */
    private static boolean running = false;
    private static long runningTourId = -1;

    public static boolean isRunning() {
        return running;
    }

    public static long getRunningTourId() {
        return runningTourId;
    }

    /**
     * Service chạy trên MAIN THREAD nên không được dùng vòng lặp/sleep để đếm giờ
     * (sẽ treo app). Dùng Handler.postDelayed: mỗi phút hệ thống tự gọi lại Runnable
     * trên Looper chính, không chặn luồng.
     */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            // Gọi lại notification với điểm dừng kế tiếp; hết điểm dừng thì tự dừng
            if (!refreshNotification()) {
                Log.d(TAG, "Hết điểm dừng -> stopSelf()");
                stopSelf();
                return;
            }
            handler.postDelayed(this, UPDATE_INTERVAL_MILLIS);
        }
    };

    private long tourId = -1;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "onCreate");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "onStartCommand action=" + (intent != null ? intent.getAction() : null));

        // Người dùng bấm action "Kết thúc" trên notification
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (intent != null) {
            tourId = intent.getLongExtra(Constants.EXTRA_TOUR_ID, tourId);
        }

        // PHẢI gọi startForeground trong vài giây sau startForegroundService(),
        // nếu không hệ thống ném ForegroundServiceDidNotStartInTimeException.
        Notification notification = buildNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+: bắt buộc nêu loại foreground service (khớp với Manifest)
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0);
        }

        running = true;
        runningTourId = tourId;

        // Bắt đầu vòng cập nhật mỗi phút (xóa lịch cũ phòng startService gọi nhiều lần)
        handler.removeCallbacks(ticker);
        if (nextStop() == null) {
            stopSelf(); // không còn điểm dừng nào phía trước
        } else {
            handler.postDelayed(ticker, UPDATE_INTERVAL_MILLIS);
        }
        // START_NOT_STICKY: bị hệ thống kill thì không tự khởi động lại
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        Log.d(TAG, "onDestroy");
        handler.removeCallbacks(ticker); // tránh Runnable chạy tiếp sau khi service đã hủy
        running = false;
        runningTourId = -1;
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null; // started service, không dùng bound service
    }

    // ===== Notification =====

    /** Cập nhật notification đang hiển thị. @return false nếu không còn điểm dừng kế tiếp. */
    private boolean refreshNotification() {
        if (nextStop() == null) return false;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, buildNotification());
        }
        return true;
    }

    /** Điểm dừng đầu tiên có giờ ghé chưa qua; null nếu hết. */
    @Nullable
    private TourStop nextStop() {
        List<TourStop> stops = new TourDao(this).getStops(tourId); // đã sắp theo giờ ghé
        long now = System.currentTimeMillis();
        for (TourStop s : stops) {
            if (s.getVisitTime() >= now) return s;
        }
        return null;
    }

    private Notification buildNotification() {
        TourStop next = nextStop();
        String text;
        if (next == null) {
            text = getString(R.string.tour_notif_service_no_next);
        } else {
            Restaurant r = new RestaurantDao(this).getById(next.getRestaurantId());
            String name = r != null ? r.getName() : getString(R.string.tour_unknown_restaurant);
            String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(next.getVisitTime());
            text = getString(R.string.tour_notif_service_text, name, time);
        }

        // Bấm vào notification -> mở chi tiết tour
        Intent open = new Intent(this, TourDetailActivity.class);
        open.putExtra(Constants.EXTRA_TOUR_ID, tourId);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        // Action "Kết thúc": PendingIntent gửi lệnh ACTION_STOP về chính service này
        Intent stop = new Intent(this, TourForegroundService.class);
        stop.setAction(ACTION_STOP);
        PendingIntent stopIntent = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return new NotificationCompat.Builder(this, Constants.CHANNEL_TOUR_SERVICE)
                .setSmallIcon(R.drawable.ic_nav_tour)
                .setContentTitle(getString(R.string.tour_notif_service_title))
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setOngoing(true) // thông báo cố định, không vuốt xóa được
                .setOnlyAlertOnce(true) // cập nhật mỗi phút không kêu lại
                .setContentIntent(contentIntent)
                .addAction(0, getString(R.string.tour_notif_service_action_stop), stopIntent)
                .build();
    }
}
