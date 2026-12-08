package com.nhom.foodtrip.auth;

import android.os.Bundle;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.UserDao;
import com.nhom.foodtrip.model.User;
import com.nhom.foodtrip.util.PasswordUtils;
import com.nhom.foodtrip.util.SessionManager;

/**
 * (Phần A) Đổi mật khẩu.
 * Quy trình: kiểm tra 3 ô -> xác minh mật khẩu hiện tại bằng PasswordUtils.verify
 * -> băm mật khẩu mới -> UserDao.updatePassword (câu lệnh UPDATE của SQLite).
 */
public class ChangePasswordActivity extends AppCompatActivity {

    private TextInputLayout tilOld, tilNew, tilConfirm;
    private UserDao userDao;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_change_password);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // nút Up (←)
        }

        userDao = new UserDao(this);
        userId = SessionManager.getInstance(this).getCurrentUserId();

        tilOld = findViewById(R.id.til_old_password);
        tilNew = findViewById(R.id.til_new_password);
        tilConfirm = findViewById(R.id.til_confirm_password);
        AuthFormUtils.clearErrorOnType(tilOld, tilNew, tilConfirm);

        findViewById(R.id.btn_change_password).setOnClickListener(v -> attemptChange());
        if (tilConfirm.getEditText() != null) {
            tilConfirm.getEditText().setOnEditorActionListener((tv, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    attemptChange();
                    return true;
                }
                return false;
            });
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private void attemptChange() {
        String oldPw = AuthFormUtils.rawTextOf(tilOld);
        String newPw = AuthFormUtils.rawTextOf(tilNew);
        String confirm = AuthFormUtils.rawTextOf(tilConfirm);

        // 1. Kiểm tra định dạng các ô (hiện mọi lỗi cùng lúc)
        boolean valid = true;
        if (oldPw.isEmpty()) {
            tilOld.setError(getString(R.string.auth_error_required));
            valid = false;
        }
        if (newPw.isEmpty()) {
            tilNew.setError(getString(R.string.auth_error_required));
            valid = false;
        } else if (newPw.length() < AuthFormUtils.MIN_PASSWORD_LENGTH) {
            tilNew.setError(getString(R.string.auth_error_password_short));
            valid = false;
        } else if (newPw.equals(oldPw)) {
            tilNew.setError(getString(R.string.auth_error_password_same));
            valid = false;
        }
        if (confirm.isEmpty()) {
            tilConfirm.setError(getString(R.string.auth_error_required));
            valid = false;
        } else if (!confirm.equals(newPw)) {
            tilConfirm.setError(getString(R.string.auth_error_password_mismatch));
            valid = false;
        }
        if (!valid) return;

        // 2. Mật khẩu hiện tại phải đúng (so với hash lưu trong SQLite)
        User user = userDao.getById(userId);
        if (user == null) {
            SessionManager.getInstance(this).logout();
            Toast.makeText(this, R.string.auth_session_expired, Toast.LENGTH_SHORT).show();
            LogoutHelper.goToLogin(this);
            return;
        }
        if (!PasswordUtils.verify(oldPw, user.getPasswordHash())) {
            tilOld.setError(getString(R.string.auth_error_old_password_wrong));
            return;
        }

        // 3. Lưu hash của mật khẩu mới (salt mới)
        int rows = userDao.updatePassword(userId, PasswordUtils.hash(newPw));
        if (rows == 1) {
            Toast.makeText(this, R.string.auth_change_password_success, Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, R.string.auth_change_password_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
