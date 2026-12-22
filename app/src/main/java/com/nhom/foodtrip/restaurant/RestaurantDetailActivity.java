package com.nhom.foodtrip.restaurant;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.FavoriteDao;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.review.ReviewListFragment;
import com.nhom.foodtrip.review.WriteReviewActivity;
import com.nhom.foodtrip.tour.AddTourStopActivity;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.ImageUtils;
import com.nhom.foodtrip.util.SessionManager;

import java.util.Locale;

/**
 * (Phần B) Màn hình Chi tiết quán ăn.
 * Kiến thức Android thể hiện trong màn hình này:
 *  - Giữ đúng hợp đồng static start(Context, long) cho phần A & C gọi.
 *  - MaterialToolbar kèm nút Up (<-) và Options Menu phân quyền Admin (Sửa / Xóa + AlertDialog).
 *  - 3 Intent ngầm định (Implicit Intent):
 *      + ACTION_DIAL ("tel:...") mở trình gọi điện.
 *      + ACTION_VIEW ("geo:lat,lng?q=...") mở bản đồ, có fallback mở Google Maps trên trình duyệt
 *        khi máy không cài ứng dụng bản đồ (bắt ActivityNotFoundException).
 *      + ACTION_SEND ("text/plain") + Intent.createChooser chia sẻ thông tin quán.
 *  - registerForActivityResult mở WriteReviewActivity (phần C), nhận RESULT_OK để cập nhật điểm sao.
 *  - FragmentTransaction nhúng ReviewListFragment.newInstance(restaurantId) (phần C) vào FrameLayout.
 */
public class RestaurantDetailActivity extends AppCompatActivity {

    /** Extra nội bộ phần B dùng để truyền đối tượng Restaurant (Serializable) sang màn hình Sửa quán. */
    public static final String EXTRA_RESTAURANT_OBJ = "extra_restaurant_obj";

    private long restaurantId = -1;
    private Restaurant restaurant;

    private RestaurantDao restaurantDao;
    private ReviewDao reviewDao;
    private FavoriteDao favoriteDao;
    private SessionManager sessionManager;

    private ImageView ivImage;
    private ImageButton btnFavorite;
    private Chip chipArea;
    private Chip chipCategory;
    private TextView tvName;
    private RatingBar ratingBar;
    private TextView tvRatingSummary;
    private TextView tvAddress;
    private TextView tvPrice;
    private TextView tvPhone;
    private TextView tvDescription;

