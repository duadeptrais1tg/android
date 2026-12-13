package com.nhom.foodtrip.auth;

import android.app.Activity;
import android.content.pm.PackageManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nhom.foodtrip.R;

/**
 * (Phần A) Hộp thoại "Giới thiệu nhóm" – dùng chung cho màn Cài đặt
 * và Options Menu (⋮) của MainActivity.
 */
public final class AboutDialog {
    private AboutDialog() {
    }

    public static void show(Activity activity) {
        String version = "1.0";
        try {
            version = activity.getPackageManager()
                    .getPackageInfo(activity.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
            // không xảy ra với chính app này
        }
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.auth_about_title)
                .setIcon(R.mipmap.ic_launcher_round)
                .setMessage(activity.getString(R.string.auth_about_message, version))
                .setPositiveButton(R.string.common_ok, null)
                .show();
    }
}
