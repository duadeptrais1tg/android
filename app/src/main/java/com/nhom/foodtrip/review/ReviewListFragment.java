package com.nhom.foodtrip.review;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Review;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.SessionManager;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần C) Danh sách đánh giá của 1 quán (B nhúng vào trang chi tiết quán).
 *
 * KIẾN THỨC FRAGMENT:
 *  - Tham số truyền qua Bundle: newInstance() đặt setArguments(), onCreate() đọc getArguments().
 *    Không dùng constructor có tham số vì Android tạo lại Fragment bằng constructor rỗng
 *    (xoay màn hình...) và Bundle arguments được hệ thống giữ lại.
 *  - Vòng đời: onCreate -> onCreateView (tạo view) -> onViewCreated (gắn adapter, listener)
 *    -> onResume (nạp lại dữ liệu mỗi khi quay lại, vd sau khi viết review xong)
 *    -> onDestroyView (bỏ tham chiếu view để tránh rò rỉ bộ nhớ).
 */
public class ReviewListFragment extends Fragment {
    private static final String TAG = "ReviewListFragment";

    /** HỢP ĐỒNG: tạo fragment cho quán restaurantId. */
    public static ReviewListFragment newInstance(long restaurantId) {
        ReviewListFragment f = new ReviewListFragment();
        Bundle args = new Bundle();
        args.putLong(Constants.EXTRA_RESTAURANT_ID, restaurantId);
        f.setArguments(args);
        return f;
    }

    private long restaurantId;
    private ReviewDao reviewDao;
    private ReviewAdapter adapter;
    private int filterStar = 0; // 0 = tất cả, 1..5 = chỉ mức sao đó

    private TextView tvAvg;
    private TextView tvTotal;
    private RatingBar ratingAvg;
    private TextView tvEmpty;
    private RecyclerView rvReviews;
    private final LinearProgressIndicator[] bars = new LinearProgressIndicator[6];
    private final TextView[] barCounts = new TextView[6];

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Đọc tham số đã đặt trong newInstance()
        Bundle args = getArguments();
        restaurantId = args != null ? args.getLong(Constants.EXTRA_RESTAURANT_ID, -1) : -1;
        Log.d(TAG, "onCreate restaurantId=" + restaurantId);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_review_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        reviewDao = new ReviewDao(requireContext());

        tvAvg = view.findViewById(R.id.tv_avg);
        tvTotal = view.findViewById(R.id.tv_total);
        ratingAvg = view.findViewById(R.id.rating_avg);
        tvEmpty = view.findViewById(R.id.tv_empty);
        rvReviews = view.findViewById(R.id.rv_reviews);

        int[] barIds = {0, R.id.bar_star_1, R.id.bar_star_2, R.id.bar_star_3, R.id.bar_star_4, R.id.bar_star_5};
        int[] countIds = {0, R.id.tv_star_count_1, R.id.tv_star_count_2, R.id.tv_star_count_3,
                R.id.tv_star_count_4, R.id.tv_star_count_5};
        for (int s = 1; s <= 5; s++) {
            bars[s] = view.findViewById(barIds[s]);
            barCounts[s] = view.findViewById(countIds[s]);
        }

        adapter = new ReviewAdapter(requireContext(), false,
                SessionManager.getInstance(requireContext()).getCurrentUserId(),
                new ReviewAdapter.Listener() {
                    @Override
                    public void onItemClick(Review review) {
                        // Đang ở trang chi tiết quán rồi nên không làm gì thêm
                    }

                    @Override
                    public void onEdit(Review review) {
                        openWriteScreen(review.getId());
                    }

                    @Override
                    public void onDelete(Review review) {
                        confirmDelete(review);
                    }
                });
        rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReviews.setAdapter(adapter);

        // Lọc theo số sao: ChipGroup chọn 1 chip (singleSelection)
        ChipGroup chipGroup = view.findViewById(R.id.chip_group_filter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_star_5) filterStar = 5;
            else if (id == R.id.chip_star_4) filterStar = 4;
            else if (id == R.id.chip_star_3) filterStar = 3;
            else if (id == R.id.chip_star_2) filterStar = 2;
            else if (id == R.id.chip_star_1) filterStar = 1;
            else filterStar = 0;
            loadReviews();
        });

        view.findViewById(R.id.btn_write_review).setOnClickListener(v -> {
            if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
                Toast.makeText(requireContext(), R.string.review_login_required, Toast.LENGTH_SHORT).show();
                return;
            }
            openWriteScreen(-1);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        // Tự nạp lại mỗi khi quay về (sau khi viết/sửa/xóa review ở màn hình khác)
        loadReviews();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // View sắp bị hủy: bỏ adapter để RecyclerView không giữ tham chiếu Fragment
        if (rvReviews != null) rvReviews.setAdapter(null);
        adapter = null;
    }

    /** Đọc DB, cập nhật phần tổng quan + danh sách theo bộ lọc hiện tại. */
    private void loadReviews() {
        if (adapter == null || restaurantId < 0) return;

        // ---- Tổng quan: AVG / COUNT / GROUP BY trong ReviewDao ----
        double avg = reviewDao.getAverageRating(restaurantId);
        int total = reviewDao.countByRestaurant(restaurantId);
        int[] counts = reviewDao.getStarCounts(restaurantId);

        tvAvg.setText(getString(R.string.review_avg_format, avg));
        ratingAvg.setRating((float) avg);
        tvTotal.setText(getString(R.string.review_count_format, total));
        for (int s = 1; s <= 5; s++) {
            int percent = total > 0 ? Math.round(counts[s] * 100f / total) : 0;
            bars[s].setProgress(percent);
            barCounts[s].setText(String.valueOf(counts[s]));
        }

        // ---- Danh sách theo bộ lọc ----
        List<Review> all = reviewDao.getByRestaurant(restaurantId);
        List<Review> shown = new ArrayList<>();
        for (Review r : all) {
            if (filterStar == 0 || ReviewDao.starBucket(r.getRating()) == filterStar) {
                shown.add(r);
            }
        }
        adapter.setItems(shown);

        // Trạng thái rỗng
        tvEmpty.setText(total == 0 ? R.string.review_empty : R.string.review_empty_filtered);
        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        rvReviews.setVisibility(shown.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** reviewId < 0: viết mới (Activity tự chuyển sang sửa nếu user đã review quán này). */
    private void openWriteScreen(long reviewId) {
        Intent intent = new Intent(requireContext(), WriteReviewActivity.class);
        intent.putExtra(Constants.EXTRA_RESTAURANT_ID, restaurantId);
        if (reviewId >= 0) {
            intent.putExtra(Constants.EXTRA_REVIEW_ID, reviewId);
        }
        startActivity(intent); // onResume sẽ nạp lại danh sách khi quay về
    }

    /** AlertDialog xác nhận trước khi xóa. */
    private void confirmDelete(Review review) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.review_delete_title)
                .setMessage(R.string.review_delete_message)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_delete, (d, w) -> {
                    reviewDao.delete(review.getId());
                    Toast.makeText(requireContext(), R.string.review_deleted, Toast.LENGTH_SHORT).show();
                    loadReviews();
                })
                .show();
    }
}
