package com.nhom.foodtrip.tour;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * (Phần C) Đặt lại các báo thức nhắc lịch trình sau khi máy khởi động lại.
 *
 * SO SÁNH 2 CÁCH ĐĂNG KÝ BROADCAST RECEIVER:
 *  - ĐĂNG KÝ TĨNH (BootReceiver, khai báo bằng thẻ <receiver> trong AndroidManifest):
 *      + Hệ thống đánh thức app để nhận broadcast kể cả khi app chưa chạy.
 *      + Dùng cho sự kiện cần xử lý "ngoài vòng đời UI": BOOT_COMPLETED, báo thức.
 *      + Từ Android 8 nhiều broadcast ngầm bị cấm khai báo tĩnh, nhưng BOOT_COMPLETED vẫn được phép.
 *  - ĐĂNG KÝ ĐỘNG (NetworkChangeReceiver của phần A, registerReceiver trong MainActivity):
 *      + Chỉ nhận khi Activity đang sống (onStart đăng ký, onStop hủy).
 *      + Bắt buộc với CONNECTIVITY_ACTION từ Android 7 vì không còn gửi cho receiver tĩnh.
 *      + Phải nhớ unregisterReceiver để tránh rò rỉ bộ nhớ.
 *
 * LƯU Ý: Manifest chung chưa khai báo receiver này -> xem NOTES_feature-review-tour.md.
 */
public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // AlarmManager mất hết báo thức khi tắt máy -> đặt lại những báo thức còn hạn
            int count = TourAlarmHelper.rescheduleAll(context);
            Log.d(TAG, "Khởi động xong, đã đặt lại " + count + " báo thức nhắc lịch trình");
        }
    }
}
