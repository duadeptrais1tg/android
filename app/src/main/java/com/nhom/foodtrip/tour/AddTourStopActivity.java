package com.nhom.foodtrip.tour;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class AddTourStopActivity extends AppCompatActivity {
    private TourDao tourDao;
    private final List<Tour> tours = new ArrayList<>();
    private final List<Restaurant> allRestaurants = new ArrayList<>();
    private final List<Restaurant> restaurants = new ArrayList<>();
    private long fixedRestaurantId = -1;
    private Restaurant fixedRestaurant;

    private Spinner spinnerTour;
    private Spinner spinnerRestaurant;
    private MaterialButton btnPickDate;
    private MaterialButton btnPickTime;
    private TextView tvTimeError;
    private TextInputEditText etNote;
    private Calendar pickedDate;
    private int pickedHour = -1;
    private int pickedMinute = -1;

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
        btnPickDate = findViewById(R.id.btn_pick_date);
        btnPickTime = findViewById(R.id.btn_pick_time);
        tvTimeError = findViewById(R.id.tv_time_error);
        etNote = findViewById(R.id.et_note);

        fixedRestaurantId = getIntent().getLongExtra(Constants.EXTRA_RESTAURANT_ID, -1);
        setupRestaurantChooser();
        setupTourSpinner();
        updateDateButton();
        updateTimeButton();

        btnPickDate.setOnClickListener(v -> showDatePicker());
        btnPickTime.setOnClickListener(v -> showTimePicker());
        findViewById(R.id.btn_save).setOnClickListener(v -> onSaveClicked());
    }

    private void setupRestaurantChooser() {
        RestaurantDao restaurantDao = new RestaurantDao(this);
        TextView tvFixed = findViewById(R.id.tv_restaurant_fixed);
        if (fixedRestaurantId >= 0) {
            fixedRestaurant = restaurantDao.getById(fixedRestaurantId);
            tvFixed.setText(fixedRestaurant != null ? fixedRestaurant.getName() : getString(R.string.tour_unknown_restaurant));
            tvFixed.setVisibility(View.VISIBLE);
            return;
        }
        allRestaurants.addAll(restaurantDao.getAll());
        spinnerRestaurant.setVisibility(View.VISIBLE);
        refreshRestaurants();
    }

    private void refreshRestaurants() {
        if (fixedRestaurantId >= 0) return;
        long selectedId = resolveRestaurantId();
        restaurants.clear();
        if (pickedHour >= 0) {
            for (Restaurant r : allRestaurants) {
                if (r.isOpenAt(pickedHour, pickedMinute)) restaurants.add(r);
            }
        }
        List<String> names = new ArrayList<>();
        int selection = 0;
        for (int i = 0; i < restaurants.size(); i++) {
            names.add(restaurants.get(i).getName());
            if (restaurants.get(i).getId() == selectedId) selection = i;
        }
        if (pickedHour < 0) names.add(getString(R.string.tour_add_stop_pick_time_first));
        else if (names.isEmpty()) names.add(getString(R.string.tour_add_stop_none_open));
        spinnerRestaurant.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
        spinnerRestaurant.setSelection(selection);
        spinnerRestaurant.setEnabled(!restaurants.isEmpty());
    }

    private String sessionOf(int hour) {
        if (hour >= 5 && hour < 11) return getString(R.string.tour_session_morning);
        if (hour >= 11 && hour < 14) return getString(R.string.tour_session_noon);
        if (hour >= 14 && hour < 18) return getString(R.string.tour_session_afternoon);
        return getString(R.string.tour_session_evening);
    }

    private void setupTourSpinner() {
        long userId = SessionManager.getInstance(this).getCurrentUserId();
        if (userId > 0) tours.addAll(tourDao.getByUser(userId));

        List<String> names = new ArrayList<>();
        for (Tour t : tours) names.add(t.getName());
        spinnerTour.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));

        boolean noTour = tours.isEmpty();
        spinnerTour.setVisibility(noTour ? View.GONE : View.VISIBLE);
        findViewById(R.id.tv_no_tour).setVisibility(noTour ? View.VISIBLE : View.GONE);

        long preselect = getIntent().getLongExtra(Constants.EXTRA_TOUR_ID, -1);
        for (int i = 0; i < tours.size(); i++) {
            if (tours.get(i).getId() == preselect) {
                spinnerTour.setSelection(i);
                break;
            }
        }
        spinnerTour.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateDateButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private Calendar visitDate() {
        if (pickedDate != null) return (Calendar) pickedDate.clone();
        Calendar c = Calendar.getInstance();
        int pos = spinnerTour.getSelectedItemPosition();
        if (pos >= 0 && pos < tours.size()) c.setTimeInMillis(tours.get(pos).getTourDate());
        return c;
    }

    private void showDatePicker() {
        Calendar c = visitDate();
        new DatePickerDialog(this, (picker, year, month, day) -> {
            pickedDate = Calendar.getInstance();
            pickedDate.set(year, month, day, 0, 0, 0);
            pickedDate.set(Calendar.MILLISECOND, 0);
            updateDateButton();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateButton() {
        String value = new SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).format(visitDate().getTime());
        btnPickDate.setText(getString(R.string.tour_add_stop_date_label, value));
    }

    private void showTimePicker() {
        Calendar now = Calendar.getInstance();
        int h = pickedHour >= 0 ? pickedHour : now.get(Calendar.HOUR_OF_DAY);
        int m = pickedMinute >= 0 ? pickedMinute : now.get(Calendar.MINUTE);
        new TimePickerDialog(this, (picker, hour, minute) -> {
            pickedHour = hour;
            pickedMinute = minute;
            tvTimeError.setVisibility(View.GONE);
            updateTimeButton();
            refreshRestaurants();
            if (fixedRestaurant != null && !fixedRestaurant.isOpenAt(hour, minute)) {
                Toast.makeText(this, R.string.tour_add_stop_closed, Toast.LENGTH_SHORT).show();
            }
        }, h, m, true).show();
    }

    private void updateTimeButton() {
        String value = pickedHour >= 0
                ? String.format(Locale.getDefault(), "%02d:%02d (%s)", pickedHour, pickedMinute, sessionOf(pickedHour))
                : getString(R.string.tour_add_stop_time_not_set);
        btnPickTime.setText(getString(R.string.tour_add_stop_time_label, value));
    }

    private void onSaveClicked() {
        if (tours.isEmpty()) {
            Toast.makeText(this, R.string.tour_add_stop_no_tour, Toast.LENGTH_SHORT).show();
            return;
        }
        if (pickedHour < 0) {
            tvTimeError.setVisibility(View.VISIBLE);
            return;
        }
        if (resolveRestaurantId() < 0) {
            Toast.makeText(this, R.string.tour_add_stop_none_open, Toast.LENGTH_SHORT).show();
            return;
        }
        if (fixedRestaurant != null && !fixedRestaurant.isOpenAt(pickedHour, pickedMinute)) {
            Toast.makeText(this, R.string.tour_add_stop_closed, Toast.LENGTH_SHORT).show();
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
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

    private void saveStop() {
        Tour tour = tours.get(spinnerTour.getSelectedItemPosition());

        Calendar visit = visitDate();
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
