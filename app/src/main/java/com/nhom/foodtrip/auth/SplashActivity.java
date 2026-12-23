package com.nhom.foodtrip.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.nhom.foodtrip.MainActivity;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.util.SessionManager;

/**
 * (Phần A) Màn hình khởi động – Activity LAUNCHER (khai báo trong Manifest).
 * Sau ~1 giây: đã đăng nhập -> MainActivity, chưa -> LoginActivity.
 * Gọi finish() để Splash bị xóa khỏi back stack: bấm Back ở màn sau sẽ thoát app
 * chứ không quay lại Splash.
 */
public class SplashActivity extends AppCompatActivity {
    private static final long SPLASH_DELAY_MS = 1000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable goNext = this::navigateNext;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_splash);
        // Hẹn giờ chạy goNext sau 1 giây trên luồng giao diện
        handler.postDelayed(goNext, SPLASH_DELAY_MS);
    }

    private void navigateNext() {
        SessionManager session = SessionManager.getInstance(this);

        // Lần trước đăng nhập mà KHÔNG tick "Ghi nhớ" -> mở app lại phải đăng nhập lại
        if (session.isLoggedIn() && !session.isRememberMe()) {
            session.logout();
        }

        // Intent TƯỜNG MINH: chỉ rõ class Activity đích
        Class<?> target = session.isLoggedIn() ? MainActivity.class : LoginActivity.class;
        startActivity(new Intent(this, target));
        finish();
    }

    @Override
    protected void onDestroy() {
        // Người dùng thoát trong lúc chờ -> hủy hẹn giờ, tránh mở màn hình khi app đã đóng
        handler.removeCallbacks(goNext);
        super.onDestroy();
    }
}
