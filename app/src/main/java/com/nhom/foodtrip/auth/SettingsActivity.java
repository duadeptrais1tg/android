package com.nhom.foodtrip.auth;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.DatabaseHelper;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.SessionManager;

import java.io.File;

/**
 * (Phần A) Cài đặt.
 *
 * Các cài đặt lưu trong SharedPreferences "foodtrip_settings" (Constants.PREFS_SETTINGS):
 *  - KEY_NIGHT_MODE      : chế độ sáng/tối – FoodTripApp đọc lại mỗi lần mở app.
 *  - PREF_NOTIFY_ENABLED : bật/tắt nhắc lịch trình – phần C đọc trước khi hiện thông báo.
 */
public class SettingsActivity extends AppCompatActivity {

    private SharedPreferences prefs;
    private MaterialSwitch switchDarkMode;
    private MaterialSwitch switchNotify;

    /**
     * Android 13+ (API 33): muốn hiện thông báo phải được người dùng CHO PHÉP lúc chạy.
     * RequestPermission mở hộp thoại hệ thống, trả về true/false.
     */
    private final ActivityResultLauncher<String> notifyPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    saveNotifyEnabled(true);
                } else {
                    // Bị từ chối -> gạt công tắc về tắt (không kích hoạt listener) + báo lý do
                    // "this." vì notifyListener khai báo phía dưới (lambda chỉ chạy khi đã khởi tạo xong)
                    setCheckedSilently(switchNotify, false, this.notifyListener);
                    saveNotifyEnabled(false);
                    Snackbar.make(findViewById(R.id.settings_root),
                            R.string.auth_settings_notify_denied, Snackbar.LENGTH_LONG).show();
                }
            });

    /** Gạt công tắc chế độ tối. */
    private final CompoundButton.OnCheckedChangeListener darkModeListener = (button, isChecked) -> {
        int mode = isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        prefs.edit().putInt(Constants.KEY_NIGHT_MODE, mode).apply();
        // Đổi theme toàn app: hệ thống TẠO LẠI các Activity đang mở với theme mới
        AppCompatDelegate.setDefaultNightMode(mode);
    };

    /** Gạt công tắc nhắc lịch trình. */
    private final CompoundButton.OnCheckedChangeListener notifyListener = (button, isChecked) -> {
        if (isChecked && needsNotificationPermission()) {
            notifyPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            saveNotifyEnabled(isChecked);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_settings);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // nút Up (←)
        }

        prefs = getSharedPreferences(Constants.PREFS_SETTINGS, MODE_PRIVATE);
        switchDarkMode = findViewById(R.id.switch_dark_mode);
        switchNotify = findViewById(R.id.switch_notify);

        // Trạng thái ban đầu – đặt TRƯỚC khi gắn listener để không kích hoạt nhầm
        switchDarkMode.setChecked(isNightModeActive());
        switchNotify.setChecked(prefs.getBoolean(Constants.PREF_NOTIFY_ENABLED, true)
                && !needsNotificationPermission());
        switchDarkMode.setOnCheckedChangeListener(darkModeListener);
        switchNotify.setOnCheckedChangeListener(notifyListener);

        // Bấm cả dòng cũng gạt được công tắc (vùng bấm lớn, dễ dùng)
        findViewById(R.id.row_dark_mode).setOnClickListener(v -> switchDarkMode.toggle());
        findViewById(R.id.row_notify).setOnClickListener(v -> switchNotify.toggle());

        setupRow(R.id.row_about, R.drawable.ic_auth_info, R.string.auth_settings_about,
                v -> showAboutDialog());
        setupRow(R.id.row_reset, R.drawable.ic_auth_restore, R.string.auth_settings_reset,
                v -> confirmReset());
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    // ======================= Chế độ tối =======================

    /** Giao diện hiện tại có đang ở chế độ tối không (kể cả khi đang "theo hệ thống"). */
    private boolean isNightModeActive() {
        int uiMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    // ======================= Thông báo =======================

    /** true nếu máy Android 13+ và app CHƯA được cấp quyền hiện thông báo. */
    private boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
    }

    private void saveNotifyEnabled(boolean enabled) {
        prefs.edit().putBoolean(Constants.PREF_NOTIFY_ENABLED, enabled).apply();
    }

    /** Đổi trạng thái công tắc bằng code mà KHÔNG gọi listener (tránh vòng lặp xin quyền). */
    private static void setCheckedSilently(MaterialSwitch sw, boolean checked,
                                           CompoundButton.OnCheckedChangeListener listener) {
        sw.setOnCheckedChangeListener(null);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(listener);
    }

    // ======================= Giới thiệu nhóm =======================

    private void showAboutDialog() {
        String version = "1.0";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
            // không xảy ra với chính app này
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.auth_about_title)
                .setIcon(R.mipmap.ic_launcher_round)
                .setMessage(getString(R.string.auth_about_message, version))
                .setPositiveButton(R.string.common_ok, null)
                .show();
    }

    // ======================= Xóa dữ liệu & đặt lại =======================

    /** Thao tác nguy hiểm, không hoàn tác được -> BẮT BUỘC hỏi lại bằng AlertDialog. */
    private void confirmReset() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.auth_reset_title)
                .setMessage(R.string.auth_reset_message)
                .setIcon(R.drawable.ic_auth_restore)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.auth_reset_confirm, (dialog, which) -> resetAllData())
                .show();
    }

    /**
     * Đưa app về trạng thái như mới cài:
     *  1. Đóng kết nối rồi XÓA file CSDL -> lần truy cập sau SQLiteOpenHelper thấy chưa có
     *     CSDL nên tự gọi onCreate: tạo lại bảng + nạp dữ liệu mẫu (SeedData).
     *  2. Xóa ảnh người dùng đã chọn (thư mục files/images do ImageUtils tạo).
     *  3. Xóa cài đặt + phiên đăng nhập trong SharedPreferences.
     *  4. Về màn Đăng nhập, xóa sạch back stack.
     */
    private void resetAllData() {
        DatabaseHelper.getInstance(this).close();
        deleteDatabase(DatabaseHelper.DATABASE_NAME);

        deleteRecursively(new File(getFilesDir(), "images"));

        prefs.edit().clear().apply();
        SessionManager.getInstance(this).clearAll();

        Toast.makeText(this, R.string.auth_reset_done, Toast.LENGTH_SHORT).show();
        LogoutHelper.goToLogin(this);
        // Về lại chế độ "theo hệ thống" (làm SAU khi đã điều hướng, tránh tạo lại màn này vô ích)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
    }

    private static void deleteRecursively(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    // ======================= Tiện ích =======================

    private void setupRow(int rowId, @DrawableRes int icon, @StringRes int title,
                          View.OnClickListener listener) {
        View row = findViewById(rowId);
        ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.row_title)).setText(title);
        row.setOnClickListener(listener);
    }
}
