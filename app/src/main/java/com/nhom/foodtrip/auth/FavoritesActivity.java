package com.nhom.foodtrip.auth;

import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.FavoriteDao;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.restaurant.RestaurantDetailActivity;
import com.nhom.foodtrip.util.SessionManager;

import java.util.List;

/**
 * (Phần A) Danh sách quán yêu thích.
 *
 * Lấy dữ liệu đúng HỢP ĐỒNG, không đọc thẳng bảng của người khác:
 *   FavoriteDao.getFavoriteRestaurantIds (A)  ->  RestaurantDao.getByIds (B)
 *
 * Vuốt sang trái 1 quán (ItemTouchHelper) -> bỏ yêu thích + Snackbar "Hoàn tác".
 */
public class FavoritesActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private RecyclerView rvFavorites;
    private View emptyView;
    private FavoriteAdapter adapter;

    private FavoriteDao favoriteDao;
    private RestaurantDao restaurantDao;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_favorites);

        toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // nút Up (←)
        }

        SessionManager session = SessionManager.getInstance(this);
        if (!session.isLoggedIn()) {
            Toast.makeText(this, R.string.auth_session_expired, Toast.LENGTH_SHORT).show();
            LogoutHelper.goToLogin(this);
            return;
        }
        userId = session.getCurrentUserId();
        favoriteDao = new FavoriteDao(this);
        restaurantDao = new RestaurantDao(this);

        rvFavorites = findViewById(R.id.rv_favorites);
        emptyView = findViewById(R.id.empty_view);

        // Bấm 1 quán -> mở trang chi tiết của phần B (hàm HỢP ĐỒNG)
        adapter = new FavoriteAdapter(new ReviewDao(this),
                restaurant -> RestaurantDetailActivity.start(this, restaurant.getId()));
        rvFavorites.setLayoutManager(new LinearLayoutManager(this));
        rvFavorites.setAdapter(adapter);

        // Gắn chức năng vuốt vào RecyclerView
        new ItemTouchHelper(new SwipeToRemoveCallback()).attachToRecyclerView(rvFavorites);
    }

    /**
     * Nạp lại mỗi lần quay về màn hình này
     * (vd vào chi tiết quán, bấm ♥ bỏ thích rồi Back -> danh sách phải cập nhật).
     */
    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            loadFavorites();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private void loadFavorites() {
        List<Long> ids = favoriteDao.getFavoriteRestaurantIds(userId); // mới thích nhất lên đầu
        List<Restaurant> restaurants = restaurantDao.getByIds(ids);
        adapter.submit(restaurants);
        updateEmptyState();
    }

    /** Danh sách rỗng -> hiện khối "Chưa có quán yêu thích", ẩn RecyclerView. */
    private void updateEmptyState() {
        boolean empty = adapter.getItemCount() == 0;
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvFavorites.setVisibility(empty ? View.GONE : View.VISIBLE);
        toolbar.setSubtitle(empty ? null : getString(R.string.auth_favorites_swipe_hint));
    }

    /** Bỏ yêu thích quán ở vị trí position, kèm Snackbar cho phép Hoàn tác. */
    private void removeWithUndo(int position) {
        Restaurant removed = adapter.removeAt(position);
        // Nhớ thời điểm đã thích để Hoàn tác thì quán về đúng chỗ cũ trong danh sách
        long likedAt = favoriteDao.getCreatedAt(userId, removed.getId());
        favoriteDao.remove(userId, removed.getId());
        updateEmptyState();

        Snackbar.make(findViewById(R.id.favorites_root),
                        getString(R.string.auth_favorite_removed, removed.getName()),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.auth_undo, v -> {
                    favoriteDao.add(userId, removed.getId(),
                            likedAt > 0 ? likedAt : System.currentTimeMillis());
                    adapter.insertAt(position, removed);
                    rvFavorites.scrollToPosition(position);
                    updateEmptyState();
                })
                .show();
    }

    /**
     * ItemTouchHelper.SimpleCallback(dragDirs = 0, swipeDirs = LEFT):
     * không cho kéo-thả, chỉ cho vuốt sang TRÁI.
     */
    private class SwipeToRemoveCallback extends ItemTouchHelper.SimpleCallback {
        private final ColorDrawable background;
        private final Drawable icon;
        private final int iconMargin;

        SwipeToRemoveCallback() {
            super(0, ItemTouchHelper.LEFT);
            // Nền màu "lỗi" của theme (đỏ) + icon thùng rác hiện ra phía sau khi vuốt
            background = new ColorDrawable(MaterialColors.getColor(rvFavorites,
                    androidx.appcompat.R.attr.colorError));
            icon = ContextCompat.getDrawable(FavoritesActivity.this, R.drawable.ic_auth_delete);
            iconMargin = Math.round(24 * getResources().getDisplayMetrics().density);
        }

        @Override
        public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                              @NonNull RecyclerView.ViewHolder target) {
            return false; // không hỗ trợ kéo-thả
        }

        /** Vuốt xong (đủ xa) -> gọi hàm bỏ yêu thích. */
        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            int position = viewHolder.getBindingAdapterPosition();
            if (position != RecyclerView.NO_POSITION) {
                removeWithUndo(position);
            }
        }

        /** Vẽ nền đỏ + icon thùng rác ở phần trống phía sau thẻ đang bị vuốt. */
        @Override
        public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                                @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                int actionState, boolean isCurrentlyActive) {
            View item = vh.itemView;
            if (dX < 0) {
                background.setBounds(item.getRight() + (int) dX, item.getTop(),
                        item.getRight(), item.getBottom());
                background.draw(c);

                if (icon != null) {
                    int size = icon.getIntrinsicHeight();
                    int top = item.getTop() + (item.getHeight() - size) / 2;
                    int right = item.getRight() - iconMargin;
                    icon.setBounds(right - size, top, right, top + size);
                    icon.draw(c);
                }
            }
            super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
        }
    }
}
