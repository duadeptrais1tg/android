package com.nhom.foodtrip.tour;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import androidx.annotation.Nullable;

/**
 * (Phần C) Foreground service khi đang đi tour. KHUNG.
 * Lưu ý: Manifest khai báo foregroundServiceType="specialUse" ->
 * khi gọi startForeground() trên API 34+ phải truyền ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE.
 */
public class TourForegroundService extends Service {
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        stopSelf(); // TODO phần C
        return START_NOT_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
