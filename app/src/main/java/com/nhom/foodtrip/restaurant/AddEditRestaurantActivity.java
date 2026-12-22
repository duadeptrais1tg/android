package com.nhom.foodtrip.restaurant;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.DestinationDao;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.model.Destination;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.ImageUtils;
import com.nhom.foodtrip.util.SessionManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * (Phần B) Màn hình Thêm mới / Chỉnh sửa quán ăn (dành riêng cho Admin).
 * Kiến thức Android thể hiện trong màn hình này:
 *  - Phân quyền Admin qua SessionManager.isAdmin().
 *  - Nhận đối tượng Restaurant qua Intent (Serializable) bằng IntentCompat.getSerializableExtra.
 *  - Material 3 TextInputLayout + setError() kiểm tra dữ liệu đầu vào (tên, địa chỉ, khu vực, loại, SĐT, tọa độ).
 *  - MaterialAutoCompleteTextView (ExposedDropdownMenu) gợi ý khu vực & loại món có sẵn.
 *  - Spinner chọn điểm đến du lịch liên kết (DestinationDao.getAll()).
 *  - registerForActivityResult(ActivityResultContracts.GetContent()) chọn ảnh từ thư viện,
 *    sao chép vào bộ nhớ riêng của app qua ImageUtils.copyToInternalStorage và xem trước bằng ImageUtils.load.
 */
