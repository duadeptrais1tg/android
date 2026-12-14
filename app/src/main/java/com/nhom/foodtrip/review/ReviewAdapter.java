package com.nhom.foodtrip.review;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.imageview.ShapeableImageView;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.UserDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.model.Review;
import com.nhom.foodtrip.model.User;
import com.nhom.foodtrip.util.ImageUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * (Phần C) Adapter RecyclerView cho danh sách đánh giá.
 * Dùng chung 2 nơi:
 *  - ReviewListFragment: mỗi dòng hiện NGƯỜI VIẾT (avatar + tên).
 *  - MyReviewsActivity:  mỗi dòng hiện QUÁN được đánh giá (ảnh + tên quán).
 * RecyclerView chỉ tạo vài ViewHolder rồi TÁI SỬ DỤNG khi cuộn: onCreateViewHolder (tạo view),
 * onBindViewHolder (đổ dữ liệu vào view).
 */
public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ReviewHolder> {

    /** Callback trả sự kiện về Activity/Fragment (Adapter không tự xử lý nghiệp vụ). */
    public interface Listener {
        void onItemClick(Review review);

        void onEdit(Review review);

        void onDelete(Review review);
    }

    private final Context context;
    private final boolean showRestaurant;
    private final long currentUserId;
    private final Listener listener;
    private final UserDao userDao;
    private final RestaurantDao restaurantDao;
    private final List<Review> items = new ArrayList<>();
    // Cache để không truy vấn lại DB cho cùng 1 người/quán mỗi lần bind
    private final Map<Long, User> userCache = new HashMap<>();
    private final Map<Long, Restaurant> restaurantCache = new HashMap<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    public ReviewAdapter(Context context, boolean showRestaurant, long currentUserId, Listener listener) {
        this.context = context;
        this.showRestaurant = showRestaurant;
        this.currentUserId = currentUserId;
        this.listener = listener;
        this.userDao = new UserDao(context);
        this.restaurantDao = new RestaurantDao(context);
    }

    /** Thay toàn bộ dữ liệu rồi vẽ lại. */
    public void setItems(List<Review> newItems) {
        items.clear();
        items.addAll(newItems);
        userCache.clear();
        restaurantCache.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReviewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_review, parent, false);
        return new ReviewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewHolder h, int position) {
        Review r = items.get(position);

        if (showRestaurant) {
            Restaurant restaurant = getRestaurant(r.getRestaurantId());
            h.tvTitle.setText(restaurant != null ? restaurant.getName()
                    : context.getString(R.string.review_unknown_restaurant));
            ImageUtils.load(context, restaurant != null ? restaurant.getImage() : null, h.ivAvatar);
        } else {
            User user = getUser(r.getUserId());
            h.tvTitle.setText(user != null ? user.getDisplayName()
                    : context.getString(R.string.review_anonymous));
            ImageUtils.load(context, user != null ? user.getAvatarUri() : null, h.ivAvatar);
        }

        h.ratingBar.setRating(r.getRating());
        h.tvDate.setText(dateFormat.format(new Date(r.getCreatedAt())));
        h.tvComment.setText(r.getComment());

        // Ảnh đính kèm (nếu có)
        if (r.getImage() != null && !r.getImage().trim().isEmpty()) {
            h.ivPhoto.setVisibility(View.VISIBLE);
            ImageUtils.load(context, r.getImage(), h.ivPhoto);
        } else {
            h.ivPhoto.setVisibility(View.GONE);
        }

        // Nút ⋮ chỉ hiện với review CỦA CHÍNH NGƯỜI DÙNG hiện tại
        boolean isMine = currentUserId > 0 && r.getUserId() == currentUserId;
        h.btnMore.setVisibility(isMine ? View.VISIBLE : View.GONE);
        h.btnMore.setOnClickListener(v -> showPopup(v, r));

        h.itemView.setOnClickListener(v -> listener.onItemClick(r));
    }

    /** PopupMenu: menu nhỏ nổi ngay cạnh nút ⋮. */
    private void showPopup(View anchor, Review review) {
        PopupMenu popup = new PopupMenu(context, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_review_item, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_review_edit) {
                listener.onEdit(review);
                return true;
            } else if (id == R.id.action_review_delete) {
                listener.onDelete(review);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private User getUser(long userId) {
        if (!userCache.containsKey(userId)) {
            userCache.put(userId, userDao.getById(userId)); // phần A cung cấp
        }
        return userCache.get(userId);
    }

    private Restaurant getRestaurant(long restaurantId) {
        if (!restaurantCache.containsKey(restaurantId)) {
            restaurantCache.put(restaurantId, restaurantDao.getById(restaurantId)); // phần B cung cấp
        }
        return restaurantCache.get(restaurantId);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** ViewHolder giữ sẵn tham chiếu view để không findViewById lặp lại. */
    static class ReviewHolder extends RecyclerView.ViewHolder {
        final ShapeableImageView ivAvatar;
        final ShapeableImageView ivPhoto;
        final TextView tvTitle;
        final TextView tvDate;
        final TextView tvComment;
        final RatingBar ratingBar;
        final ImageButton btnMore;

        ReviewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.iv_avatar);
            ivPhoto = itemView.findViewById(R.id.iv_photo);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvDate = itemView.findViewById(R.id.tv_date);
            tvComment = itemView.findViewById(R.id.tv_comment);
            ratingBar = itemView.findViewById(R.id.rating_bar);
            btnMore = itemView.findViewById(R.id.btn_more);
        }
    }
}
