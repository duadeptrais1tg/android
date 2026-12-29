package com.nhom.foodtrip.tour;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;

import com.nhom.foodtrip.db.TourDao;
import com.nhom.foodtrip.model.TourStop;
import com.nhom.foodtrip.util.Constants;

import java.util.List;

/**
 * (Phần C) Đặt/hủy báo thức nhắc giờ ghé quán bằng AlarmManager.
 *
 * - Nhắc TRƯỚC giờ ghé 15 phút.
 * - Dùng setAndAllowWhileIdle(): báo thức "không chính xác tuyệt đối" nhưng vẫn đánh thức máy
 *   khi Doze, và KHÔNG cần quyền SCHEDULE_EXACT_ALARM.
 * - PendingIntent dùng FLAG_IMMUTABLE (bắt buộc từ Android 12) và gửi tới TourReminderReceiver.
 */
public final class TourAlarmHelper {
    private static final String TAG = "TourAlarmHelper";
    /** Nhắc trước giờ ghé 15 phút. */
    public static final long REMIND_BEFORE_MILLIS = 15L * 60 * 1000;

    private TourAlarmHelper() {
    }

    /** Tạo PendingIntent cho 1 điểm dừng. Mỗi điểm dừng phải có PendingIntent KHÁC NHAU. */
    private static PendingIntent buildPendingIntent(Context context, long stopId) {
        Intent intent = new Intent(context, TourReminderReceiver.class);
        intent.setAction(TourReminderReceiver.ACTION_REMIND);
        // Data khác nhau cho mỗi điểm dừng -> Intent.filterEquals() phân biệt được các báo thức,
        // nhờ đó cancel() hủy đúng báo thức cần hủy.
        intent.setData(Uri.parse("foodtrip://tour_stop/" + stopId));
        intent.putExtra(Constants.EXTRA_TOUR_STOP_ID, stopId);
        return PendingIntent.getBroadcast(context, (int) stopId, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /**
     * Đặt báo thức cho điểm dừng.
     * @return true nếu đã đặt, false nếu giờ nhắc đã qua (không đặt).
     */
    public static boolean schedule(Context context, TourStop stop) {
        long triggerAt = stop.getVisitTime() - REMIND_BEFORE_MILLIS;
        if (triggerAt <= System.currentTimeMillis()) {
            Log.d(TAG, "Bỏ qua, giờ nhắc đã qua. stopId=" + stop.getId());
            return false;
        }
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt,
                buildPendingIntent(context, stop.getId()));
        Log.d(TAG, "Đã đặt nhắc stopId=" + stop.getId() + " lúc " + triggerAt);
        return true;
    }

    /** Hủy báo thức của 1 điểm dừng (khi xóa điểm dừng / xóa tour). */
    public static void cancel(Context context, long stopId) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = buildPendingIntent(context, stopId);
        am.cancel(pi);
        pi.cancel();
        Log.d(TAG, "Đã hủy nhắc stopId=" + stopId);
    }

    /**
     * Đặt lại toàn bộ báo thức còn hạn. Gọi từ BootReceiver vì AlarmManager bị XÓA SẠCH
     * mỗi khi máy khởi động lại.
     */
    public static int rescheduleAll(Context context) {
        List<TourStop> stops = new TourDao(context).getUpcomingStops(System.currentTimeMillis());
        int count = 0;
        for (TourStop stop : stops) {
            if (schedule(context, stop)) count++;
        }
        return count;
    }
}
