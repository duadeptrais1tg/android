package com.nhom.foodtrip.auth;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.util.ImageUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần A) Adapter RIÊNG cho màn Quán yêu thích (không dùng chung RestaurantAdapter của B
 * để 2 phần không phụ thuộc nhau khi sửa giao diện).
 *
 * RecyclerView hoạt động theo mô hình:
 *  - Adapter giữ danh sách dữ liệu (items).
 *  - onCreateViewHolder: inflate layout cho 1 dòng (chỉ tạo vài cái, đủ lấp màn hình).
 *  - onBindViewHolder: đổ dữ liệu vào dòng – được gọi lại khi cuộn để TÁI SỬ DỤNG view cũ.
 */
public class FavoriteAdapter extends RecyclerView.Adapter<FavoriteAdapter.ViewHolder> {

    /** Callback báo cho Activity khi người dùng bấm vào 1 quán. */
    public interface OnItemClickListener {
        void onItemClick(Restaurant restaurant);
    }

    private final List<Restaurant> items = new ArrayList<>();
    private final ReviewDao reviewDao;
    private final OnItemClickListener listener;

    public FavoriteAdapter(ReviewDao reviewDao, OnItemClickListener listener) {
        this.reviewDao = reviewDao;
        this.listener = listener;
    }

    /**
     * Thay toàn bộ danh sách (khi nạp lại từ CSDL trong onResume).
     * Dùng notifyDataSetChanged vì CẢ danh sách có thể đã đổi (thêm/bớt/sửa ở màn khác);
     * danh sách yêu thích rất ngắn nên chi phí vẽ lại không đáng kể.
     * Các thay đổi từng dòng (vuốt xóa / hoàn tác) thì dùng notifyItemRemoved/Inserted.
     */
    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<Restaurant> data) {
        items.clear();
        items.addAll(data);
        notifyDataSetChanged();
    }

    /** Gỡ 1 dòng (khi vuốt) – notifyItemRemoved tạo hiệu ứng trượt mất. */
    public Restaurant removeAt(int position) {
        Restaurant removed = items.remove(position);
        notifyItemRemoved(position);
        return removed;
    }

    /** Chèn lại 1 dòng vào đúng vị trí cũ (khi bấm Hoàn tác). */
    public void insertAt(int position, Restaurant restaurant) {
        int pos = Math.min(position, items.size());
        items.add(pos, restaurant);
        notifyItemInserted(pos);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_auth_favorite, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        Restaurant r = items.get(position);
        h.tvName.setText(r.getName());
        h.tvMeta.setText(h.itemView.getContext().getString(R.string.auth_favorite_meta,
                nonEmpty(r.getCategory()), nonEmpty(r.getArea())));
        h.tvAddress.setText(r.getAddress());
        ImageUtils.load(h.itemView.getContext(), r.getImage(), h.ivImage);

        // Điểm trung bình + số đánh giá: gọi hàm HỢP ĐỒNG của phần C
        int count = reviewDao.countByRestaurant(r.getId());
        if (count == 0) {
            h.tvRating.setText(R.string.auth_favorite_no_rating);
        } else {
            h.tvRating.setText(h.itemView.getContext().getString(R.string.auth_favorite_rating,
                    reviewDao.getAverageRating(r.getId()), count));
        }

        h.itemView.setOnClickListener(v -> listener.onItemClick(r));
    }

    private static String nonEmpty(String s) {
        return (s == null || s.trim().isEmpty()) ? "—" : s;
    }

    /** Giữ tham chiếu các view của 1 dòng -> không phải findViewById lại mỗi lần bind. */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivImage;
        final TextView tvName, tvMeta, tvAddress, tvRating;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.iv_image);
            tvName = itemView.findViewById(R.id.tv_name);
            tvMeta = itemView.findViewById(R.id.tv_meta);
            tvAddress = itemView.findViewById(R.id.tv_address);
            tvRating = itemView.findViewById(R.id.tv_rating);
        }
    }
}
