package com.nhom.foodtrip.restaurant;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.ImageUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * (Phần B) Hộp thoại "Vòng quay ẩm thực TP.HCM".
 * Cho phép người dùng lọc theo Khu vực (Quận), Khoảng giá và Loại món rồi quay ngẫu nhiên
 * để chọn nhanh quán ăn, bấm xem thẳng sang RestaurantDetailActivity.
 */
final class FoodWheelDialog {

    // Giới hạn tối đa 10 múi hiển thị trên vòng quay mỗi lượt để tên quán trên các múi luôn dễ đọc
    private static final int MAX_WHEEL_SLICES = 10;

    private FoodWheelDialog() {
    }

    static void show(@NonNull Context context,
                     @NonNull RestaurantDao restaurantDao,
                     @NonNull String initialArea,
                     int initialPriceBracket,
                     @NonNull String initialCategory) {
        View root = LayoutInflater.from(context).inflate(R.layout.dialog_rest_food_wheel, null, false);

        Spinner spinnerArea = root.findViewById(R.id.spinner_wheel_area);
        Spinner spinnerPrice = root.findViewById(R.id.spinner_wheel_price);
        Spinner spinnerCategory = root.findViewById(R.id.spinner_wheel_category);
        TextView tvCount = root.findViewById(R.id.tv_wheel_count);
        FoodWheelView wheelView = root.findViewById(R.id.view_food_wheel);

        MaterialCardView cardResult = root.findViewById(R.id.card_wheel_result);
        ImageView ivWinner = root.findViewById(R.id.iv_wheel_winner);
        TextView tvWinnerName = root.findViewById(R.id.tv_wheel_winner_name);
        TextView tvWinnerMeta = root.findViewById(R.id.tv_wheel_winner_meta);
        TextView tvWinnerPrice = root.findViewById(R.id.tv_wheel_winner_price);
        MaterialButton btnViewDetail = root.findViewById(R.id.btn_wheel_view_detail);

        MaterialButton btnSpin = root.findViewById(R.id.btn_wheel_spin);
        MaterialButton btnClose = root.findViewById(R.id.btn_wheel_close);

        // 1. Khởi tạo dữ liệu cho 3 Spinner lọc (Khu vực, Khoảng giá, Loại món)
        List<String> areas = new ArrayList<>();
        areas.add(context.getString(R.string.rest_all_areas));
        areas.addAll(restaurantDao.getAreas());
        ArrayAdapter<String> areaAdapter = new ArrayAdapter<>(
                context, android.R.layout.simple_spinner_item, areas);
        areaAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerArea.setAdapter(areaAdapter);

        ArrayAdapter<String> priceAdapter = new ArrayAdapter<>(
                context, android.R.layout.simple_spinner_item, PriceRangeUtils.getBracketLabels(context));
        priceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPrice.setAdapter(priceAdapter);

        List<String> categories = new ArrayList<>();
        categories.add(context.getString(R.string.rest_wheel_all_categories));
        categories.addAll(restaurantDao.getCategories());
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(
                context, android.R.layout.simple_spinner_item, categories);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(catAdapter);

        // Đồng bộ lựa chọn ban đầu từ màn hình Trang chủ sang Vòng quay
        int initAreaPos = initialArea.isEmpty() ? 0 : Math.max(0, areas.indexOf(initialArea));
        int initPricePos = (initialPriceBracket >= 0 && initialPriceBracket <= PriceRangeUtils.BRACKET_OVER_80K)
                ? initialPriceBracket : 0;
        int initCatPos = initialCategory.isEmpty() ? 0 : Math.max(0, categories.indexOf(initialCategory));

        spinnerArea.setSelection(initAreaPos, false);
        spinnerPrice.setSelection(initPricePos, false);
        spinnerCategory.setSelection(initCatPos, false);

        final List<Restaurant> matchingPool = new ArrayList<>();
        final boolean[] isInitializing = {true};

        // Hàm nạp lại danh sách ứng viên trên vòng quay theo 3 bộ lọc
        Runnable reloadCandidates = () -> {
            if (wheelView.isSpinning()) {
                wheelView.cancelSpin();
            }
            int areaPos = spinnerArea.getSelectedItemPosition();
            int pricePos = spinnerPrice.getSelectedItemPosition();
            int catPos = spinnerCategory.getSelectedItemPosition();

            String areaFilter = (areaPos <= 0) ? "" : areas.get(areaPos);
            String catFilter = (catPos <= 0) ? "" : categories.get(catPos);

            List<Restaurant> raw = restaurantDao.search("", areaFilter, catFilter, Constants.SORT_NEWEST);
            matchingPool.clear();
            for (Restaurant r : raw) {
                if (PriceRangeUtils.matches(r.getPriceRange(), pricePos)) {
                    matchingPool.add(r);
                }
            }

            List<Restaurant> wheelSlices = pickSlices(matchingPool);
            wheelView.setItems(wheelSlices);
            cardResult.setVisibility(View.GONE);

            if (matchingPool.isEmpty()) {
                tvCount.setText(R.string.rest_wheel_empty);
                btnSpin.setEnabled(false);
                btnSpin.setText(R.string.rest_wheel_spin);
            } else {
                if (matchingPool.size() > wheelSlices.size()) {
                    tvCount.setText(context.getString(
                            R.string.rest_wheel_candidates_sampled, wheelSlices.size(), matchingPool.size()));
                } else {
                    tvCount.setText(context.getString(
                            R.string.rest_wheel_candidates_count, wheelSlices.size()));
                }
                btnSpin.setEnabled(true);
                btnSpin.setText(R.string.rest_wheel_spin);
            }
        };

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isInitializing[0]) return;
                reloadCandidates.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerArea.setOnItemSelectedListener(filterListener);
        spinnerPrice.setOnItemSelectedListener(filterListener);
        spinnerCategory.setOnItemSelectedListener(filterListener);

