package com.nhom.foodtrip.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.UserDao;
import com.nhom.foodtrip.model.User;
import com.nhom.foodtrip.util.PasswordUtils;

/**
 * (Phần A) Màn hình đăng ký.
 * Được mở từ LoginActivity bằng registerForActivityResult.
 * Đăng ký xong: setResult(RESULT_OK, intent chứa username) rồi finish()
 * -> LoginActivity nhận được và tự điền username.
 */
public class RegisterActivity extends AppCompatActivity {
    /** Khóa extra trả username về cho LoginActivity. */
    public static final String EXTRA_USERNAME = "extra_registered_username";

    private TextInputLayout tilFullName, tilUsername, tilEmail, tilPhone, tilPassword, tilConfirm;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_register);

        // Toolbar làm ActionBar + bật nút Up (←)
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        userDao = new UserDao(this);

        tilFullName = findViewById(R.id.til_full_name);
        tilUsername = findViewById(R.id.til_username);
        tilEmail = findViewById(R.id.til_email);
        tilPhone = findViewById(R.id.til_phone);
        tilPassword = findViewById(R.id.til_password);
        tilConfirm = findViewById(R.id.til_confirm);

        AuthFormUtils.clearErrorOnType(tilFullName, tilUsername, tilEmail, tilPhone, tilPassword, tilConfirm);

        findViewById(R.id.btn_register).setOnClickListener(v -> attemptRegister());
        if (tilConfirm.getEditText() != null) {
            tilConfirm.getEditText().setOnEditorActionListener((tv, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    attemptRegister();
                    return true;
                }
                return false;
            });
        }
    }

    /** Bấm nút Up (←) trên toolbar: quay lại màn trước (không trả kết quả = RESULT_CANCELED). */
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private void attemptRegister() {
        String fullName = AuthFormUtils.textOf(tilFullName);
        String username = AuthFormUtils.normalizeUsername(AuthFormUtils.textOf(tilUsername));
        String email = AuthFormUtils.textOf(tilEmail);
        String phone = AuthFormUtils.textOf(tilPhone);
        String password = AuthFormUtils.rawTextOf(tilPassword);
        String confirm = AuthFormUtils.rawTextOf(tilConfirm);

        // Kiểm tra TẤT CẢ các ô để hiện mọi lỗi cùng lúc (không dừng ở lỗi đầu tiên)
        boolean valid = true;

        if (fullName.isEmpty()) {
            tilFullName.setError(getString(R.string.auth_error_required));
            valid = false;
        }

        if (username.isEmpty()) {
            tilUsername.setError(getString(R.string.auth_error_required));
            valid = false;
        } else if (!username.matches(AuthFormUtils.USERNAME_REGEX)) {
            tilUsername.setError(getString(R.string.auth_error_username_format));
            valid = false;
        } else if (userDao.isUsernameTaken(username)) {
            tilUsername.setError(getString(R.string.auth_error_username_taken));
            valid = false;
        }

        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.auth_error_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            // Patterns.EMAIL_ADDRESS: biểu thức chính quy kiểm tra email có sẵn trong Android
            tilEmail.setError(getString(R.string.auth_error_email));
            valid = false;
        }

        // SĐT không bắt buộc, nhưng nếu nhập thì phải đúng định dạng
        if (!phone.isEmpty() && !phone.matches(AuthFormUtils.PHONE_REGEX)) {
            tilPhone.setError(getString(R.string.auth_error_phone));
            valid = false;
        }

        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.auth_error_required));
            valid = false;
        } else if (password.length() < AuthFormUtils.MIN_PASSWORD_LENGTH) {
            tilPassword.setError(getString(R.string.auth_error_password_short));
            valid = false;
        }

        if (confirm.isEmpty()) {
            tilConfirm.setError(getString(R.string.auth_error_required));
            valid = false;
        } else if (!confirm.equals(password)) {
            tilConfirm.setError(getString(R.string.auth_error_password_mismatch));
            valid = false;
        }

        if (!valid) return;

        // Tạo user mới – mật khẩu được BĂM trước khi lưu
        User user = new User();
        user.setFullName(fullName);
        user.setUsername(username);
        user.setEmail(email);
        user.setPhone(phone.isEmpty() ? null : phone);
        user.setPasswordHash(PasswordUtils.hash(password));
        user.setRole(User.ROLE_USER); // người tự đăng ký luôn là user thường

        long newId = userDao.insert(user);
        if (newId == -1) {
            Toast.makeText(this, R.string.auth_register_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        // Trả username về cho LoginActivity rồi đóng màn hình này
        Intent result = new Intent();
        result.putExtra(EXTRA_USERNAME, username);
        setResult(RESULT_OK, result);
        finish();
    }
}
