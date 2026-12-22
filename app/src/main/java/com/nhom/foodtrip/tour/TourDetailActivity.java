package com.nhom.foodtrip.tour;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.TourDao;
import com.nhom.foodtrip.model.Tour;
import com.nhom.foodtrip.model.TourStop;
import com.nhom.foodtrip.restaurant.RestaurantDetailActivity;
import com.nhom.foodtrip.util.Constants;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * (Phần C) Chi tiết 1 chuyến: danh sách điểm dừng theo giờ + nút Bắt đầu/Kết thúc food tour.
 * Nhận Constants.EXTRA_TOUR_ID (cũng được mở từ thông báo nhắc giờ).
 */
public class TourDetailActivity extends AppCompatActivity {
    private TourDao tourDao;
    private long tourId;
    private Tour tour;
    private TourStopAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rvStops;
    private MaterialButton btnToggle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tour_detail);

        tourDao = new TourDao(this);
        tourId = getIntent().getLongExtra(Constants.EXTRA_TOUR_ID, -1);
        tour = tourDao.getById(tourId);
        if (tour == null) {
            Toast.makeText(this, R.string.tour_detail_not_found, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(tour.getName());
        }
        ((TextView) findViewById(R.id.tv_tour_date)).setText(getString(R.string.tour_detail_date,
                new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(tour.getTourDate()))));

        tvEmpty = findViewById(R.id.tv_empty);
        rvStops = findViewById(R.id.rv_stops);
        btnToggle = findViewById(R.id.btn_toggle_tour);

        adapter = new TourStopAdapter(this, new TourStopAdapter.Listener() {
            @Override
            public void onStopClick(TourStop stop) {
                // Mở chi tiết quán của B qua hàm hợp đồng
                RestaurantDetailActivity.start(TourDetailActivity.this, stop.getRestaurantId());
            }

            @Override
            public void onStopDelete(TourStop stop) {
                tourDao.deleteStop(stop.getId()); // đồng thời hủy báo thức của điểm dừng
                Toast.makeText(TourDetailActivity.this, R.string.tour_stop_deleted, Toast.LENGTH_SHORT).show();
                loadStops();
            }
        });
        rvStops.setLayoutManager(new LinearLayoutManager(this));
        rvStops.setAdapter(adapter);

        findViewById(R.id.btn_add_stop).setOnClickListener(v -> {
            // Chọn sẵn chuyến hiện tại trong AddTourStopActivity
            Intent intent = new Intent(this, AddTourStopActivity.class);
            intent.putExtra(Constants.EXTRA_TOUR_ID, tourId);
            startActivity(intent);
        });
        btnToggle.setOnClickListener(v -> toggleTour());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tour == null) return;
        loadStops(); // nạp lại sau khi thêm điểm dừng
        updateToggleButton();
    }

    private void loadStops() {
        List<TourStop> stops = tourDao.getStops(tourId); // đã ORDER BY visit_time
        adapter.setItems(stops);
        tvEmpty.setVisibility(stops.isEmpty() ? View.VISIBLE : View.GONE);
        rvStops.setVisibility(stops.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** Chuyến này đang chạy foreground service hay không. */
    private boolean isThisTourRunning() {
        return TourForegroundService.isRunning() && TourForegroundService.getRunningTourId() == tourId;
    }

    private void updateToggleButton() {
        btnToggle.setText(isThisTourRunning() ? R.string.tour_detail_finish : R.string.tour_detail_start);
    }

    private void toggleTour() {
        if (isThisTourRunning()) {
            // Kết thúc: dừng service (onDestroy sẽ được gọi)
            stopService(new Intent(this, TourForegroundService.class));
            btnToggle.setText(R.string.tour_detail_start);
            Toast.makeText(this, R.string.tour_detail_finished, Toast.LENGTH_SHORT).show();
            return;
        }
        if (tourDao.countStops(tourId) == 0) {
            Toast.makeText(this, R.string.tour_detail_no_stops, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, TourForegroundService.class);
        intent.setAction(TourForegroundService.ACTION_START);
        intent.putExtra(Constants.EXTRA_TOUR_ID, tourId);
        // Từ Android 8 phải dùng startForegroundService, và service phải gọi startForeground() ngay sau đó
        ContextCompat.startForegroundService(this, intent);
        btnToggle.setText(R.string.tour_detail_finish);
        Toast.makeText(this, R.string.tour_detail_started, Toast.LENGTH_SHORT).show();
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
