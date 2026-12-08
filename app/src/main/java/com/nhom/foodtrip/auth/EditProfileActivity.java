package com.nhom.foodtrip.auth;

import android.net.Uri;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.UserDao;
import com.nhom.foodtrip.model.User;
import com.nhom.foodtrip.util.ImageUtils;
import com.nhom.foodtrip.util.SessionManager;

import java.util.Objects;

/**
 * (Phần A) Sửa hồ sơ: họ tên, email, SĐT, ảnh đại diện.
 *
 * Chọn ảnh: registerForActivityResult + ActivityResultContracts.GetContent("image/*")
 *  -> hệ thống mở trình chọn file/ảnh, KHÔNG cần xin quyền đọc bộ nhớ
 *  -> nhận về Uri "content://..." (chỉ được đọc tạm thời)
 *  -> ImageUtils.copyToInternalStorage chép vào bộ nhớ riêng của app, lưu "file://..." vào CSDL.
 *
 * Ảnh mới chỉ được ghi vào CSDL khi bấm "Lưu thay đổi"; thoát mà không lưu thì
 * bản sao vừa tạo bị xóa để không để lại file rác.
 */
public class EditProfileActivity extends AppCompatActivity {
    /** Khóa lưu ảnh đang chọn khi Activity bị tạo lại (xoay màn hình). */
    private static final String STATE_CURRENT_AVATAR = "state_current_avatar";

    private TextInputLayout tilUsername, tilFullName, tilEmail, tilPhone;
    private ImageView ivAvatar;

    private UserDao userDao;
    private User user;

    /** Ảnh đang lưu trong CSDL lúc mở màn hình. */
    private String originalAvatar;
    /** Ảnh đang hiển thị (sẽ được lưu nếu bấm Lưu). null = không có ảnh. */
    private String currentAvatar;
    private boolean saved = false;

    /**
     * Launcher chọn ảnh. GetContent nhận vào kiểu MIME ("image/*"), trả về Uri (null nếu hủy).
     * Phải khai báo khi tạo Activity (biến thành viên), không khai báo trong onClick.
     */
    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            this::onImagePicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_edit_profile);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // nút Up (←)
        }

        tilUsername = findViewById(R.id.til_username);
        tilFullName = findViewById(R.id.til_full_name);
        tilEmail = findViewById(R.id.til_email);
        tilPhone = findViewById(R.id.til_phone);
        ivAvatar = findViewById(R.id.iv_avatar);
        AuthFormUtils.clearErrorOnType(tilFullName, tilEmail, tilPhone);

        userDao = new UserDao(this);
        user = userDao.getById(SessionManager.getInstance(this).getCurrentUserId());
        if (user == null) {
            SessionManager.getInstance(this).logout();
            Toast.makeText(this, R.string.auth_session_expired, Toast.LENGTH_SHORT).show();
            LogoutHelper.goToLogin(this);
            return;
        }
        originalAvatar = user.getAvatarUri();

        setText(tilUsername, user.getUsername());
        if (savedInstanceState == null) {
            // Lần đầu mở: điền dữ liệu từ CSDL.
            // (Khi xoay màn hình, các ô EditText tự khôi phục chữ đang gõ – không ghi đè.)
            setText(tilFullName, user.getFullName());
            setText(tilEmail, user.getEmail());
            setText(tilPhone, user.getPhone());
            currentAvatar = originalAvatar;
        } else {
            currentAvatar = savedInstanceState.getString(STATE_CURRENT_AVATAR);
        }
        AuthFormUtils.bindAvatar(ivAvatar, currentAvatar);

        // Bấm vào ảnh hoặc nút "Đổi ảnh" -> mở trình chọn ảnh
        findViewById(R.id.card_avatar).setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        findViewById(R.id.btn_change_avatar).setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        findViewById(R.id.btn_remove_avatar).setOnClickListener(v -> {
            discardPendingCopy();
            currentAvatar = null;
            AuthFormUtils.bindAvatar(ivAvatar, null);
        });
        findViewById(R.id.btn_save).setOnClickListener(v -> attemptSave());
    }

    /** Lưu ảnh đang chọn trước khi Activity bị hủy để tạo lại (xoay màn hình...). */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_CURRENT_AVATAR, currentAvatar);
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    @Override
    protected void onDestroy() {
        // isFinishing() = true: người dùng thật sự rời màn hình (không phải xoay màn hình).
        // Rời đi mà chưa lưu -> xóa ảnh vừa chép để không để lại file rác.
        if (isFinishing() && !saved) {
            discardPendingCopy();
        }
        super.onDestroy();
    }

    /** Callback của launcher chọn ảnh. uri == null khi người dùng bấm hủy. */
    private void onImagePicked(Uri uri) {
        if (uri == null) return;

        String copied = ImageUtils.copyToInternalStorage(this, uri);
        if (copied == null) {
            Toast.makeText(this, R.string.auth_avatar_copy_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        discardPendingCopy(); // chọn ảnh lần 2 -> bỏ bản sao của lần 1
        currentAvatar = copied;
        AuthFormUtils.bindAvatar(ivAvatar, currentAvatar);
        Snackbar.make(findViewById(android.R.id.content),
                R.string.auth_avatar_changed_hint, Snackbar.LENGTH_SHORT).show();
    }

    /** Xóa bản sao ảnh MỚI chọn (chưa lưu). Không bao giờ xóa ảnh gốc đang lưu trong CSDL. */
    private void discardPendingCopy() {
        if (currentAvatar != null && !Objects.equals(currentAvatar, originalAvatar)) {
            ImageUtils.deleteInternalImage(this, currentAvatar);
        }
    }

    private void attemptSave() {
        String fullName = AuthFormUtils.textOf(tilFullName);
        String email = AuthFormUtils.textOf(tilEmail);
        String phone = AuthFormUtils.textOf(tilPhone);

        boolean valid = true;
        if (fullName.isEmpty()) {
            tilFullName.setError(getString(R.string.auth_error_required));
            valid = false;
        }
        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.auth_error_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.auth_error_email));
            valid = false;
        }
        if (!phone.isEmpty() && !phone.matches(AuthFormUtils.PHONE_REGEX)) {
            tilPhone.setError(getString(R.string.auth_error_phone));
            valid = false;
        }
        if (!valid) return;

        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone.isEmpty() ? null : phone);
        user.setAvatarUri(currentAvatar);

        if (userDao.updateProfile(user) != 1) {
            Toast.makeText(this, R.string.auth_profile_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        // Đã đổi sang ảnh khác (hoặc xóa ảnh) -> file ảnh cũ không còn dùng, xóa đi
        if (!Objects.equals(originalAvatar, currentAvatar)) {
            ImageUtils.deleteInternalImage(this, originalAvatar);
        }
        saved = true;
        Toast.makeText(this, R.string.auth_profile_saved, Toast.LENGTH_SHORT).show();
        finish(); // quay về tab Cá nhân -> onResume nạp lại thông tin mới
    }

    private static void setText(TextInputLayout til, String text) {
        if (til.getEditText() != null) {
            til.getEditText().setText(text);
        }
    }
}
