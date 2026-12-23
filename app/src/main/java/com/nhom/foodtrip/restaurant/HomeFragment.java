package com.nhom.foodtrip.restaurant;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.SessionManager;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * (Phần B) Tab Trang chủ – Danh sách quán ăn ngon bổ rẻ tại TP.HCM.
 * Kiến thức Android thể hiện trong màn hình này:
 *  - TextWatcher lọc trực tiếp khi người dùng gõ từ khóa.
 *  - Spinner chọn Khu vực (Quận), Spinner chọn Khoảng giá & Spinner chọn tiêu chí Sắp xếp.
 *  - Nút mở hộp thoại "Vòng quay ẩm thực" (Custom View + ValueAnimator) quay ngẫu nhiên quán ăn theo quận & giá.
 *  - Material 3 ChipGroup chọn loại món ăn.
 *  - RecyclerView chuyển đổi linh hoạt giữa LinearLayoutManager (List) và GridLayoutManager (Grid 2 cột),
 *    lưu lựa chọn vào SharedPreferences.
 *  - Phân quyền Admin ẩn/hiện FloatingActionButton "Thêm quán".
 */
public class HomeFragment extends Fragment {

    private static final String PREFS_RESTAURANT = "foodtrip_restaurant_prefs";
    private static final String KEY_IS_GRID_MODE = "is_grid_mode";

    // Thứ tự vị trí trong Spinner sắp xếp
    private static final int SORT_POS_NEWEST = 0;
    private static final int SORT_POS_RATING = 1;
    private static final int SORT_POS_REVIEWS = 2;
    private static final int SORT_POS_NAME = 3;

    private RestaurantDao restaurantDao;
    private ReviewDao reviewDao;
    private SharedPreferences prefs;

    private TextInputEditText edtSearch;
    private Spinner spinnerArea;
    private Spinner spinnerPrice;
    private Spinner spinnerSort;
    private MaterialButton btnFoodWheel;
    private ImageButton btnToggleLayout;
    private ChipGroup chipGroupCategory;
    private TextView tvResultCount;
    private RecyclerView rvRestaurants;
    private LinearLayout layoutEmpty;
    private FloatingActionButton fabAdd;

    private RestaurantAdapter adapter;
    private final List<String> areaOptions = new ArrayList<>();
    private ArrayAdapter<String> areaSpinnerAdapter;

    // Trạng thái bộ lọc hiện tại
    private String currentKeyword = "";
    private String selectedArea = "";      // Rỗng = Tất cả khu vực
    private String selectedCategory = "";  // Rỗng = Tất cả loại món
    private int selectedPriceBracket = PriceRangeUtils.BRACKET_ALL;
    private int selectedSortPos = SORT_POS_NEWEST;
    private boolean isGridMode = false;
    private boolean isUpdatingFilters = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_rest_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Context ctx = requireContext();
        restaurantDao = new RestaurantDao(ctx);
        reviewDao = new ReviewDao(ctx);
        prefs = ctx.getSharedPreferences(PREFS_RESTAURANT, Context.MODE_PRIVATE);
        isGridMode = prefs.getBoolean(KEY_IS_GRID_MODE, false);

        bindViews(view);
        setupRecyclerView();
        setupSearchInput();
        setupAreaSpinner();
        setupPriceSpinner();
        setupSortSpinner();
        setupFoodWheelButton();
        setupToggleLayoutButton();
        setupAdminFab();

