package com.nhom.foodtrip.restaurant;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.DestinationDao;
import com.nhom.foodtrip.db.DishDao;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.model.Destination;
import com.nhom.foodtrip.model.Dish;
import com.nhom.foodtrip.model.Restaurant;

import java.util.List;
import java.util.Locale;

/**
 * (Phần B) Tab Trang chủ.
 * Trạng thái Đợt 1: Gọi thử 3 DAO để kích hoạt tạo SQLite + nạp SeedData,
 * đồng thời hiển thị thống kê dữ liệu mẫu ngay trên màn hình để kiểm tra nghiệm thu Đợt 1.
 */
public class HomeFragment extends Fragment {
    private static final String TAG = "FoodTrip_DB";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_placeholder, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        DestinationDao destinationDao = new DestinationDao(requireContext());
        RestaurantDao restaurantDao = new RestaurantDao(requireContext());
        DishDao dishDao = new DishDao(requireContext());

        List<Destination> destinations = destinationDao.getAll();
        List<Restaurant> restaurants = restaurantDao.getAll();
        List<Dish> dishes = dishDao.getAll();
        List<String> areas = restaurantDao.getAreas();
        List<String> categories = restaurantDao.getCategories();

        String summary = String.format(Locale.getDefault(),
                "ĐỢT 1 (CSDL & SeedData) HOÀN TẤT!\n\n"
                        + "• Điểm đến (destinations): %d dòng\n"
                        + "• Quán ăn (restaurants): %d dòng\n"
                        + "• Món đặc sản (dishes): %d dòng\n"
                        + "• Khu vực: %s\n"
                        + "• Loại món: %s",
                destinations.size(),
                restaurants.size(),
                dishes.size(),
                areas,
                categories);

        Log.d(TAG, summary);

        TextView tvPlaceholder = view.findViewById(R.id.tv_placeholder);
        if (tvPlaceholder != null) {
            tvPlaceholder.setPadding(48, 48, 48, 48);
            tvPlaceholder.setText(summary);
        }
    }
}
