package com.nhom.foodtrip.restaurant;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.FavoriteDao;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.util.ImageUtils;
import com.nhom.foodtrip.util.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * (Phần B) Adapter cho RecyclerView hiển thị danh sách quán ăn.
 * - Hỗ trợ 2 chế độ hiển thị: DANH SÁCH (VIEW_TYPE_LIST) và LƯỚI 2 cột (VIEW_TYPE_GRID).
 * - Tái sử dụng ở cả HomeFragment và DestinationDetailActivity.
 * - Giao tiếp với phần A (SessionManager, FavoriteDao) và phần C (ReviewDao) đúng hợp đồng.
 */
public class RestaurantAdapter extends RecyclerView.Adapter<RestaurantAdapter.RestaurantViewHolder> {

    public static final int VIEW_TYPE_LIST = 0;
    public static final int VIEW_TYPE_GRID = 1;

    private final Context context;
    private final List<Restaurant> items = new ArrayList<>();
    private final FavoriteDao favoriteDao;
    private final ReviewDao reviewDao;
    private final SessionManager sessionManager;

    // Bộ nhớ đệm điểm đánh giá & lượt review theo restaurantId để cuộn mượt
    private final Map<Long, Double> avgRatingCache = new HashMap<>();
    private final Map<Long, Integer> reviewCountCache = new HashMap<>();

    private boolean isGridMode = false;

    public RestaurantAdapter(Context context) {
        this.context = context;
        this.favoriteDao = new FavoriteDao(context);
        this.reviewDao = new ReviewDao(context);
        this.sessionManager = SessionManager.getInstance(context);
    }

    /**
     * Cập nhật danh sách quán ăn và nạp lại điểm trung bình / số lượng review mới nhất.
     */
    public void submitList(List<Restaurant> restaurants) {
        items.clear();
        avgRatingCache.clear();
        reviewCountCache.clear();

        if (restaurants != null) {
            items.addAll(restaurants);
            for (Restaurant r : restaurants) {
                long id = r.getId();
                avgRatingCache.put(id, reviewDao.getAverageRating(id));
                reviewCountCache.put(id, reviewDao.countByRestaurant(id));
            }
        }
        notifyDataSetChanged();
    }

    /**
     * Đổi chế độ hiển thị giữa List (1 cột) và Grid (2 cột).
     */
    public void setGridMode(boolean gridMode) {
        if (this.isGridMode != gridMode) {
            this.isGridMode = gridMode;
            notifyDataSetChanged();
        }
    }

    public boolean isGridMode() {
        return isGridMode;
    }

    @Override
    public int getItemViewType(int position) {
        return isGridMode ? VIEW_TYPE_GRID : VIEW_TYPE_LIST;
    }

    @NonNull
    @Override
    public RestaurantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutRes = (viewType == VIEW_TYPE_GRID)
                ? R.layout.item_rest_grid
                : R.layout.item_rest_list;
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        return new RestaurantViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RestaurantViewHolder holder, int position) {
        Restaurant r = items.get(position);
        long restId = r.getId();

        // 1. Tải ảnh (hỗ trợ cả tên drawable mẫu lẫn file://, content:// do admin chọn)
        ImageUtils.load(context, r.getImage(), holder.ivImage);

        // 2. Tên quán, khu vực • loại món, khoảng giá
        holder.tvName.setText(r.getName());

        String area = r.getArea() != null ? r.getArea() : "";
        String category = r.getCategory() != null ? r.getCategory() : "";
        if (!area.isEmpty() && !category.isEmpty()) {
            holder.tvAreaCategory.setText(
                    context.getString(R.string.rest_area_category_format, area, category));
        } else {
            holder.tvAreaCategory.setText(!area.isEmpty() ? area : category);
        }

        String price = r.getPriceRange();
        if (price != null && !price.trim().isEmpty()) {
            holder.tvPrice.setVisibility(View.VISIBLE);
            holder.tvPrice.setText(price);
        } else {
            holder.tvPrice.setVisibility(View.GONE);
        }

        // 3. Điểm sao trung bình & số lượng đánh giá (gọi qua ReviewDao của phần C)
        Double avgObj = avgRatingCache.get(restId);
        Integer countObj = reviewCountCache.get(restId);
        double avg = avgObj != null ? avgObj : 0.0;
        int count = countObj != null ? countObj : 0;
        holder.tvRating.setText(String.format(Locale.getDefault(),
                context.getString(R.string.rest_rating_format), avg, count));

        // 4. Trạng thái yêu thích (gọi qua SessionManager + FavoriteDao của phần A)
        boolean isLoggedIn = sessionManager.isLoggedIn();
        long userId = sessionManager.getCurrentUserId();
        boolean isFav = isLoggedIn && userId > 0 && favoriteDao.isFavorite(userId, restId);
        holder.btnFavorite.setImageResource(
                isFav ? R.drawable.ic_rest_heart_filled : R.drawable.ic_rest_heart_outline);

        holder.btnFavorite.setOnClickListener(v -> {
            if (!sessionManager.isLoggedIn() || sessionManager.getCurrentUserId() <= 0) {
                Toast.makeText(context, R.string.rest_fav_login_required, Toast.LENGTH_SHORT).show();
                return;
            }
            boolean newFavState = favoriteDao.toggleFavorite(
                    sessionManager.getCurrentUserId(), restId);
            holder.btnFavorite.setImageResource(
                    newFavState ? R.drawable.ic_rest_heart_filled : R.drawable.ic_rest_heart_outline);
            Toast.makeText(context,
                    newFavState ? R.string.rest_fav_added : R.string.rest_fav_removed,
                    Toast.LENGTH_SHORT).show();
        });

        // 5. Bấm vào thẻ quán -> mở trang chi tiết quán (đúng hàm hợp đồng RestaurantDetailActivity.start)
        holder.itemView.setOnClickListener(v -> RestaurantDetailActivity.start(context, restId));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /**
     * ViewHolder ánh xạ các thành phần giao diện dùng chung cho cả item_rest_list và item_rest_grid.
     */
    public static class RestaurantViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivImage;
        final TextView tvName;
        final TextView tvAreaCategory;
        final TextView tvPrice;
        final TextView tvRating;
        final ImageButton btnFavorite;

        RestaurantViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.iv_rest_image);
            tvName = itemView.findViewById(R.id.tv_rest_name);
            tvAreaCategory = itemView.findViewById(R.id.tv_rest_area_category);
            tvPrice = itemView.findViewById(R.id.tv_rest_price);
            tvRating = itemView.findViewById(R.id.tv_rest_rating);
            btnFavorite = itemView.findViewById(R.id.btn_rest_favorite);
        }
    }
}