        refreshFilterOptionsAndLoad();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            requireActivity().setTitle(R.string.rest_home_title);
        }
        updateAdminFabVisibility();
        // Reload lại khu vực, loại món và danh sách quán (cập nhật điểm review / quán mới thêm)
        refreshFilterOptionsAndLoad();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        // MainActivity dùng show/hide giữa 4 tab -> cập nhật lại tiêu đề & dữ liệu khi quay về tab Home
        if (!hidden && isAdded()) {
            requireActivity().setTitle(R.string.rest_home_title);
            updateAdminFabVisibility();
            loadRestaurants();
        }
    }

    private void bindViews(View view) {
        edtSearch = view.findViewById(R.id.edt_rest_search);
        spinnerArea = view.findViewById(R.id.spinner_rest_area);
        spinnerPrice = view.findViewById(R.id.spinner_rest_price);
        spinnerSort = view.findViewById(R.id.spinner_rest_sort);
        btnFoodWheel = view.findViewById(R.id.btn_rest_food_wheel);
        btnToggleLayout = view.findViewById(R.id.btn_rest_toggle_layout);
        chipGroupCategory = view.findViewById(R.id.chip_group_rest_category);
        tvResultCount = view.findViewById(R.id.tv_rest_result_count);
        rvRestaurants = view.findViewById(R.id.rv_restaurants);
        layoutEmpty = view.findViewById(R.id.layout_rest_empty);
        fabAdd = view.findViewById(R.id.fab_rest_add);

        MaterialButton btnClearFilters = view.findViewById(R.id.btn_rest_clear_filters);
        btnClearFilters.setOnClickListener(v -> resetAllFilters());
    }

    private void setupRecyclerView() {
        adapter = new RestaurantAdapter(requireContext());
        adapter.setGridMode(isGridMode);
        applyLayoutManager();
        rvRestaurants.setAdapter(adapter);
        updateToggleIcon();
    }

    /** Áp dụng LinearLayoutManager (1 cột) hoặc GridLayoutManager (2 cột) tùy theo isGridMode. */
    private void applyLayoutManager() {
        if (isGridMode) {
            rvRestaurants.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        } else {
            rvRestaurants.setLayoutManager(new LinearLayoutManager(requireContext()));
        }
    }

    /** Cập nhật icon nút chuyển đổi: đang ở List thì hiện icon Grid để bấm chuyển sang Grid và ngược lại. */
    private void updateToggleIcon() {
        btnToggleLayout.setImageResource(
                isGridMode ? R.drawable.ic_rest_view_list : R.drawable.ic_rest_view_grid);
    }

    private void setupToggleLayoutButton() {
        btnToggleLayout.setOnClickListener(v -> {
            isGridMode = !isGridMode;
            prefs.edit().putBoolean(KEY_IS_GRID_MODE, isGridMode).apply();
            applyLayoutManager();
            adapter.setGridMode(isGridMode);
            updateToggleIcon();
        });
    }

    private void setupFoodWheelButton() {
        btnFoodWheel.setOnClickListener(v -> FoodWheelDialog.show(
                requireContext(),
                restaurantDao,
                selectedArea,
                selectedPriceBracket,
                selectedCategory));
    }

    private void setupSearchInput() {
        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (isUpdatingFilters) return;
                currentKeyword = s != null ? s.toString().trim() : "";
                loadRestaurants();
            }
        });
    }

    private void setupAreaSpinner() {
        areaSpinnerAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                areaOptions);
        areaSpinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerArea.setAdapter(areaSpinnerAdapter);

        spinnerArea.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isUpdatingFilters) return;
                // Vị trí 0 luôn là "Tất cả khu vực"
                selectedArea = (position <= 0) ? "" : areaOptions.get(position);
                loadRestaurants();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupPriceSpinner() {
        ArrayAdapter<String> priceAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                PriceRangeUtils.getBracketLabels(requireContext()));
        priceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPrice.setAdapter(priceAdapter);

        spinnerPrice.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isUpdatingFilters) return;
                selectedPriceBracket = position;
                loadRestaurants();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupSortSpinner() {
        String[] sortLabels = new String[]{
                getString(R.string.rest_sort_newest),
                getString(R.string.rest_sort_rating),
                getString(R.string.rest_sort_reviews),
                getString(R.string.rest_sort_name)
        };
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                sortLabels);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSort.setAdapter(sortAdapter);

        spinnerSort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isUpdatingFilters) return;
                selectedSortPos = position;
                loadRestaurants();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupAdminFab() {
        updateAdminFabVisibility();
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddEditRestaurantActivity.class);
            startActivity(intent);
        });
    }

    /** Nút FAB "Thêm quán" CHỈ hiện khi tài khoản đăng nhập có quyền Admin. */
    private void updateAdminFabVisibility() {
        if (fabAdd == null || !isAdded()) return;
        boolean isAdmin = SessionManager.getInstance(requireContext()).isAdmin();
        fabAdd.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
    }

    /**
     * Nạp danh sách Khu vực (Spinner) & Loại món (ChipGroup) từ CSDL,
     * giữ nguyên lựa chọn hiện tại của người dùng nếu vẫn còn tồn tại, sau đó tải danh sách quán.
     */
    private void refreshFilterOptionsAndLoad() {
        isUpdatingFilters = true;

        // 1. Làm mới danh sách khu vực trong Spinner
        areaOptions.clear();
        areaOptions.add(getString(R.string.rest_all_areas));
        areaOptions.addAll(restaurantDao.getAreas());
        areaSpinnerAdapter.notifyDataSetChanged();

        int areaIdx = selectedArea.isEmpty() ? 0 : areaOptions.indexOf(selectedArea);
        if (areaIdx < 0) {
            areaIdx = 0;
            selectedArea = "";
        }
        spinnerArea.setSelection(areaIdx, false);
        spinnerPrice.setSelection(selectedPriceBracket, false);

        // 2. Làm mới các Chip loại món trong ChipGroup
        rebuildCategoryChips(restaurantDao.getCategories());

        isUpdatingFilters = false;
        loadRestaurants();
    }

    /** Tạo động các Filter Chip cho từng loại món ăn từ SQLite. */
    private void rebuildCategoryChips(List<String> categories) {
        chipGroupCategory.setOnCheckedStateChangeListener(null);
        chipGroupCategory.removeAllViews();

        List<String> allCats = new ArrayList<>();
        allCats.add(""); // "" đại diện cho chip "Tất cả"
        allCats.addAll(categories);

        if (!allCats.contains(selectedCategory)) {
            selectedCategory = "";
        }

        for (String cat : allCats) {
            Chip chip = new Chip(requireContext());
            chip.setId(View.generateViewId());
            chip.setText(cat.isEmpty() ? getString(R.string.rest_all_categories) : cat);
            chip.setTag(cat);
            chip.setCheckable(true);
            chip.setClickable(true);
            chipGroupCategory.addView(chip);

            if (cat.equals(selectedCategory)) {
                chip.setChecked(true);
            }
        }

        chipGroupCategory.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (isUpdatingFilters || checkedIds.isEmpty()) return;
            Chip checkedChip = group.findViewById(checkedIds.get(0));
            if (checkedChip != null && checkedChip.getTag() instanceof String) {
                selectedCategory = (String) checkedChip.getTag();
                loadRestaurants();
            }
        });
    }

    /** Đặt lại toàn bộ từ khóa, khu vực, khoảng giá và loại món về mặc định. */
    private void resetAllFilters() {
        isUpdatingFilters = true;
        currentKeyword = "";
        selectedArea = "";
        selectedCategory = "";
        selectedPriceBracket = PriceRangeUtils.BRACKET_ALL;
        if (edtSearch.getText() != null) {
            edtSearch.setText("");
        }
        spinnerArea.setSelection(0, false);
        spinnerPrice.setSelection(0, false);
        if (chipGroupCategory.getChildCount() > 0) {
            View firstChip = chipGroupCategory.getChildAt(0);
            if (firstChip instanceof Chip) {
                ((Chip) firstChip).setChecked(true);
            }
        }
        isUpdatingFilters = false;
        loadRestaurants();
    }

    /**
     * Truy vấn danh sách quán từ RestaurantDao.search(...), lọc theo khoảng giá đã chọn,
     * kết hợp sắp xếp theo điểm sao hoặc số lượng đánh giá qua ReviewDao (phần C), rồi cập nhật RecyclerView.
     */
    private void loadRestaurants() {
        String sqlSort = (selectedSortPos == SORT_POS_NAME)
                ? Constants.SORT_NAME
                : Constants.SORT_NEWEST;

        List<Restaurant> queried = restaurantDao.search(
                currentKeyword,
                selectedArea,
                selectedCategory,
                sqlSort);

        // Lọc theo khung giá (Tất cả / Dưới 40k / 40k - 80k / Trên 80k)
        List<Restaurant> results = new ArrayList<>(queried.size());
        for (Restaurant r : queried) {
            if (PriceRangeUtils.matches(r.getPriceRange(), selectedPriceBracket)) {
                results.add(r);
            }
        }

        // Nếu người dùng chọn sắp xếp theo Điểm cao nhất hoặc Nhiều đánh giá nhất -> gọi ReviewDao của C
        if (selectedSortPos == SORT_POS_RATING || selectedSortPos == SORT_POS_REVIEWS) {
            Map<Long, Double> ratingMap = new HashMap<>();
            Map<Long, Integer> countMap = new HashMap<>();
            for (Restaurant r : results) {
                ratingMap.put(r.getId(), reviewDao.getAverageRating(r.getId()));
                countMap.put(r.getId(), reviewDao.countByRestaurant(r.getId()));
            }

            results.sort((a, b) -> {
                Double rA = ratingMap.get(a.getId());
                Double rB = ratingMap.get(b.getId());
                Integer cA = countMap.get(a.getId());
                Integer cB = countMap.get(b.getId());
                double ratingA = rA != null ? rA : 0.0;
                double ratingB = rB != null ? rB : 0.0;
                int countA = cA != null ? cA : 0;
                int countB = cB != null ? cB : 0;

                if (selectedSortPos == SORT_POS_RATING) {
                    int cmp = Double.compare(ratingB, ratingA);
                    if (cmp != 0) return cmp;
                    return Integer.compare(countB, countA);
                } else {
                    int cmp = Integer.compare(countB, countA);
                    if (cmp != 0) return cmp;
                    return Double.compare(ratingB, ratingA);
                }
            });
        }

        adapter.submitList(results);
        tvResultCount.setText(getString(R.string.rest_result_count, results.size()));

        // Chuyển đổi giữa danh sách và trạng thái rỗng
        boolean isEmpty = results.isEmpty();
        rvRestaurants.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        layoutEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }
}
