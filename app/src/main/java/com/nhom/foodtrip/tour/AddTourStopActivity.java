package com.nhom.foodtrip.tour;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.db.TourDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.model.Tour;
import com.nhom.foodtrip.model.TourStop;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.SessionManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * (Phần C) Thêm quán vào lịch trình.
 * Nhận EXTRA_RESTAURANT_ID (từ trang chi tiết quán của B) hoặc tự chọn quán;
 * EXTRA_TOUR_ID (tùy chọn) để chọn sẵn chuyến. Lưu xong đặt báo thức nhắc trước 15 phút.
 */
public class AddTourStopActivity extends AppCompatActivity {
    private TourDao tourDao;
    private final List<Tour> tours = new ArrayList<>();
    private final List<Restaurant> restaurants = new ArrayList<>();
    /** >= 0 khi quán được truyền sẵn qua Intent. */
    private long fixedRestaurantId = -1;

    private Spinner spinnerTour;
    private Spinner spinnerRestaurant;
    private MaterialButton btnPickTime;
    private TextView tvTimeError;
    private TextInputEditText etNote;
    /** Giờ/phút người dùng chọn; -1 nếu chưa chọn. */
    private int pickedHour = -1;
    private int pickedMinute = -1;

    /**
     * Xin quyền POST_NOTIFICATIONS lúc chạy (Android 13+) bằng registerForActivityResult.
     * Dù được cấp hay bị từ chối vẫn LƯU điểm dừng; bị từ chối thì giải thích hậu quả bằng AlertDialog.
     */
    private final ActivityResultLauncher<String> notificationPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    saveStop();
                } else {
                    new MaterialAlertDialogBuilder(this)
                            .setTitle(R.string.tour_perm_denied_title)
                            .setMessage(R.string.tour_perm_denied_message)
                            .setPositiveButton(R.string.common_ok, (d, w) -> saveStop())
                            .setCancelable(false)
                            .show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tour_add_stop);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.tour_add_stop_title);
        }

        tourDao = new TourDao(this);
        spinnerTour = findViewById(R.id.spinner_tour);
        spinnerRestaurant = findViewById(R.id.spinner_restaurant);
        btnPickTime = findViewById(R.id.btn_pick_time);
        tvTimeError = findViewById(R.id.tv_time_error);
        etNote = findViewById(R.id.et_note);

        fixedRestaurantId = getIntent().getLongExtra(Constants.EXTRA_RESTAURANT_ID, -1);
        setupRestaurantChooser();
        setupTourSpinner();
        updateTimeButton();

        btnPickTime.setOnClickListener(v -> showTimePicker());
        findViewById(R.id.btn_save).setOnClickListener(v -> onSaveClicked());
    }

    /** Có quán truyền sẵn: hiện tên cố định; không có: cho chọn quán bằng Spinner. */
    private void setupRestaurantChooser() {
        RestaurantDao restaurantDao = new RestaurantDao(this); // phần B cung cấp
        TextView tvFixed = findViewById(R.id.tv_restaurant_fixed);
        if (fixedRestaurantId >= 0) {
            Restaurant r = restaurantDao.getById(fixedRestaurantId);
            tvFixed.setText(r != null ? r.getName() : getString(R.string.tour_unknown_restaurant));
            tvFixed.setVisibility(View.VISIBLE);
            return;
        }
        restaurants.addAll(restaurantDao.getAll());
        List<String> names = new ArrayList<>();
        for (Restaurant r : restaurants) names.add(r.getName());
        if (names.isEmpty()) names.add(getString(R.string.tour_add_stop_no_restaurant));
        spinnerRestaurant.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        spinnerRestaurant.setVisibility(View.VISIBLE);
    }

    /** Spinner các chuyến của tôi; chưa có chuyến nào thì báo và không cho lưu. */
    private void setupTourSpinner() {
        long userId = SessionManager.getInstance(this).getCurrentUserId();
        if (userId > 0) tours.addAll(tourDao.getByUser(userId));

        List<String> names = new ArrayList<>();
        for (Tour t : tours) names.add(t.getName());
        spinnerTour.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));

        boolean noTour = tours.isEmpty();
        spinnerTour.setVisibility(noTour ? View.GONE : View.VISIBLE);
        findViewById(R.id.tv_no_tour).setVisibility(noTour ? View.VISIBLE : View.GONE);

        // Chọn sẵn chuyến nếu được mở từ màn hình chi tiết chuyến
        long preselect = getIntent().getLongExtra(Constants.EXTRA_TOUR_ID, -1);
        for (int i = 0; i < tours.size(); i++) {
            if (tours.get(i).getId() == preselect) {
                spinnerTour.setSelection(i);
                break;
            }
        }
    }

    /** TimePickerDialog chọn giờ ghé (định dạng 24h). */
    private void showTimePicker() {
        Calendar now = Calendar.getInstance();
        int h = pickedHour >= 0 ? pickedHour : now.get(Calendar.HOUR_OF_DAY);
        int m = pickedMinute >= 0 ? pickedMinute : now.get(Calendar.MINUTE);
        new TimePickerDialog(this, (picker, hour, minute) -> {
            pickedHour = hour;
            pickedMinute = minute;
            tvTimeError.setVisibility(View.GONE);
            updateTimeButton();
        }, h, m, true).show();
    }

    private void updateTimeButton() {
        String value = pickedHour >= 0
                ? String.format(Locale.getDefault(), "%02d:%02d", pickedHour, pickedMinute)
                : getString(R.string.tour_add_stop_time_not_set);
        btnPickTime.setText(getString(R.string.tour_add_stop_time_label, value));
    }

    /** Kiểm tra dữ liệu; hợp lệ thì xin quyền thông báo (nếu cần) rồi lưu. */
    private void onSaveClicked() {
        if (tours.isEmpty()) {
            Toast.makeText(this, R.string.tour_add_stop_no_tour, Toast.LENGTH_SHORT).show();
            return;
        }
        if (resolveRestaurantId() < 0) {
            Toast.makeText(this, R.string.tour_add_stop_no_restaurant, Toast.LENGTH_SHORT).show();
            return;
        }
        if (pickedHour < 0) {
            tvTimeError.setVisibility(View.VISIBLE);
            return;
        }

        // Android 13+ (API 33) cần xin quyền thông báo lúc chạy mới nhắc giờ được
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                // Người dùng từng từ chối 1 lần: giải thích lý do trước khi xin lại
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.tour_perm_title)
                        .setMessage(R.string.tour_perm_rationale)
                        .setNegativeButton(R.string.common_cancel, (d, w) -> saveStop())
                        .setPositiveButton(R.string.tour_perm_allow, (d, w) ->
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS))
                        .show();
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
            return;
        }
        saveStop();
    }

    private long resolveRestaurantId() {
        if (fixedRestaurantId >= 0) return fixedRestaurantId;
        int pos = spinnerRestaurant.getSelectedItemPosition();
        if (pos >= 0 && pos < restaurants.size()) return restaurants.get(pos).getId();
        return -1;
    }

    /** Ghi điểm dừng vào DB rồi đặt báo thức nhắc giờ. */
    private void saveStop() {
        Tour tour = tours.get(spinnerTour.getSelectedItemPosition());

        // Giờ ghé = ngày của chuyến (00:00) + giờ:phút đã chọn
        Calendar visit = Calendar.getInstance();
        visit.setTimeInMillis(tour.getTourDate());
        visit.set(Calendar.HOUR_OF_DAY, pickedHour);
        visit.set(Calendar.MINUTE, pickedMinute);
        visit.set(Calendar.SECOND, 0);
        visit.set(Calendar.MILLISECOND, 0);

        TourStop stop = new TourStop();
        stop.setTourId(tour.getId());
        stop.setRestaurantId(resolveRestaurantId());
        stop.setVisitTime(visit.getTimeInMillis());
        stop.setNote(etNote.getText() != null ? etNote.getText().toString().trim() : "");
        long stopId = tourDao.insertStop(stop);
        if (stopId < 0) return;
        stop.setId(stopId);

        // Đặt báo thức trước giờ ghé 15 phút (bỏ qua nếu giờ nhắc đã qua)
        boolean scheduled = TourAlarmHelper.schedule(this, stop);
        Toast.makeText(this, scheduled ? R.string.tour_add_stop_saved_reminder
                : R.string.tour_add_stop_saved, Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
