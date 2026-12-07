package com.nhom.foodtrip.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.nhom.foodtrip.MainActivity;

/** (Phần A) Màn hình khởi động. KHUNG: chuyển thẳng vào MainActivity. */
public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        MainActivity.start(this);
        finish();
    }
}
