package com.nhom.foodtrip.review;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Review;
import com.nhom.foodtrip.restaurant.RestaurantDetailActivity;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.SessionManager;

import java.util.List;

/** (Phần C) Đánh giá của tôi (A mở từ trang Cá nhân). Bấm 1 dòng -> mở chi tiết quán của B. */
public class MyReviewsActivity extends AppCompatActivity {
    private ReviewDao reviewDao;
    private ReviewAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rvReviews;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review_my);

        // Toolbar có nút Up (←): setDisplayHomeAsUpEnabled + xử lý android.R.id.home
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.review_title_my_reviews);
        }

        reviewDao = new ReviewDao(this);
        userId = SessionManager.getInstance(this).getCurrentUserId();
        tvEmpty = findViewById(R.id.tv_empty);
        rvReviews = findViewById(R.id.rv_my_reviews);

        adapter = new ReviewAdapter(this, true, userId, new ReviewAdapter.Listener() {
            @Override
            public void onItemClick(Review review) {
                // Gọi chức năng của B qua hàm hợp đồng
                RestaurantDetailActivity.start(MyReviewsActivity.this, review.getRestaurantId());
            }

            @Override
            public void onEdit(Review review) {
                Intent intent = new Intent(MyReviewsActivity.this, WriteReviewActivity.class);
                intent.putExtra(Constants.EXTRA_RESTAURANT_ID, review.getRestaurantId());
                intent.putExtra(Constants.EXTRA_REVIEW_ID, review.getId());
                startActivity(intent);
            }

            @Override
            public void onDelete(Review review) {
                new MaterialAlertDialogBuilder(MyReviewsActivity.this)
                        .setTitle(R.string.review_delete_title)
                        .setMessage(R.string.review_delete_message)
                        .setNegativeButton(R.string.common_cancel, null)
                        .setPositiveButton(R.string.common_delete, (d, w) -> {
                            reviewDao.delete(review.getId());
                            Toast.makeText(MyReviewsActivity.this, R.string.review_deleted,
                                    Toast.LENGTH_SHORT).show();
                            load();
                        })
                        .show();
            }
        });
        rvReviews.setLayoutManager(new LinearLayoutManager(this));
        rvReviews.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        load(); // nạp lại sau khi sửa/xóa ở màn hình khác
    }

    private void load() {
        List<Review> reviews = userId > 0 ? reviewDao.getByUser(userId) : new java.util.ArrayList<>();
        adapter.setItems(reviews);
        tvEmpty.setVisibility(reviews.isEmpty() ? View.VISIBLE : View.GONE);
        rvReviews.setVisibility(reviews.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
