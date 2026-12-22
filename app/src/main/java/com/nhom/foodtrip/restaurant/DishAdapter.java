package com.nhom.foodtrip.restaurant;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.model.Dish;
import com.nhom.foodtrip.util.ImageUtils;

import java.util.List;

/**
 * (Phần B) Custom Adapter cho GridView hiển thị danh sách Món đặc sản (DestinationDetailActivity).
 * Kiến thức Android thể hiện:
 *  - Kế thừa ArrayAdapter<Dish> ghi đè getView(...) kết hợp ViewHolder pattern.
 */
public class DishAdapter extends ArrayAdapter<Dish> {

    private final LayoutInflater inflater;

    public DishAdapter(@NonNull Context context, @NonNull List<Dish> dishes) {
        super(context, R.layout.item_dest_dish, dishes);
        this.inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_dest_dish, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Dish dish = getItem(position);
        if (dish != null) {
            ImageUtils.load(getContext(), dish.getImage(), holder.ivImage);
            holder.tvName.setText(dish.getName() != null ? dish.getName() : "");

            String price = dish.getPriceHint();
            if (price != null && !price.trim().isEmpty()) {
                holder.tvPrice.setVisibility(View.VISIBLE);
                holder.tvPrice.setText(price.trim());
            } else {
                holder.tvPrice.setVisibility(View.GONE);
            }
        }

        return convertView;
    }

    static class ViewHolder {
        final ImageView ivImage;
        final TextView tvName;
        final TextView tvPrice;

        ViewHolder(View root) {
            ivImage = root.findViewById(R.id.iv_dish_image);
            tvName = root.findViewById(R.id.tv_dish_name);
            tvPrice = root.findViewById(R.id.tv_dish_price);
        }
    }
}
