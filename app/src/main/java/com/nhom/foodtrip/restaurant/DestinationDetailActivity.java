package com.nhom.foodtrip.restaurant;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.ListAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.DestinationDao;
import com.nhom.foodtrip.db.DishDao;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.model.Destination;
import com.nhom.foodtrip.model.Dish;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.ImageUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * (Phần B) Màn hình Chi tiết Điểm đến du lịch ẩm thực.
 * Kiến thức Android thể hiện trong màn hình này:
 *  - MaterialToolbar kèm nút Up (<-) quay lại danh sách điểm đến.
 *  - GridView 2 cột + DishAdapter (extends ArrayAdapter<Dish>) hiển thị các món đặc sản,
 *    kèm tính toán chiều cao tổng các hàng để hiển thị trọn vẹn bên trong NestedScrollView.
 *  - AlertDialog (MaterialAlertDialogBuilder + custom layout) hiển thị ảnh, giá tham khảo
 *    và mô tả chi tiết khi người dùng chạm vào 1 món đặc sản.
 *  - RecyclerView tái sử dụng RestaurantAdapter hiển thị danh sách các quán ăn thuộc điểm đến.
 */
public class DestinationDetailActivity extends AppCompatActivity {

    private static final int GRID_COLUMNS = 2;

    private long destinationId = -1;
    private Destination destination;

    private DestinationDao destinationDao;
    private DishDao dishDao;
    private RestaurantDao restaurantDao;

    private ImageView ivCover;
    private TextView tvName;
    private TextView tvProvince;
    private TextView tvDescription;

    private TextView tvDishesHint;
    private GridView gvDishes;
    private TextView tvDishesEmpty;

    private TextView tvRestaurantsTitle;
    private RecyclerView rvRestaurants;
    private TextView tvRestaurantsEmpty;

