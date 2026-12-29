package com.nhom.foodtrip.tour;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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
import com.nhom.foodtrip.restaurant.RestaurantDetailActivity;
import com.nhom.foodtrip.review.WriteReviewActivity;
import com.nhom.foodtrip.util.Constants;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TourDetailActivity extends AppCompatActivity {
    private TourDao tourDao;
    private long tourId;
    private Tour tour;
    private TourStopAdapter adapter;
    private TextView tvEmpty;
    private TextView tvProgress;
    private TextView tvTourReview;
    private RecyclerView rvStops;
    private MaterialButton btnToggle;
    private final List<TourStop> stops = new ArrayList<>();
    private boolean checkTourReviewOnResume;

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
        tvProgress = findViewById(R.id.tv_tour_progress);
        tvTourReview = findViewById(R.id.tv_tour_review);
        rvStops = findViewById(R.id.rv_stops);
        btnToggle = findViewById(R.id.btn_toggle_tour);

        adapter = new TourStopAdapter(this, new TourStopAdapter.Listener() {
            @Override
            public void onStopClick(TourStop stop) {
                RestaurantDetailActivity.start(TourDetailActivity.this, stop.getRestaurantId());
            }

            @Override
            public void onStopDelete(TourStop stop) {
                tourDao.deleteStop(stop.getId());
                Toast.makeText(TourDetailActivity.this, R.string.tour_stop_deleted, Toast.LENGTH_SHORT).show();
                loadStops();
            }

            @Override
            public void onStopDoneChanged(TourStop stop, boolean done) {
                tourDao.setStopDone(stop.getId(), done);
                rvStops.post(TourDetailActivity.this::loadStops);
                if (done) askReviewStop(stop);
            }
        });
        rvStops.setLayoutManager(new LinearLayoutManager(this));
        rvStops.setAdapter(adapter);

        findViewById(R.id.btn_add_stop).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddTourStopActivity.class);
            intent.putExtra(Constants.EXTRA_TOUR_ID, tourId);
            startActivity(intent);
        });
        btnToggle.setOnClickListener(v -> toggleTour());
        tvTourReview.setOnClickListener(v -> showTourReviewDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tour == null) return;
        loadStops();
        updateToggleButton();
        if (checkTourReviewOnResume) {
            checkTourReviewOnResume = false;
            maybeAskTourReview();
        }
    }

    private void loadStops() {
        stops.clear();
        stops.addAll(tourDao.getStops(tourId));
        adapter.setItems(stops);
        tvEmpty.setVisibility(stops.isEmpty() ? View.VISIBLE : View.GONE);
        rvStops.setVisibility(stops.isEmpty() ? View.GONE : View.VISIBLE);
        updateHeader();
    }

    private int countDone() {
        int done = 0;
        for (TourStop s : stops) if (s.isDone()) done++;
        return done;
    }

    private boolean allDone() {
        return !stops.isEmpty() && countDone() == stops.size();
    }

    private void updateHeader() {
        tvProgress.setVisibility(stops.isEmpty() ? View.GONE : View.VISIBLE);
        tvProgress.setText(getString(R.string.tour_detail_progress, countDone(), stops.size()));

        if (!allDone()) {
            tvTourReview.setVisibility(View.GONE);
            return;
        }
        tvTourReview.setVisibility(View.VISIBLE);
        if (tour.getRating() <= 0) {
            tvTourReview.setText(R.string.tour_review_tap);
            return;
        }
        StringBuilder stars = new StringBuilder();
        for (int i = 1; i <= 5; i++) stars.append(i <= tour.getRating() ? '★' : '☆');
        String review = tour.getReview() != null ? tour.getReview().trim() : "";
        tvTourReview.setText(review.isEmpty()
                ? getString(R.string.tour_review_summary_short, stars)
                : getString(R.string.tour_review_summary, stars, review));
    }

    private void askReviewStop(TourStop stop) {
        Restaurant r = new RestaurantDao(this).getById(stop.getRestaurantId());
        String name = r != null ? r.getName() : getString(R.string.tour_unknown_restaurant);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tour_stop_review_title)
                .setMessage(getString(R.string.tour_stop_review_message, name))
                .setNegativeButton(R.string.tour_later, (d, w) -> rvStops.post(this::maybeAskTourReview))
                .setPositiveButton(R.string.tour_stop_review_ok, (d, w) -> {
                    checkTourReviewOnResume = true;
                    Intent intent = new Intent(this, WriteReviewActivity.class);
                    intent.putExtra(Constants.EXTRA_RESTAURANT_ID, stop.getRestaurantId());
                    startActivity(intent);
                })
                .show();
    }

    private void maybeAskTourReview() {
        if (allDone() && tour.getRating() <= 0) showTourReviewDialog();
    }

    private void showTourReviewDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_tour_review, null);
        RatingBar rb = view.findViewById(R.id.rb_tour);
        TextInputEditText et = view.findViewById(R.id.et_tour_review);
        rb.setRating(tour.getRating());
        et.setText(tour.getReview());

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tour_review_title)
                .setMessage(R.string.tour_review_message)
                .setView(view)
                .setNegativeButton(R.string.tour_later, null)
                .setPositiveButton(R.string.tour_review_save, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            int rating = (int) rb.getRating();
            if (rating <= 0) {
                Toast.makeText(this, R.string.review_write_rating_error, Toast.LENGTH_SHORT).show();
                return;
            }
            String text = et.getText() != null ? et.getText().toString().trim() : "";
            tourDao.updateReview(tourId, rating, text);
            tour.setRating(rating);
            tour.setReview(text);
            updateHeader();
            Toast.makeText(this, R.string.tour_review_saved, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        }));
        dialog.show();
    }

    private boolean isThisTourRunning() {
        return TourForegroundService.isRunning() && TourForegroundService.getRunningTourId() == tourId;
    }

    private void updateToggleButton() {
        btnToggle.setText(isThisTourRunning() ? R.string.tour_detail_finish : R.string.tour_detail_start);
    }

    private void toggleTour() {
        if (isThisTourRunning()) {
            stopService(new Intent(this, TourForegroundService.class));
            btnToggle.setText(R.string.tour_detail_start);
            Toast.makeText(this, R.string.tour_detail_finished, Toast.LENGTH_SHORT).show();
            maybeAskTourReview();
            return;
        }
        if (tourDao.countStops(tourId) == 0) {
            Toast.makeText(this, R.string.tour_detail_no_stops, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, TourForegroundService.class);
        intent.setAction(TourForegroundService.ACTION_START);
        intent.putExtra(Constants.EXTRA_TOUR_ID, tourId);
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
