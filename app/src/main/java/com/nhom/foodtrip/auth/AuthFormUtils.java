package com.nhom.foodtrip.auth;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ImageView;

import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.util.ImageUtils;

import java.util.Locale;

/**
 * (Phần A) Hàm tiện ích dùng chung cho các form của phần A
 * (Đăng nhập, Đăng ký, Sửa hồ sơ, Đổi mật khẩu).
 */
final class AuthFormUtils {
    private AuthFormUtils() {
    }

    /** Username hợp lệ: 4–20 ký tự gồm a-z, 0-9, dấu gạch dưới. */
    static final String USERNAME_REGEX = "^[a-z0-9_]{4,20}$";
    static final int MIN_PASSWORD_LENGTH = 6;
    /** SĐT Việt Nam: 10 chữ số, bắt đầu bằng 0. */
    static final String PHONE_REGEX = "^0\\d{9}$";

    /**
     * Hiển thị ảnh đại diện (dùng chung cho tab Cá nhân và màn Sửa hồ sơ):
     * có ảnh -> cắt vừa khung; chưa có -> icon người mặc định, có lề xung quanh.
     */
    static void bindAvatar(ImageView iv, String avatarUri) {
        if (avatarUri == null || avatarUri.isEmpty()) {
            int pad = Math.round(16 * iv.getResources().getDisplayMetrics().density); // 16dp -> px
            iv.setPadding(pad, pad, pad, pad);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            com.bumptech.glide.Glide.with(iv).clear(iv); // hủy lệnh tải ảnh cũ (nếu có)
            iv.setImageResource(R.drawable.ic_nav_profile);
        } else {
            iv.setPadding(0, 0, 0, 0);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            ImageUtils.load(iv.getContext(), avatarUri, iv);
        }
    }

    /** Lấy chữ trong ô nhập (đã cắt khoảng trắng 2 đầu), không bao giờ trả về null. */
    static String textOf(TextInputLayout til) {
        if (til.getEditText() == null || til.getEditText().getText() == null) return "";
        return til.getEditText().getText().toString().trim();
    }

    /**
     * Mật khẩu: KHÔNG trim, vì khoảng trắng cũng là một phần của mật khẩu.
     */
    static String rawTextOf(TextInputLayout til) {
        if (til.getEditText() == null || til.getEditText().getText() == null) return "";
        return til.getEditText().getText().toString();
    }

    /**
     * Chuẩn hóa username về chữ thường: "NguyenVanA" và "nguyenvana" được coi là một
     * (vì ràng buộc UNIQUE của SQLite phân biệt hoa/thường).
     */
    static String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    /** Tự xóa thông báo lỗi khi người dùng bắt đầu gõ lại vào ô đó. */
    static void clearErrorOnType(TextInputLayout... fields) {
        for (TextInputLayout til : fields) {
            if (til.getEditText() == null) continue;
            til.getEditText().addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    til.setError(null);
                }

                @Override
                public void afterTextChanged(Editable s) {
                }
            });
        }
    }
}
