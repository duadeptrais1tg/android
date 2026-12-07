package com.nhom.foodtrip.util;

import android.content.Context;

import com.nhom.foodtrip.model.User;

/**
 * (Phần A) Quản lý phiên đăng nhập.
 * KHUNG: chỉ có chữ ký hàm theo hợp đồng, phần A sẽ cài đặt.
 */
public class SessionManager {
    private static SessionManager instance;

    private SessionManager(Context context) {
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context.getApplicationContext());
        }
        return instance;
    }

    public boolean isLoggedIn() {
        return false; // TODO phần A
    }

    /** -1 nếu chưa đăng nhập. */
    public long getCurrentUserId() {
        return -1; // TODO phần A
    }

    public String getCurrentUsername() {
        return null; // TODO phần A
    }

    public boolean isAdmin() {
        return false; // TODO phần A
    }

    public void login(User user) {
        // TODO phần A
    }

    public void logout() {
        // TODO phần A
    }
}
