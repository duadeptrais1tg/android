package com.nhom.foodtrip.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.nhom.foodtrip.model.User;

/**
 * (Phần A) Quản lý phiên đăng nhập bằng SharedPreferences.
 *
 * SharedPreferences = file XML nhỏ dạng key-value trong bộ nhớ riêng của app,
 * vẫn còn sau khi tắt app -> phù hợp lưu "ai đang đăng nhập".
 * Chỉ lưu id, username, role – KHÔNG lưu mật khẩu.
 *
 * Singleton: cả app dùng chung 1 thể hiện (getInstance) – B, C gọi qua đây.
 */
public class SessionManager {
    private static final String PREFS_NAME = "foodtrip_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_ROLE = "role";
    /** Người dùng có tick "Ghi nhớ đăng nhập" hay không. */
    private static final String KEY_REMEMBER = "remember_me";
    /** Username lần đăng nhập gần nhất – để điền sẵn ở màn Đăng nhập. */
    private static final String KEY_LAST_USERNAME = "last_username";

    private static SessionManager instance;
    private final SharedPreferences prefs;

    private SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Dùng ApplicationContext để không giữ tham chiếu Activity (tránh rò rỉ bộ nhớ). */
    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context.getApplicationContext());
        }
        return instance;
    }

    public boolean isLoggedIn() {
        return getCurrentUserId() > 0;
    }

    /** -1 nếu chưa đăng nhập. */
    public long getCurrentUserId() {
        return prefs.getLong(KEY_USER_ID, -1);
    }

    public String getCurrentUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    /** Phân quyền: true nếu người đang đăng nhập có role 'admin'. */
    public boolean isAdmin() {
        return isLoggedIn() && User.ROLE_ADMIN.equals(prefs.getString(KEY_ROLE, null));
    }

    /** Lưu phiên đăng nhập (mặc định có ghi nhớ). */
    public void login(User user) {
        login(user, true);
    }

    /**
     * Lưu phiên đăng nhập.
     * @param remember false = lần mở app sau (qua Splash) sẽ phải đăng nhập lại.
     */
    public void login(User user, boolean remember) {
        // apply(): ghi bất đồng bộ, không chặn luồng giao diện (commit() thì ghi đồng bộ)
        prefs.edit()
                .putLong(KEY_USER_ID, user.getId())
                .putString(KEY_USERNAME, user.getUsername())
                .putString(KEY_ROLE, user.getRole())
                .putBoolean(KEY_REMEMBER, remember)
                .putString(KEY_LAST_USERNAME, remember ? user.getUsername() : null)
                .apply();
    }

    public boolean isRememberMe() {
        return prefs.getBoolean(KEY_REMEMBER, false);
    }

    /** Username để điền sẵn ở màn Đăng nhập (null nếu lần trước không ghi nhớ). */
    public String getLastUsername() {
        return prefs.getString(KEY_LAST_USERNAME, null);
    }

    /** Xóa SẠCH mọi thứ đã lưu (dùng khi "Xóa dữ liệu & đặt lại" trong Cài đặt). */
    public void clearAll() {
        prefs.edit().clear().apply();
    }

    /** Xóa phiên, nhưng giữ lại lựa chọn "ghi nhớ" và username gần nhất. */
    public void logout() {
        prefs.edit()
                .remove(KEY_USER_ID)
                .remove(KEY_USERNAME)
                .remove(KEY_ROLE)
                .apply();
    }
}
