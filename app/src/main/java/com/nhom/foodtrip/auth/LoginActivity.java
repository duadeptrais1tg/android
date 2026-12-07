package com.nhom.foodtrip.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.MainActivity;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.UserDao;
import com.nhom.foodtrip.model.User;
import com.nhom.foodtrip.util.PasswordUtils;
import com.nhom.foodtrip.util.SessionManager;

/**
 * (Phần A) Màn hình đăng nhập.
 *
 * Kiến thức thể hiện:
 *  - VÒNG ĐỜI ACTIVITY: mọi callback đều ghi Log.d với tag "LoginLifecycle".
 *    Xem trong Logcat (lọc tag LoginLifecycle) khi mở app, xoay màn hình, bấm Home, mở Đăng ký...
 *  - registerForActivityResult: mở RegisterActivity và NHẬN LẠI username vừa đăng ký.
 *  - SharedPreferences (qua SessionManager): lưu phiên + "Ghi nhớ đăng nhập".
 *  - SQLite (UserDao) + PasswordUtils: kiểm tra tài khoản.
 */
public class LoginActivity extends AppCompatActivity {
    private static final String TAG = "LoginLifecycle";

    private TextInputLayout tilUsername;
    private TextInputLayout tilPassword;
    private CheckBox cbRemember;

    private UserDao userDao;
    private SessionManager session;

    /**
     * Đăng ký "launcher" nhận kết quả từ RegisterActivity.
     * PHẢI khai báo khi Activity đang được tạo (làm biến thành viên như dưới đây),
     * không được gọi registerForActivityResult bên trong onClick.
     * Thay thế cho startActivityForResult + onActivityResult (đã deprecated).
     */
    private final ActivityResultLauncher<Intent> registerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String newUsername = result.getData().getStringExtra(RegisterActivity.EXTRA_USERNAME);
                    // TỰ ĐIỀN username vừa tạo, chuyển con trỏ sang ô mật khẩu
                    if (tilUsername.getEditText() != null) {
                        tilUsername.getEditText().setText(newUsername);
                    }
                    if (tilPassword.getEditText() != null) {
                        tilPassword.getEditText().setText("");
                        tilPassword.getEditText().requestFocus();
                    }
                    Toast.makeText(this, R.string.auth_register_success, Toast.LENGTH_SHORT).show();
                }
            });

    // ======================= VÒNG ĐỜI =======================

    /** Activity được TẠO: dựng giao diện, ánh xạ view, gắn sự kiện. Chỉ chạy 1 lần/lần tạo. */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "onCreate (savedInstanceState " + (savedInstanceState == null ? "= null" : "!= null – tạo lại sau xoay màn hình") + ")");
        setContentView(R.layout.activity_auth_login);

        userDao = new UserDao(this);
        session = SessionManager.getInstance(this);

        tilUsername = findViewById(R.id.til_username);
        tilPassword = findViewById(R.id.til_password);
        cbRemember = findViewById(R.id.cb_remember);
        Button btnLogin = findViewById(R.id.btn_login);

        // Khôi phục lựa chọn "Ghi nhớ" và username lần trước từ SharedPreferences
        cbRemember.setChecked(session.isRememberMe());
        String lastUsername = session.getLastUsername();
        if (savedInstanceState == null && lastUsername != null && tilUsername.getEditText() != null) {
            tilUsername.getEditText().setText(lastUsername);
        }

        AuthFormUtils.clearErrorOnType(tilUsername, tilPassword);

        btnLogin.setOnClickListener(v -> attemptLogin());

        // Bấm "Done" trên bàn phím ở ô mật khẩu = bấm nút Đăng nhập
        if (tilPassword.getEditText() != null) {
            tilPassword.getEditText().setOnEditorActionListener((tv, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    attemptLogin();
                    return true;
                }
                return false;
            });
        }

        // Intent tường minh mở màn Đăng ký, chờ kết quả trả về
        findViewById(R.id.tv_go_register).setOnClickListener(v ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class)));
    }

    /** Activity sắp HIỆN ra (nhìn thấy nhưng chưa tương tác được). */
    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
    }

    /** Activity ở TIỀN CẢNH, người dùng tương tác được. */
    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
    }

    /** Mất tiêu điểm (vd có Activity khác đè lên). Nên dừng việc tốn tài nguyên ở đây. */
    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause");
    }

    /** Không còn nhìn thấy (bấm Home, mở màn Đăng ký che toàn bộ...). */
    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    /** Quay lại từ trạng thái onStop (vd từ màn Đăng ký bấm Back về). */
    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, "onRestart");
    }

    /** Bị HỦY: do gọi finish() (đăng nhập xong) hoặc hệ thống tạo lại (xoay màn hình). */
    @Override
    protected void onDestroy() {
        Log.d(TAG, "onDestroy (isFinishing = " + isFinishing() + ")");
        super.onDestroy();
    }

    // ======================= XỬ LÝ ĐĂNG NHẬP =======================

    private void attemptLogin() {
        String username = AuthFormUtils.normalizeUsername(AuthFormUtils.textOf(tilUsername));
        String password = AuthFormUtils.rawTextOf(tilPassword);

        // 1. Kiểm tra rỗng -> hiện lỗi ngay dưới ô nhập
        boolean valid = true;
        if (username.isEmpty()) {
            tilUsername.setError(getString(R.string.auth_error_required));
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.auth_error_required));
            valid = false;
        }
        if (!valid) return;

        // 2. Tìm user trong SQLite rồi so mật khẩu đã băm.
        //    Báo lỗi chung "sai tên hoặc mật khẩu" – không tiết lộ username có tồn tại hay không.
        User user = userDao.getByUsername(username);
        if (user == null || !PasswordUtils.verify(password, user.getPasswordHash())) {
            tilPassword.setError(getString(R.string.auth_login_failed));
            return;
        }

        // 3. Thành công: lưu phiên vào SharedPreferences
        session.login(user, cbRemember.isChecked());
        Toast.makeText(this, getString(R.string.auth_welcome, user.getDisplayName()),
                Toast.LENGTH_SHORT).show();

        // 4. Vào màn hình chính và đóng màn Đăng nhập (Back sẽ không quay lại đây)
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