    /**
     * Launcher nhận kết quả trả về từ WriteReviewActivity (phần C).
     * Khi người dùng lưu đánh giá thành công (RESULT_OK) -> tính lại điểm trung bình & làm mới danh sách review.
     */
    private final ActivityResultLauncher<Intent> writeReviewLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    refreshRatingSummary();
                    embedReviewListFragment();
                }
            }
    );

    /** HỢP ĐỒNG: các phần A, B, C mở trang chi tiết quán qua hàm tĩnh này. */
    public static void start(Context context, long restaurantId) {
        Intent intent = new Intent(context, RestaurantDetailActivity.class);
        intent.putExtra(Constants.EXTRA_RESTAURANT_ID, restaurantId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rest_detail);

        restaurantId = getIntent().getLongExtra(Constants.EXTRA_RESTAURANT_ID, -1);
        if (restaurantId <= 0) {
            Toast.makeText(this, R.string.rest_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        restaurantDao = new RestaurantDao(this);
        reviewDao = new ReviewDao(this);
        favoriteDao = new FavoriteDao(this);
        sessionManager = SessionManager.getInstance(this);

        setupToolbar();
        bindViews();

        if (!loadAndBindRestaurant()) {
            return;
        }

        // Nhúng ReviewListFragment của phần C lần đầu (khi xoay màn hình FragmentManager tự khôi phục)
        if (savedInstanceState == null) {
            embedReviewListFragment();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Cập nhật lại dữ liệu sau khi Admin sửa quán hoặc người dùng viết/sửa/xóa đánh giá
        if (restaurantId > 0) {
            loadAndBindRestaurant();
            invalidateOptionsMenu();
        }
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar_rest_detail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            // Bật nút Up (<-) quay về màn hình trước đó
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
        ivImage = findViewById(R.id.iv_detail_image);
        btnFavorite = findViewById(R.id.btn_detail_favorite);
        chipArea = findViewById(R.id.chip_detail_area);
        chipCategory = findViewById(R.id.chip_detail_category);
        tvName = findViewById(R.id.tv_detail_name);
        ratingBar = findViewById(R.id.rating_bar_detail);
        tvRatingSummary = findViewById(R.id.tv_detail_rating_summary);
        tvAddress = findViewById(R.id.tv_detail_address);
        tvPrice = findViewById(R.id.tv_detail_price);
        tvPhone = findViewById(R.id.tv_detail_phone);
        tvDescription = findViewById(R.id.tv_detail_description);

        MaterialButton btnCall = findViewById(R.id.btn_detail_call);
        MaterialButton btnDirections = findViewById(R.id.btn_detail_directions);
        MaterialButton btnShare = findViewById(R.id.btn_detail_share);
        MaterialButton btnWriteReview = findViewById(R.id.btn_detail_write_review);
        MaterialButton btnAddTour = findViewById(R.id.btn_detail_add_tour);

        btnCall.setOnClickListener(v -> handleDialPhone());
        btnDirections.setOnClickListener(v -> handleOpenDirections());
        btnShare.setOnClickListener(v -> handleShareRestaurant());
        btnFavorite.setOnClickListener(v -> handleToggleFavorite());

        // Mở màn hình Viết đánh giá của phần C bằng registerForActivityResult
        btnWriteReview.setOnClickListener(v -> {
            Intent intent = new Intent(this, WriteReviewActivity.class);
            intent.putExtra(Constants.EXTRA_RESTAURANT_ID, restaurantId);
            writeReviewLauncher.launch(intent);
        });

        // Mở màn hình Thêm điểm dừng vào lịch trình của phần C
        btnAddTour.setOnClickListener(v -> {
            Intent intent = new Intent(this, AddTourStopActivity.class);
            intent.putExtra(Constants.EXTRA_RESTAURANT_ID, restaurantId);
            startActivity(intent);
        });
    }

    /**
     * Đọc quán từ SQLite và đổ dữ liệu lên giao diện.
     * @return false nếu quán không còn tồn tại (đã đóng Activity).
     */
    private boolean loadAndBindRestaurant() {
        restaurant = restaurantDao.getById(restaurantId);
        if (restaurant == null) {
            Toast.makeText(this, R.string.rest_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return false;
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(restaurant.getName());
        }

        ImageUtils.load(this, restaurant.getImage(), ivImage);
        tvName.setText(restaurant.getName());

        bindChip(chipArea, restaurant.getArea());
        bindChip(chipCategory, restaurant.getCategory());

        tvAddress.setText(nonEmptyOrFallback(restaurant.getAddress()));
        tvPrice.setText(nonEmptyOrFallback(restaurant.getPriceRange()));
        tvPhone.setText(nonEmptyOrFallback(restaurant.getPhone()));
        tvDescription.setText(nonEmptyOrFallback(restaurant.getDescription()));

        refreshRatingSummary();
        refreshFavoriteButton();
        return true;
    }

    private void bindChip(Chip chip, String text) {
        if (text != null && !text.trim().isEmpty()) {
            chip.setVisibility(View.VISIBLE);
            chip.setText(text.trim());
        } else {
            chip.setVisibility(View.GONE);
        }
    }

    private String nonEmptyOrFallback(String text) {
        return (text != null && !text.trim().isEmpty())
                ? text.trim()
                : getString(R.string.rest_detail_no_info);
    }

    /** Truy vấn điểm trung bình và tổng số review qua hợp đồng ReviewDao (phần C). */
    private void refreshRatingSummary() {
        double avg = reviewDao.getAverageRating(restaurantId);
        int count = reviewDao.countByRestaurant(restaurantId);
        ratingBar.setRating((float) avg);
        if (count > 0) {
            tvRatingSummary.setText(String.format(Locale.getDefault(),
                    getString(R.string.rest_detail_rating_summary), avg, count));
        } else {
            tvRatingSummary.setText(R.string.rest_detail_no_reviews);
        }
    }

    /** Cập nhật icon trái tim yêu thích qua hợp đồng SessionManager & FavoriteDao (phần A). */
    private void refreshFavoriteButton() {
        boolean isFav = sessionManager.isLoggedIn()
                && sessionManager.getCurrentUserId() > 0
                && favoriteDao.isFavorite(sessionManager.getCurrentUserId(), restaurantId);
        btnFavorite.setImageResource(
                isFav ? R.drawable.ic_rest_heart_filled : R.drawable.ic_rest_heart_outline);
    }

    private void handleToggleFavorite() {
        if (!sessionManager.isLoggedIn() || sessionManager.getCurrentUserId() <= 0) {
            Toast.makeText(this, R.string.rest_fav_login_required, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean newState = favoriteDao.toggleFavorite(
                sessionManager.getCurrentUserId(), restaurantId);
        btnFavorite.setImageResource(
                newState ? R.drawable.ic_rest_heart_filled : R.drawable.ic_rest_heart_outline);
        Toast.makeText(this,
                newState ? R.string.rest_fav_added : R.string.rest_fav_removed,
                Toast.LENGTH_SHORT).show();
    }

    // ==================== 3 INTENT NGẦM ĐỊNH (IMPLICIT INTENTS) ====================

    /**
     * 1. Intent ngầm định GỌI ĐIỆN: dùng ACTION_DIAL (không cần quyền CALL_PHONE nguy hiểm),
     * mở sẵn ứng dụng Điện thoại với số của quán để người dùng bấm gọi.
     */
    private void handleDialPhone() {
        if (restaurant == null || restaurant.getPhone() == null
                || restaurant.getPhone().trim().isEmpty()) {
            Toast.makeText(this, R.string.rest_no_phone, Toast.LENGTH_SHORT).show();
            return;
        }
        String cleanPhone = restaurant.getPhone().trim().replaceAll("\\s+", "");
        Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + cleanPhone));
        try {
            startActivity(dialIntent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.rest_no_dialer_app, Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 2. Intent ngầm định CHỈ ĐƯỜNG:
     * - Ưu tiên mở ứng dụng bản đồ qua URI "geo:lat,lng?q=...".
     * - Lưu ý Android 11+ (Package Visibility): resolveActivity() có thể trả null nếu không khai báo
     *   <queries> trong AndroidManifest. Vì vậy dùng try-catch ActivityNotFoundException kết hợp fallback
     *   sang đường dẫn web Google Maps giúp chạy ổn định trên mọi thiết bị / máy ảo.
     */
    private void handleOpenDirections() {
        if (restaurant == null) return;

        double lat = restaurant.getLatitude();
        double lng = restaurant.getLongitude();
        boolean hasCoords = (lat != 0.0 || lng != 0.0);
        String address = restaurant.getAddress() != null ? restaurant.getAddress().trim() : "";

        if (!hasCoords && address.isEmpty()) {
            Toast.makeText(this, R.string.rest_no_location, Toast.LENGTH_SHORT).show();
            return;
        }

        String label = restaurant.getName() != null ? restaurant.getName() : "";
        String geoUriStr;
        String webQuery;

        if (hasCoords) {
            String queryWithLabel = String.format(Locale.US, "%f,%f(%s)", lat, lng, label);
            geoUriStr = String.format(Locale.US, "geo:%f,%f?q=%s",
                    lat, lng, Uri.encode(queryWithLabel));
            webQuery = String.format(Locale.US, "%f,%f", lat, lng);
        } else {
            String fullQuery = label + " " + address;
            geoUriStr = "geo:0,0?q=" + Uri.encode(fullQuery);
            webQuery = fullQuery;
        }

        Intent geoIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(geoUriStr));
        try {
            startActivity(geoIntent);
        } catch (ActivityNotFoundException e) {
            // Fallback: máy ảo không cài Google Maps -> mở Google Maps bản web trên trình duyệt
            Uri webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query="
                    + Uri.encode(webQuery));
            Intent webIntent = new Intent(Intent.ACTION_VIEW, webUri);
            if (webIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(webIntent);
            } else {
                try {
                    startActivity(webIntent);
                } catch (ActivityNotFoundException ex) {
                    Toast.makeText(this, R.string.rest_no_map_app, Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    /**
     * 3. Intent ngầm định CHIA SẺ: dùng ACTION_SEND kiểu text/plain kèm Intent.createChooser
     * để luôn bật bảng chọn ứng dụng chia sẻ (Tin nhắn, Zalo, Gmail, Sao chép...).
     */
    private void handleShareRestaurant() {
        if (restaurant == null) return;

        String shareBody = getString(
                R.string.rest_share_template,
                restaurant.getName(),
                nonEmptyOrFallback(restaurant.getCategory()),
                nonEmptyOrFallback(restaurant.getAddress()),
                nonEmptyOrFallback(restaurant.getPriceRange()),
                nonEmptyOrFallback(restaurant.getPhone())
        );

        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT,
                getString(R.string.rest_share_subject, restaurant.getName()));
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareBody);

        Intent chooser = Intent.createChooser(
                sendIntent, getString(R.string.rest_share_chooser_title));
        startActivity(chooser);
    }

    // ==================== NHÚNG FRAGMENT & OPTIONS MENU ADMIN ====================

    /** Nhúng ReviewListFragment (phần C) vào FrameLayout container_rest_reviews. */
    private void embedReviewListFragment() {
        ReviewListFragment fragment = ReviewListFragment.newInstance(restaurantId);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container_rest_reviews, fragment)
                .commit();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Chỉ hiển thị menu Sửa / Xóa nếu người dùng hiện tại là Admin
        if (sessionManager != null && sessionManager.isAdmin()) {
            getMenuInflater().inflate(R.menu.menu_rest_detail, menu);
            return true;
        }
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_rest_edit) {
            if (restaurant != null) {
                Intent intent = new Intent(this, AddEditRestaurantActivity.class);
                // Truyền đối tượng Restaurant (implements Serializable) sang màn hình Sửa
                intent.putExtra(EXTRA_RESTAURANT_OBJ, restaurant);
                startActivity(intent);
            }
            return true;
        } else if (id == R.id.action_rest_delete) {
            confirmAndDeleteRestaurant();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Hộp thoại AlertDialog xác nhận trước khi xóa quán ăn. */
    private void confirmAndDeleteRestaurant() {
        if (restaurant == null) return;

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.rest_delete_confirm_title)
                .setMessage(getString(R.string.rest_delete_confirm_msg, restaurant.getName()))
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_delete, (dialog, which) -> {
                    // Nếu quán dùng ảnh người dùng chọn trong filesDir -> dọn file ảnh
                    ImageUtils.deleteInternalImage(this, restaurant.getImage());
                    restaurantDao.delete(restaurantId);
                    Toast.makeText(this, R.string.rest_deleted_toast, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .show();
    }
}
