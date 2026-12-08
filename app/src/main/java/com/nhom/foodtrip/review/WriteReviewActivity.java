package com.nhom.foodtrip.review;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.ReviewDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.model.Review;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.ImageUtils;
import com.nhom.foodtrip.util.SessionManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * (Phần C) Viết / sửa đánh giá.
 * Nhận EXTRA_RESTAURANT_ID (bắt buộc) và EXTRA_REVIEW_ID (nếu là sửa).
 * Lưu xong: setResult(RESULT_OK) + finish() để màn hình gọi biết và nạp lại.
 */
public class WriteReviewActivity extends AppCompatActivity {
    private static final int MIN_COMMENT_LENGTH = 10;

    private ReviewDao reviewDao;
    private long restaurantId;
    private long userId;
    /** Review đang sửa; null nếu viết mới. */
    private Review editing;
    /** Giá trị cột image sẽ lưu (file://... đã chép vào bộ nhớ trong), null nếu không có ảnh. */
    private String imageValue;
    private boolean dirty = false;

    private RatingBar ratingBar;
    private TextInputLayout tilComment;
    private TextInputEditText etComment;
    private ImageView ivPhoto;
    private MaterialButton btnPickPhoto;
    private MaterialButton btnRemovePhoto;

    /**
     * registerForActivityResult thay cho startActivityForResult (đã lỗi thời).
     * Phải đăng ký TRƯỚC khi Activity ở trạng thái STARTED -> khai báo làm field.
     * GetContent: mở bộ chọn ảnh của hệ thống, trả về Uri (null nếu người dùng hủy).
     */
    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return; // người dùng bấm hủy
                String saved = copyToInternalStorage(uri);
                if (saved == null) {
                    Toast.makeText(this, R.string.review_write_photo_error, Toast.LENGTH_SHORT).show();
                    return;
                }
                imageValue = saved;
                showPhoto();
                markDirty();
            });

    /**
     * Xác nhận khi bấm Back lúc đang nhập dở. OnBackPressedDispatcher là cách chuẩn
     * (thay cho override onBackPressed). Callback chỉ BẬT khi có thay đổi chưa lưu.
     */
    private final OnBackPressedCallback backCallback = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            new MaterialAlertDialogBuilder(WriteReviewActivity.this)
                    .setTitle(R.string.review_write_discard_title)
                    .setMessage(R.string.review_write_discard_message)
                    .setNegativeButton(R.string.review_write_discard_keep, null)
                    .setPositiveButton(R.string.review_write_discard_leave, (d, w) -> finish())
                    .show();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_review_write);

        reviewDao = new ReviewDao(this);
        restaurantId = getIntent().getLongExtra(Constants.EXTRA_RESTAURANT_ID, -1);
        long reviewId = getIntent().getLongExtra(Constants.EXTRA_REVIEW_ID, -1);

        SessionManager session = SessionManager.getInstance(this);
        if (!session.isLoggedIn()) {
            Toast.makeText(this, R.string.review_login_required, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        userId = session.getCurrentUserId();

        // Xác định quán: từ id review (khi sửa) hoặc EXTRA_RESTAURANT_ID
        if (reviewId >= 0) {
            editing = reviewDao.getById(reviewId);
            if (editing != null) restaurantId = editing.getRestaurantId();
        }
        if (restaurantId < 0) {
            Toast.makeText(this, R.string.review_write_invalid_restaurant, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        // Mỗi user chỉ 1 review / quán: nếu đã có thì chuyển sang chế độ sửa
        if (editing == null) {
            Review existing = reviewDao.getByUserAndRestaurant(userId, restaurantId);
            if (existing != null) {
                editing = existing;
                Toast.makeText(this, R.string.review_write_already_reviewed, Toast.LENGTH_SHORT).show();
            }
        }

        setupToolbar();
        bindViews();
        fillData();
        getOnBackPressedDispatcher().addCallback(this, backCallback);
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(editing != null
                    ? R.string.review_edit_title : R.string.review_write_title);
        }
    }

    private void bindViews() {
        ratingBar = findViewById(R.id.rating_bar);
        tilComment = findViewById(R.id.til_comment);
        etComment = findViewById(R.id.et_comment);
        ivPhoto = findViewById(R.id.iv_photo);
        btnPickPhoto = findViewById(R.id.btn_pick_photo);
        btnRemovePhoto = findViewById(R.id.btn_remove_photo);

        Restaurant restaurant = new RestaurantDao(this).getById(restaurantId); // phần B
        TextView tvName = findViewById(R.id.tv_restaurant_name);
        tvName.setText(restaurant != null ? restaurant.getName()
                : getString(R.string.review_unknown_restaurant));

        btnPickPhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        btnRemovePhoto.setOnClickListener(v -> {
            imageValue = null;
            showPhoto();
            markDirty();
        });
        findViewById(R.id.btn_save).setOnClickListener(v -> save());
    }

    /** Khi sửa: điền sẵn dữ liệu cũ. Đặt listener SAU khi điền để không bị tính là "đã sửa". */
    private void fillData() {
        if (editing != null) {
            ratingBar.setRating(editing.getRating());
            etComment.setText(editing.getComment());
            imageValue = editing.getImage();
        }
        showPhoto();

        ratingBar.setOnRatingBarChangeListener((bar, rating, fromUser) -> {
            if (fromUser) markDirty();
        });
        etComment.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                markDirty();
                tilComment.setError(null); // xóa lỗi khi người dùng gõ lại
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void markDirty() {
        dirty = true;
        backCallback.setEnabled(true);
    }

    private void showPhoto() {
        boolean has = imageValue != null && !imageValue.trim().isEmpty();
        ivPhoto.setVisibility(has ? View.VISIBLE : View.GONE);
        btnRemovePhoto.setVisibility(has ? View.VISIBLE : View.GONE);
        btnPickPhoto.setText(has ? R.string.review_write_change_photo : R.string.review_write_pick_photo);
        if (has) {
            ImageUtils.load(this, imageValue, ivPhoto);
        }
    }

    /** Kiểm tra dữ liệu nhập rồi lưu. */
    private void save() {
        float rating = ratingBar.getRating();
        String comment = etComment.getText() != null ? etComment.getText().toString().trim() : "";

        boolean valid = true;
        if (rating <= 0f) {
            Toast.makeText(this, R.string.review_write_rating_error, Toast.LENGTH_SHORT).show();
            valid = false;
        }
        if (comment.length() < MIN_COMMENT_LENGTH) {
            tilComment.setError(getString(R.string.review_write_comment_error));
            valid = false;
        }
        if (!valid) return;

        if (editing != null) {
            editing.setRating(rating);
            editing.setComment(comment);
            editing.setImage(imageValue);
            reviewDao.update(editing);
        } else {
            Review r = new Review();
            r.setUserId(userId);
            r.setRestaurantId(restaurantId);
            r.setRating(rating);
            r.setComment(comment);
            r.setImage(imageValue);
            reviewDao.insert(r);
        }
        Toast.makeText(this, R.string.review_write_saved, Toast.LENGTH_SHORT).show();
        dirty = false;
        setResult(RESULT_OK); // báo cho màn hình gọi biết đã lưu
        finish();
    }

    /**
     * Chép ảnh người dùng chọn vào bộ nhớ trong của app (filesDir) để ảnh còn dùng được
     * dù ảnh gốc bị xóa/đổi quyền. Trả về chuỗi "file://..." lưu vào cột image, hoặc null nếu lỗi.
     * (File nhỏ nên làm trên main thread; ảnh lớn nên chuyển sang luồng nền.)
     */
    private String copyToInternalStorage(Uri source) {
        File dir = new File(getFilesDir(), "review_images");
        if (!dir.exists() && !dir.mkdirs()) return null;
        File target = new File(dir, "review_" + System.currentTimeMillis() + ".jpg");
        try (InputStream in = getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(target)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            return Uri.fromFile(target).toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** Nút Up (mũi tên ← trên toolbar) đi qua cùng cơ chế Back để cũng hiện hộp thoại xác nhận. */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
