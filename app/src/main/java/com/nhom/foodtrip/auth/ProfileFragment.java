package com.nhom.foodtrip.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.db.UserDao;
import com.nhom.foodtrip.model.User;
import com.nhom.foodtrip.review.MyReviewsActivity;
import com.nhom.foodtrip.util.ImageUtils;
import com.nhom.foodtrip.util.SessionManager;

/**
 * (Phần A) Tab "Cá nhân" trong MainActivity.
 *
 * Dữ liệu được nạp lại trong onResume (và khi tab được hiện lại – onHiddenChanged),
 * nên sau khi sửa hồ sơ / viết đánh giá rồi quay về, thông tin luôn mới nhất.
 */
public class ProfileFragment extends Fragment {

    private ImageView ivAvatar;
    private TextView tvFullName;
    private TextView tvUsername;
    private TextView tvReviewCount;
    private Chip chipRole;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_auth_profile, container, false);
    }

    /** Ánh xạ view + gắn sự kiện. Gọi ngay sau onCreateView. */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ivAvatar = view.findViewById(R.id.iv_avatar);
        tvFullName = view.findViewById(R.id.tv_full_name);
        tvUsername = view.findViewById(R.id.tv_username);
        tvReviewCount = view.findViewById(R.id.tv_review_count);
        chipRole = view.findViewById(R.id.chip_role);

        // Mỗi dòng menu: Intent TƯỜNG MINH mở đúng Activity
        setupRow(view, R.id.row_edit_profile, R.drawable.ic_auth_edit, R.string.auth_menu_edit_profile,
                v -> startActivity(new Intent(requireContext(), EditProfileActivity.class)));
        setupRow(view, R.id.row_change_password, R.drawable.ic_auth_lock, R.string.auth_menu_change_password,
                v -> startActivity(new Intent(requireContext(), ChangePasswordActivity.class)));
        setupRow(view, R.id.row_favorites, R.drawable.ic_auth_favorite, R.string.auth_menu_favorites,
                v -> startActivity(new Intent(requireContext(), FavoritesActivity.class)));
        // Màn hình của phần C
        setupRow(view, R.id.row_my_reviews, R.drawable.ic_auth_review, R.string.auth_menu_my_reviews,
                v -> startActivity(new Intent(requireContext(), MyReviewsActivity.class)));
        setupRow(view, R.id.row_settings, R.drawable.ic_auth_settings, R.string.auth_menu_settings,
                v -> startActivity(new Intent(requireContext(), SettingsActivity.class)));
        setupRow(view, R.id.row_logout, R.drawable.ic_auth_logout, R.string.auth_menu_logout,
                v -> LogoutHelper.confirmLogout(requireActivity()));
        // Dòng Đăng xuất không cần mũi tên ">"
        view.findViewById(R.id.row_logout).findViewById(R.id.row_chevron).setVisibility(View.GONE);
    }

    /** Fragment trở lại tiền cảnh (vd vừa đóng màn Sửa hồ sơ) -> nạp lại dữ liệu. */
    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            loadProfile();
        }
    }

    /**
     * MainActivity chuyển tab bằng show/hide nên Fragment KHÔNG đi qua onResume khi
     * người dùng bấm lại tab Cá nhân -> bắt sự kiện hiện/ẩn để nạp lại dữ liệu.
     */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && isResumed()) {
            loadProfile();
        }
    }

    private void loadProfile() {
        SessionManager session = SessionManager.getInstance(requireContext());
        long userId = session.getCurrentUserId();
        User user = new UserDao(requireContext()).getById(userId);

        // Phiên trỏ tới user không còn trong CSDL (vd vừa xóa dữ liệu) -> bắt đăng nhập lại
        if (user == null) {
            session.logout();
            Toast.makeText(requireContext(), R.string.auth_session_expired, Toast.LENGTH_SHORT).show();
            LogoutHelper.goToLogin(requireActivity());
            return;
        }

        tvFullName.setText(user.getDisplayName());
        tvUsername.setText(getString(R.string.auth_username_display, user.getUsername()));
        chipRole.setVisibility(user.isAdmin() ? View.VISIBLE : View.GONE);

        // Số đánh giá: gọi hàm HỢP ĐỒNG của phần C, không đọc thẳng bảng reviews
        int reviewCount = new ReviewDao(requireContext()).getByUser(userId).size();
        tvReviewCount.setText(getResources().getQuantityString(
                R.plurals.auth_review_count, reviewCount, reviewCount));

        showAvatar(user.getAvatarUri());
    }

    /** Có ảnh -> hiển thị ảnh (cắt vừa khung tròn); chưa có -> icon người mặc định. */
    private void showAvatar(String avatarUri) {
        if (avatarUri == null || avatarUri.isEmpty()) {
            int pad = (int) (16 * getResources().getDisplayMetrics().density);
            ivAvatar.setPadding(pad, pad, pad, pad);
            ivAvatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ivAvatar.setImageResource(R.drawable.ic_nav_profile);
        } else {
            ivAvatar.setPadding(0, 0, 0, 0);
            ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
            ImageUtils.load(requireContext(), avatarUri, ivAvatar);
        }
    }

    /** Gán icon, chữ và sự kiện click cho 1 dòng menu (layout item_auth_menu_row). */
    private void setupRow(View root, int rowId, @DrawableRes int icon, @StringRes int title,
                          View.OnClickListener listener) {
        View row = root.findViewById(rowId);
        ((ImageView) row.findViewById(R.id.row_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.row_title)).setText(title);
        row.setOnClickListener(listener);
    }
}