        reloadCandidates.run();
        isInitializing[0] = false;

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(root)
                .create();

        dialog.setOnDismissListener(d -> wheelView.cancelSpin());
        btnClose.setOnClickListener(v -> dialog.dismiss());

        btnSpin.setOnClickListener(v -> {
            if (wheelView.isSpinning() || matchingPool.isEmpty()) return;

            // Nếu tổng quán khớp > 10 và người dùng bấm "Quay lại lần nữa", trộn bộ 10 quán mới để mọi quán đều có cơ hội
            if (matchingPool.size() > MAX_WHEEL_SLICES && cardResult.getVisibility() == View.VISIBLE) {
                wheelView.setItems(pickSlices(matchingPool));
            }

            cardResult.setVisibility(View.GONE);
            btnSpin.setEnabled(false);
            btnSpin.setText(R.string.rest_wheel_spinning);
            setSpinnersEnabled(false, spinnerArea, spinnerPrice, spinnerCategory);

            wheelView.spin(winner -> {
                setSpinnersEnabled(true, spinnerArea, spinnerPrice, spinnerCategory);
                btnSpin.setEnabled(true);
                btnSpin.setText(R.string.rest_wheel_spin_again);

                // Hiển thị thẻ kết quả quán ăn được chọn
                ImageUtils.load(context, winner.getImage(), ivWinner);
                tvWinnerName.setText(winner.getName());
                String area = winner.getArea() != null ? winner.getArea() : "";
                String cat = winner.getCategory() != null ? winner.getCategory() : "";
                tvWinnerMeta.setText(context.getString(R.string.rest_area_category_format, area, cat));
                String price = (winner.getPriceRange() != null && !winner.getPriceRange().trim().isEmpty())
                        ? winner.getPriceRange()
                        : context.getString(R.string.rest_detail_no_info);
                tvWinnerPrice.setText(price);

                btnViewDetail.setOnClickListener(detailBtn -> {
                    dialog.dismiss();
                    RestaurantDetailActivity.start(context, winner.getId());
                });

                cardResult.setAlpha(0f);
                cardResult.setVisibility(View.VISIBLE);
                cardResult.animate().alpha(1f).setDuration(220L).start();
            });
        });

        dialog.show();
    }

    /** Lấy tối đa MAX_WHEEL_SLICES quán ngẫu nhiên từ tập quán khớp bộ lọc để đưa lên vòng quay. */
    private static List<Restaurant> pickSlices(List<Restaurant> pool) {
        if (pool.size() <= MAX_WHEEL_SLICES) {
            return new ArrayList<>(pool);
        }
        List<Restaurant> shuffled = new ArrayList<>(pool);
        Collections.shuffle(shuffled);
        return new ArrayList<>(shuffled.subList(0, MAX_WHEEL_SLICES));
    }

    private static void setSpinnersEnabled(boolean enabled, Spinner... spinners) {
        for (Spinner s : spinners) {
            s.setEnabled(enabled);
        }
    }
}
