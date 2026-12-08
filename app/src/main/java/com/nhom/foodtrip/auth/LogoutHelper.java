package com.nhom.foodtrip.auth;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.util.SessionManager;

/**
 * (Phần A) Đăng xuất – dùng chung cho tab Cá nhân và Options Menu của MainActivity.
 */
public final class LogoutHelper {
    private LogoutHelper() {
    }

    /** Hiện AlertDialog xác nhận; bấm "Đăng xuất" mới thực sự đăng xuất. */
    public static void confirmLogout(Activity activity) {
        // MaterialAlertDialogBuilder: AlertDialog theo phong cách Material 3
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.auth_logout_title)
                .setMessage(R.string.auth_logout_message)
                .setIcon(R.drawable.ic_auth_logout)
                .setNegativeButton(R.string.common_cancel, null) // null = chỉ đóng hộp thoại
                .setPositiveButton(R.string.auth_logout_confirm, (dialog, which) -> logoutNow(activity))
                .show();
    }

    /**
     * Xóa phiên rồi về màn Đăng nhập.
     * FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK: XÓA SẠCH back stack cũ
     * (MainActivity, các màn hình đang mở...) -> bấm Back ở màn Đăng nhập sẽ thoát app,
     * không thể quay lại các màn hình của người vừa đăng xuất.
     */
    public static void logoutNow(Activity activity) {
        SessionManager.getInstance(activity).logout();
        Toast.makeText(activity, R.string.auth_logout_done, Toast.LENGTH_SHORT).show();
        goToLogin(activity);
    }

    /** Về màn Đăng nhập và xóa back stack (dùng cả khi phiên không còn hợp lệ). */
    static void goToLogin(Activity activity) {
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
    }
}
