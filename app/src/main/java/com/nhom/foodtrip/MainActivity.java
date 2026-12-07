package com.nhom.foodtrip;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.nhom.foodtrip.auth.ProfileFragment;
import com.nhom.foodtrip.receiver.NetworkChangeReceiver;
import com.nhom.foodtrip.restaurant.DestinationFragment;
import com.nhom.foodtrip.restaurant.HomeFragment;
import com.nhom.foodtrip.tour.TourFragment;

/**
 * Màn hình chính với BottomNavigationView 4 tab.
 * Mỗi tab là 1 Fragment; dùng add + show/hide để GIỮ trạng thái khi chuyển tab
 * (không tạo lại Fragment, không mất vị trí cuộn).
 */
public class MainActivity extends AppCompatActivity {
    private static final String KEY_SELECTED_TAB = "selected_tab";
    /** Extra tùy chọn: mở thẳng 1 tab (giá trị là id menu, vd R.id.nav_profile). */
    public static final String EXTRA_START_TAB = "extra_start_tab";

    private BottomNavigationView bottomNav;
    private TextView tvOfflineBanner;
    private NetworkChangeReceiver networkReceiver;

    public static void start(Context context) {
        Intent intent = new Intent(context, MainActivity.class);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Toolbar chung làm ActionBar -> có chỗ hiện Options Menu (⋮)
        MaterialToolbar toolbar = findViewById(R.id.main_toolbar);
        setSupportActionBar(toolbar);

        bottomNav = findViewById(R.id.bottom_nav);
        tvOfflineBanner = findViewById(R.id.tv_offline_banner);
        tvOfflineBanner.setText(R.string.common_offline);

        bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });

        int tab = R.id.nav_home;
        if (savedInstanceState != null) {
            tab = savedInstanceState.getInt(KEY_SELECTED_TAB, R.id.nav_home);
        } else if (getIntent() != null) {
            tab = getIntent().getIntExtra(EXTRA_START_TAB, R.id.nav_home);
        }
        bottomNav.setSelectedItemId(tab); // gọi listener -> showTab(tab)

        // Receiver theo dõi mạng: hiện/ẩn banner "Mất kết nối"
        networkReceiver = new NetworkChangeReceiver(connected ->
                tvOfflineBanner.setVisibility(connected ? View.GONE : View.VISIBLE));
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Đăng ký ĐỘNG theo vòng đời: onStart đăng ký, onStop hủy -> không rò rỉ receiver
        ContextCompat.registerReceiver(this, networkReceiver,
                new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onStop() {
        unregisterReceiver(networkReceiver);
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_SELECTED_TAB, bottomNav.getSelectedItemId());
    }

    /** Hiện Fragment của tab được chọn, ẩn các tab khác. */
    private void showTab(int itemId) {
        FragmentManager fm = getSupportFragmentManager();
        String tag = "tab_" + itemId;
        FragmentTransaction tx = fm.beginTransaction();

        for (Fragment f : fm.getFragments()) {
            if (f.getTag() != null && f.getTag().startsWith("tab_")) {
                tx.hide(f);
            }
        }
        Fragment target = fm.findFragmentByTag(tag);
        if (target == null) {
            target = createTab(itemId);
            tx.add(R.id.main_container, target, tag);
        } else {
            tx.show(target);
        }
        tx.commit();
    }

    private Fragment createTab(int itemId) {
        if (itemId == R.id.nav_explore) return new DestinationFragment();
        if (itemId == R.id.nav_tour) return new TourFragment();
        if (itemId == R.id.nav_profile) return new ProfileFragment();
        return new HomeFragment();
    }
}