    private final List<Dish> dishList = new ArrayList<>();
    private DishAdapter dishAdapter;
    private RestaurantAdapter restaurantAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dest_detail);

        destinationId = getIntent().getLongExtra(Constants.EXTRA_DESTINATION_ID, -1);
        if (destinationId <= 0) {
            Toast.makeText(this, R.string.rest_dest_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        destinationDao = new DestinationDao(this);
        dishDao = new DishDao(this);
        restaurantDao = new RestaurantDao(this);

        setupToolbar();
        bindViews();
        setupDishesGrid();
        setupRestaurantsRecycler();

        loadDestinationAndDishes();
        loadDestinationRestaurants();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Làm mới lại danh sách quán thuộc điểm đến (cập nhật điểm sao / yêu thích / quán mới sửa)
        if (destinationId > 0 && destination != null) {
            loadDestinationRestaurants();
        }
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar_dest_detail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private void bindViews() {
        ivCover = findViewById(R.id.iv_dest_detail_image);
        tvName = findViewById(R.id.tv_dest_detail_name);
        tvProvince = findViewById(R.id.tv_dest_detail_province);
        tvDescription = findViewById(R.id.tv_dest_detail_description);

        tvDishesHint = findViewById(R.id.tv_dest_dishes_hint);
        gvDishes = findViewById(R.id.gv_dest_dishes);
        tvDishesEmpty = findViewById(R.id.tv_dest_dishes_empty);

        tvRestaurantsTitle = findViewById(R.id.tv_dest_restaurants_title);
        rvRestaurants = findViewById(R.id.rv_dest_restaurants);
        tvRestaurantsEmpty = findViewById(R.id.tv_dest_restaurants_empty);
    }

    private void setupDishesGrid() {
        dishAdapter = new DishAdapter(this, dishList);
        gvDishes.setAdapter(dishAdapter);

        // Chạm vào 1 món đặc sản -> mở AlertDialog giới thiệu chi tiết món
        gvDishes.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < dishList.size()) {
                showDishDetailDialog(dishList.get(position));
            }
        });
    }

    private void setupRestaurantsRecycler() {
        restaurantAdapter = new RestaurantAdapter(this);
        restaurantAdapter.setGridMode(false);
        rvRestaurants.setLayoutManager(new LinearLayoutManager(this));
        rvRestaurants.setAdapter(restaurantAdapter);
    }

    private void loadDestinationAndDishes() {
        destination = destinationDao.getById(destinationId);
        if (destination == null) {
            Toast.makeText(this, R.string.rest_dest_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(destination.getName());
        }

        ImageUtils.load(this, destination.getImage(), ivCover);
        tvName.setText(destination.getName());
        tvProvince.setText(destination.getProvince() != null ? destination.getProvince() : "");
        tvDescription.setText(destination.getDescription() != null ? destination.getDescription() : "");
        tvRestaurantsTitle.setText(
                getString(R.string.rest_dest_restaurants_section, destination.getName()));

        // Nạp danh sách món đặc sản của điểm đến lên GridView
        dishList.clear();
        dishList.addAll(dishDao.getByDestination(destinationId));
        dishAdapter.notifyDataSetChanged();

        boolean noDishes = dishList.isEmpty();
        gvDishes.setVisibility(noDishes ? View.GONE : View.VISIBLE);
        tvDishesHint.setVisibility(noDishes ? View.GONE : View.VISIBLE);
        tvDishesEmpty.setVisibility(noDishes ? View.VISIBLE : View.GONE);

        if (!noDishes) {
            // Đo chiều cao thực của toàn bộ các hàng trong GridView sau khi layout có chiều rộng
            gvDishes.post(() -> expandGridViewHeight(gvDishes, GRID_COLUMNS));
        }
    }

    private void loadDestinationRestaurants() {
        List<Restaurant> restaurants = restaurantDao.getByDestination(destinationId);
        restaurantAdapter.submitList(restaurants);

        boolean noRestaurants = restaurants.isEmpty();
        rvRestaurants.setVisibility(noRestaurants ? View.GONE : View.VISIBLE);
        tvRestaurantsEmpty.setVisibility(noRestaurants ? View.VISIBLE : View.GONE);
    }

    /**
     * Mở AlertDialog hiển thị ảnh lớn, tên món, giá tham khảo và mô tả chi tiết của món đặc sản.
     */
    private void showDishDetailDialog(Dish dish) {
        View dialogView = LayoutInflater.from(this)
                .inflate(R.layout.dialog_dest_dish_detail, null, false);

        ImageView ivDish = dialogView.findViewById(R.id.iv_dialog_dish_image);
        TextView tvDishName = dialogView.findViewById(R.id.tv_dialog_dish_name);
        TextView tvDishPrice = dialogView.findViewById(R.id.tv_dialog_dish_price);
        TextView tvDishDesc = dialogView.findViewById(R.id.tv_dialog_dish_description);

        ImageUtils.load(this, dish.getImage(), ivDish);
        tvDishName.setText(dish.getName());

        if (dish.getPriceHint() != null && !dish.getPriceHint().trim().isEmpty()) {
            tvDishPrice.setVisibility(View.VISIBLE);
            tvDishPrice.setText(getString(
                    R.string.rest_dest_dish_price_format, dish.getPriceHint().trim()));
        } else {
            tvDishPrice.setVisibility(View.GONE);
        }

        tvDishDesc.setText(dish.getDescription() != null
                ? dish.getDescription()
                : getString(R.string.rest_detail_no_info));

        new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setPositiveButton(R.string.rest_dest_dish_close, null)
                .show();
    }

    /**
     * Tính tổng chiều cao các hàng của GridView để hiển thị đầy đủ tất cả item
     * khi GridView nằm bên trong NestedScrollView (tránh việc GridView chỉ cao bằng 1 hàng).
     */
    private void expandGridViewHeight(GridView gridView, int columns) {
        ListAdapter listAdapter = gridView.getAdapter();
        if (listAdapter == null || listAdapter.getCount() == 0) {
            return;
        }

        int totalWidth = gridView.getWidth() - gridView.getPaddingLeft() - gridView.getPaddingRight();
        int hSpacing = gridView.getHorizontalSpacing();
        int vSpacing = gridView.getVerticalSpacing();
        int colWidth = totalWidth > 0
                ? (totalWidth - (columns - 1) * hSpacing) / columns
                : 0;

        int widthSpec = colWidth > 0
                ? View.MeasureSpec.makeMeasureSpec(colWidth, View.MeasureSpec.EXACTLY)
                : View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);

        int totalHeight = gridView.getPaddingTop() + gridView.getPaddingBottom();
        int count = listAdapter.getCount();
        int rows = 0;

        for (int i = 0; i < count; i += columns) {
            int rowMaxHeight = 0;
            for (int col = 0; col < columns && (i + col) < count; col++) {
                View item = listAdapter.getView(i + col, null, gridView);
                item.measure(widthSpec, heightSpec);
                rowMaxHeight = Math.max(rowMaxHeight, item.getMeasuredHeight());
            }
            totalHeight += rowMaxHeight;
            rows++;
        }

        if (rows > 1) {
            totalHeight += (rows - 1) * vSpacing;
        }

        ViewGroup.LayoutParams params = gridView.getLayoutParams();
        params.height = totalHeight;
        gridView.setLayoutParams(params);
    }
}