public class AddEditRestaurantActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_IMAGE = "state_selected_image";
    private static final String STATE_NEWLY_COPIED_IMAGE = "state_newly_copied_image";
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+()\\-\\s]{8,15}$");

    private RestaurantDao restaurantDao;
    private DestinationDao destinationDao;
    private SessionManager sessionManager;

    private ImageView ivPreview;
    private MaterialButton btnRemoveImage;
    private TextInputLayout tilName;
    private TextInputLayout tilAddress;
    private TextInputLayout tilArea;
    private TextInputLayout tilCategory;
    private TextInputLayout tilPhone;
    private TextInputLayout tilPrice;
    private TextInputLayout tilLatitude;
    private TextInputLayout tilLongitude;
    private TextInputLayout tilDescription;

    private TextInputEditText edtName;
    private TextInputEditText edtAddress;
    private MaterialAutoCompleteTextView actvArea;
    private MaterialAutoCompleteTextView actvCategory;
    private TextInputEditText edtPhone;
    private TextInputEditText edtPrice;
    private TextInputEditText edtLatitude;
    private TextInputEditText edtLongitude;
    private TextInputEditText edtDescription;
    private Spinner spinnerDestination;

    private final List<Destination> destinations = new ArrayList<>();
    private Restaurant editingRestaurant; // null = chế độ Thêm mới; khác null = chế độ Sửa

    private String originalImage = null;     // Ảnh ban đầu của quán khi vào chế độ Sửa
    private String selectedImage = null;     // Chuỗi ảnh hiện tại đang chọn trên form
    private String newlyCopiedImage = null;  // Ảnh mới vừa copy trong phiên mở màn hình này
    private boolean isSaved = false;

    /**
     * Launcher chọn ảnh từ thư viện máy bằng hợp đồng chuẩn GetContent ("image/*").
     * Sau khi chọn URI tạm, sao chép ngay vào filesDir/images/ của app để giữ quyền đọc vĩnh viễn.
     */
    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri == null) return;
                String copiedPath = ImageUtils.copyToInternalStorage(this, uri);
                if (copiedPath == null) {
                    Toast.makeText(this, R.string.rest_form_image_copy_error, Toast.LENGTH_SHORT).show();
                    return;
                }
                // Nếu trước đó trong cùng phiên đã chọn 1 ảnh tạm khác thì xóa ảnh tạm cũ tránh rác bộ nhớ
                if (newlyCopiedImage != null && !newlyCopiedImage.equals(originalImage)) {
                    ImageUtils.deleteInternalImage(this, newlyCopiedImage);
                }
                newlyCopiedImage = copiedPath;
                selectedImage = copiedPath;
                updateImagePreview();
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        sessionManager = SessionManager.getInstance(this);
        // Kiểm tra phân quyền: chỉ Admin mới được phép mở màn hình này
        if (!sessionManager.isAdmin()) {
            Toast.makeText(this, R.string.rest_admin_only_error, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_rest_add_edit);

        restaurantDao = new RestaurantDao(this);
        destinationDao = new DestinationDao(this);

        // Kiểm tra chế độ Sửa: nhận Restaurant qua Serializable (hoặc fallback theo ID)
        editingRestaurant = IntentCompat.getSerializableExtra(
                getIntent(), RestaurantDetailActivity.EXTRA_RESTAURANT_OBJ, Restaurant.class);
        if (editingRestaurant == null && getIntent().hasExtra(Constants.EXTRA_RESTAURANT_ID)) {
            long id = getIntent().getLongExtra(Constants.EXTRA_RESTAURANT_ID, -1);
            if (id > 0) {
                editingRestaurant = restaurantDao.getById(id);
            }
        }

        setupToolbar();
        bindViews();
        setupDropdownSuggestions();
        setupDestinationSpinner();
        setupClearErrorWatchers();

        if (editingRestaurant != null) {
            originalImage = editingRestaurant.getImage();
            selectedImage = originalImage;
            populateFormForEdit(editingRestaurant);
        }

        // Khôi phục ảnh vừa chọn nếu xoay màn hình
        if (savedInstanceState != null) {
            selectedImage = savedInstanceState.getString(STATE_SELECTED_IMAGE, selectedImage);
            newlyCopiedImage = savedInstanceState.getString(STATE_NEWLY_COPIED_IMAGE, null);
        }
        updateImagePreview();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_IMAGE, selectedImage);
        outState.putString(STATE_NEWLY_COPIED_IMAGE, newlyCopiedImage);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Nếu người dùng thoát không Lưu mà đã lỡ copy ảnh tạm mới -> dọn file tạm
        if (!isSaved && !isChangingConfigurations()
                && newlyCopiedImage != null
                && !newlyCopiedImage.equals(originalImage)) {
            ImageUtils.deleteInternalImage(this, newlyCopiedImage);
        }
    }

    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar_rest_add_edit);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(editingRestaurant != null
                    ? R.string.rest_edit_title
                    : R.string.rest_add_title);
        }
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private void bindViews() {
        ivPreview = findViewById(R.id.iv_form_preview);
        MaterialButton btnPickImage = findViewById(R.id.btn_form_pick_image);
        btnRemoveImage = findViewById(R.id.btn_form_remove_image);

        tilName = findViewById(R.id.til_form_name);
        tilAddress = findViewById(R.id.til_form_address);
        tilArea = findViewById(R.id.til_form_area);
        tilCategory = findViewById(R.id.til_form_category);
        tilPhone = findViewById(R.id.til_form_phone);
        tilPrice = findViewById(R.id.til_form_price);
        tilLatitude = findViewById(R.id.til_form_latitude);
        tilLongitude = findViewById(R.id.til_form_longitude);
        tilDescription = findViewById(R.id.til_form_description);

        edtName = findViewById(R.id.edt_form_name);
        edtAddress = findViewById(R.id.edt_form_address);
        actvArea = findViewById(R.id.actv_form_area);
        actvCategory = findViewById(R.id.actv_form_category);
        edtPhone = findViewById(R.id.edt_form_phone);
        edtPrice = findViewById(R.id.edt_form_price);
        edtLatitude = findViewById(R.id.edt_form_latitude);
        edtLongitude = findViewById(R.id.edt_form_longitude);
        edtDescription = findViewById(R.id.edt_form_description);
        spinnerDestination = findViewById(R.id.spinner_form_destination);

        MaterialButton btnSave = findViewById(R.id.btn_form_save);

        btnPickImage.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        ivPreview.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        btnRemoveImage.setOnClickListener(v -> {
            if (newlyCopiedImage != null && !newlyCopiedImage.equals(originalImage)) {
                ImageUtils.deleteInternalImage(this, newlyCopiedImage);
                newlyCopiedImage = null;
            }
            selectedImage = null;
            updateImagePreview();
        });

        btnSave.setOnClickListener(v -> validateAndSave());
    }

    /** Đổ danh sách gợi ý Khu vực và Loại món hiện có trong CSDL vào ExposedDropdownMenu. */
    private void setupDropdownSuggestions() {
        List<String> areas = restaurantDao.getAreas();
        ArrayAdapter<String> areaAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, areas);
        actvArea.setAdapter(areaAdapter);

        List<String> categories = restaurantDao.getCategories();
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, categories);
        actvCategory.setAdapter(categoryAdapter);
    }

    /** Đổ danh sách Điểm đến vào Spinner (vị trí 0 là "Không thuộc điểm đến nào"). */
    private void setupDestinationSpinner() {
        destinations.clear();
        destinations.addAll(destinationDao.getAll());

        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.rest_form_no_destination));
        for (Destination d : destinations) {
            String province = d.getProvince();
            if (province != null && !province.trim().isEmpty()
                    && !province.trim().equalsIgnoreCase(d.getName())) {
                labels.add(d.getName() + " (" + province.trim() + ")");
            } else {
                labels.add(d.getName());
            }
        }

        ArrayAdapter<String> destAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, labels);
        destAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDestination.setAdapter(destAdapter);
    }

    /** Tự động xóa thông báo lỗi đỏ trên TextInputLayout ngay khi người dùng gõ sửa lại. */
    private void setupClearErrorWatchers() {
        attachClearErrorWatcher(tilName, edtName);
        attachClearErrorWatcher(tilAddress, edtAddress);
        attachClearErrorWatcher(tilArea, actvArea);
        attachClearErrorWatcher(tilCategory, actvCategory);
        attachClearErrorWatcher(tilPhone, edtPhone);
        attachClearErrorWatcher(tilLatitude, edtLatitude);
        attachClearErrorWatcher(tilLongitude, edtLongitude);
    }

    private void attachClearErrorWatcher(TextInputLayout til, android.widget.EditText editText) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (til.getError() != null) {
                    til.setError(null);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    /** Điền sẵn dữ liệu của quán lên các ô nhập khi mở ở chế độ Chỉnh sửa. */
    private void populateFormForEdit(Restaurant r) {
        edtName.setText(r.getName());
        edtAddress.setText(r.getAddress());
        actvArea.setText(r.getArea(), false);
        actvCategory.setText(r.getCategory(), false);
        edtPhone.setText(r.getPhone());
        edtPrice.setText(r.getPriceRange());
        edtDescription.setText(r.getDescription());

        if (r.getLatitude() != 0.0 || r.getLongitude() != 0.0) {
            edtLatitude.setText(String.format(Locale.US, "%.6f", r.getLatitude()));
            edtLongitude.setText(String.format(Locale.US, "%.6f", r.getLongitude()));
        }

        // Chọn đúng điểm đến tương ứng trong Spinner (vị trí = index + 1 vì vị trí 0 là "Không thuộc...")
        long destId = r.getDestinationId();
        if (destId > 0) {
            for (int i = 0; i < destinations.size(); i++) {
                if (destinations.get(i).getId() == destId) {
                    spinnerDestination.setSelection(i + 1);
                    break;
                }
            }
        }
    }

    private void updateImagePreview() {
        ImageUtils.load(this, selectedImage, ivPreview);
        boolean hasImage = selectedImage != null && !selectedImage.trim().isEmpty();
        btnRemoveImage.setVisibility(hasImage ? View.VISIBLE : View.GONE);
    }

    /**
     * Kiểm tra tính hợp lệ của toàn bộ form, báo lỗi bằng TextInputLayout.setError()
     * và lưu xuống bảng restaurants qua RestaurantDao.
     */
    private void validateAndSave() {
        clearAllErrors();

        String name = textOf(edtName);
        String address = textOf(edtAddress);
        String area = textOf(actvArea);
        String category = textOf(actvCategory);
        String phone = textOf(edtPhone);
        String price = textOf(edtPrice);
        String latStr = textOf(edtLatitude);
        String lngStr = textOf(edtLongitude);
        String description = textOf(edtDescription);

        View firstErrorView = null;

        if (name.isEmpty()) {
            tilName.setError(getString(R.string.rest_err_name_required));
            firstErrorView = edtName;
        }
        if (address.isEmpty()) {
            tilAddress.setError(getString(R.string.rest_err_address_required));
            if (firstErrorView == null) firstErrorView = edtAddress;
        }
        if (area.isEmpty()) {
            tilArea.setError(getString(R.string.rest_err_area_required));
            if (firstErrorView == null) firstErrorView = actvArea;
        }
        if (category.isEmpty()) {
            tilCategory.setError(getString(R.string.rest_err_category_required));
            if (firstErrorView == null) firstErrorView = actvCategory;
        }
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            tilPhone.setError(getString(R.string.rest_err_phone_invalid));
            if (firstErrorView == null) firstErrorView = edtPhone;
        }

        // Validate cặp tọa độ Vĩ độ [-90..90] & Kinh độ [-180..180]
        double latitude = 0.0;
        double longitude = 0.0;
        boolean hasLat = !latStr.isEmpty();
        boolean hasLng = !lngStr.isEmpty();

        if (hasLat != hasLng) {
            if (!hasLat) {
                tilLatitude.setError(getString(R.string.rest_err_coord_pair));
                if (firstErrorView == null) firstErrorView = edtLatitude;
            } else {
                tilLongitude.setError(getString(R.string.rest_err_coord_pair));
                if (firstErrorView == null) firstErrorView = edtLongitude;
            }
        } else if (hasLat) {
            try {
                latitude = Double.parseDouble(latStr.replace(',', '.'));
                if (latitude < -90.0 || latitude > 90.0) {
                    tilLatitude.setError(getString(R.string.rest_err_lat_invalid));
                    if (firstErrorView == null) firstErrorView = edtLatitude;
                }
            } catch (NumberFormatException e) {
                tilLatitude.setError(getString(R.string.rest_err_lat_invalid));
                if (firstErrorView == null) firstErrorView = edtLatitude;
            }

            try {
                longitude = Double.parseDouble(lngStr.replace(',', '.'));
                if (longitude < -180.0 || longitude > 180.0) {
                    tilLongitude.setError(getString(R.string.rest_err_lng_invalid));
                    if (firstErrorView == null) firstErrorView = edtLongitude;
                }
            } catch (NumberFormatException e) {
                tilLongitude.setError(getString(R.string.rest_err_lng_invalid));
                if (firstErrorView == null) firstErrorView = edtLongitude;
            }
        }

        if (firstErrorView != null) {
            firstErrorView.requestFocus();
            return;
        }

        // Xác định destination_id từ Spinner
        long destinationId = 0L;
        int selectedPos = spinnerDestination.getSelectedItemPosition();
        if (selectedPos > 0 && selectedPos <= destinations.size()) {
            destinationId = destinations.get(selectedPos - 1).getId();
        }

        Restaurant target = (editingRestaurant != null) ? editingRestaurant : new Restaurant();
        target.setName(name);
        target.setAddress(address);
        target.setArea(area);
        target.setCategory(category);
        target.setPhone(phone);
        target.setPriceRange(price);
        target.setLatitude(latitude);
        target.setLongitude(longitude);
        target.setDestinationId(destinationId);
        target.setDescription(description);
        target.setImage(selectedImage);

        if (editingRestaurant == null) {
            long currentUserId = sessionManager.getCurrentUserId();
            target.setCreatedBy(currentUserId > 0 ? currentUserId : 0L);

            long newId = restaurantDao.insert(target);
            if (newId <= 0) {
                Toast.makeText(this, R.string.rest_save_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            isSaved = true;
            Toast.makeText(this, R.string.rest_add_success, Toast.LENGTH_SHORT).show();
        } else {
            int rows = restaurantDao.update(target);
            if (rows <= 0) {
                Toast.makeText(this, R.string.rest_save_failed, Toast.LENGTH_SHORT).show();
                return;
            }
            // Nếu Admin đã đổi sang ảnh khác hoặc gỡ ảnh -> xóa file ảnh nội bộ cũ để không rò rỉ bộ nhớ
            if (originalImage != null && !originalImage.equals(selectedImage)) {
                ImageUtils.deleteInternalImage(this, originalImage);
            }
            isSaved = true;
            Toast.makeText(this, R.string.rest_edit_success, Toast.LENGTH_SHORT).show();
        }

        setResult(RESULT_OK);
        finish();
    }

    private void clearAllErrors() {
        tilName.setError(null);
        tilAddress.setError(null);
        tilArea.setError(null);
        tilCategory.setError(null);
        tilPhone.setError(null);
        tilPrice.setError(null);
        tilLatitude.setError(null);
        tilLongitude.setError(null);
        tilDescription.setError(null);
    }

    private String textOf(android.widget.EditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}
