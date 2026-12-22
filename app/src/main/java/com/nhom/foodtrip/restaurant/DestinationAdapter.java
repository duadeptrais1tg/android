package com.nhom.foodtrip.restaurant;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.DishDao;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.model.Destination;
import com.nhom.foodtrip.util.ImageUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * (Phần B) Custom Adapter cho ListView hiển thị danh sách Điểm đến (DestinationFragment).
 * Kiến thức Android thể hiện:
 *  - Kế thừa BaseAdapter (cài đặt đủ 4 phương thức getCount, getItem, getItemId, getView).
 *  - Áp dụng mẫu thiết kế ViewHolder kết hợp tái sử dụng convertView để tối ưu hiệu năng cuộn ListView
 *    (hạn chế gọi LayoutInflater.inflate và findViewById lặp lại).
 */
public class DestinationAdapter extends BaseAdapter {

    private final Context context;
    private final LayoutInflater inflater;
    private final DishDao dishDao;
    private final RestaurantDao restaurantDao;

    private final List<Destination> items = new ArrayList<>();
    private final Map<Long, Integer> dishCountMap = new HashMap<>();
    private final Map<Long, Integer> restCountMap = new HashMap<>();

    public DestinationAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.dishDao = new DishDao(context);
        this.restaurantDao = new RestaurantDao(context);
    }

    /** Cập nhật danh sách điểm đến kèm số lượng đặc sản & quán ăn của từng nơi. */
    public void submitList(List<Destination> destinations) {
        items.clear();
        dishCountMap.clear();
        restCountMap.clear();

        if (destinations != null) {
            items.addAll(destinations);
            for (Destination d : destinations) {
                long id = d.getId();
                dishCountMap.put(id, dishDao.getByDestination(id).size());
                restCountMap.put(id, restaurantDao.getByDestination(id).size());
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Destination getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return items.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        // Tái sử dụng convertView nếu đã được tạo trước đó
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_dest_list, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Destination dest = getItem(position);
        long destId = dest.getId();

        ImageUtils.load(context, dest.getImage(), holder.ivImage);
        holder.tvName.setText(dest.getName());
        holder.tvProvince.setText(dest.getProvince() != null ? dest.getProvince() : "");
        holder.tvDescription.setText(dest.getDescription() != null ? dest.getDescription() : "");

        Integer dishCountObj = dishCountMap.get(destId);
        Integer restCountObj = restCountMap.get(destId);
        int dishCount = dishCountObj != null ? dishCountObj : 0;
        int restCount = restCountObj != null ? restCountObj : 0;
        holder.tvStats.setText(context.getString(
                R.string.rest_dest_stats_format, dishCount, restCount));

        return convertView;
    }

    /** ViewHolder giữ tham chiếu các View con của 1 dòng trong ListView. */
    static class ViewHolder {
        final ImageView ivImage;
        final TextView tvName;
        final TextView tvStats;
        final TextView tvProvince;
        final TextView tvDescription;

        ViewHolder(View root) {
            ivImage = root.findViewById(R.id.iv_dest_image);
            tvName = root.findViewById(R.id.tv_dest_name);
            tvStats = root.findViewById(R.id.tv_dest_stats);
            tvProvince = root.findViewById(R.id.tv_dest_province);
            tvDescription = root.findViewById(R.id.tv_dest_description);
        }
    }
}
