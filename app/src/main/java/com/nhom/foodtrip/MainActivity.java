package com.nhom.foodtrip;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.snackbar.Snackbar;
import com.nhom.foodtrip.auth.AboutDialog;
import com.nhom.foodtrip.auth.LogoutHelper;
import com.nhom.foodtrip.auth.ProfileFragment;
import com.nhom.foodtrip.auth.SettingsActivity;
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

    // === A: theo dõi mạng ===
    private TextView tvOfflineBanner;
    private NetworkChangeReceiver networkReceiver;
    /** Trạng thái mạng lần trước (null = chưa biết) – để chỉ báo "có mạng lại" khi vừa mất rồi có. */
    private Boolean lastConnected = null;
    // === A: hết ===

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

        // === A: theo dõi mạng ===
        tvOfflineBanner = findViewById(R.id.tv_offline_banner);
        tvOfflineBanner.setText(R.string.auth_offline_banner);
        // Tạo receiver kèm callback; receiver chỉ báo "có/không có mạng", Activity tự cập nhật UI
        networkReceiver = new NetworkChangeReceiver(this::onNetworkChanged);
        // === A: hết ===
    }

    // === A: đăng ký / hủy BroadcastReceiver ĐỘNG theo vòng đời ===
    /**
     * onStart: màn hình bắt đầu hiển thị -> đăng ký nghe CONNECTIVITY_ACTION.
     * (Không khai báo trong Manifest được vì từ Android 7 receiver tĩnh không còn nhận
     * action này – xem giải thích chi tiết trong NetworkChangeReceiver.)
     */
    @Override
    protected void onStart() {
        super.onStart();
        ContextCompat.registerReceiver(this, networkReceiver,
                new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        // Cập nhật ngay trạng thái hiện tại (không phải chờ broadcast đầu tiên)
        onNetworkChanged(NetworkChangeReceiver.isConnected(this));
    }

    /** onStop: màn hình bị che/ẩn -> PHẢI hủy đăng ký, nếu không sẽ rò rỉ receiver. */
    @Override
    protected void onStop() {
        unregisterReceiver(networkReceiver);
        super.onStop();
    }

    /** Mất mạng -> hiện banner; có mạng lại -> ẩn banner + Snackbar báo. */
    private void onNetworkChanged(boolean connected) {
        tvOfflineBanner.setVisibility(connected ? View.GONE : View.VISIBLE);
        if (connected && Boolean.FALSE.equals(lastConnected)) {
            Snackbar.make(findViewById(R.id.main_container), R.string.auth_back_online,
                            Snackbar.LENGTH_SHORT)
                    .setAnchorView(bottomNav) // hiện phía trên thanh điều hướng dưới
                    .show();
        }
        lastConnected = connected;
    }
    // === A: hết ===

    // === A: Options Menu (⋮) trên toolbar ===
    /** Tạo menu: nạp (inflate) file res/menu/menu_auth_main.xml vào toolbar. */
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_auth_main, menu);
        return true;
    }

    /** Xử lý khi bấm 1 mục trong menu ⋮. Trả về true = đã xử lý xong. */
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_auth_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_auth_about) {
            AboutDialog.show(this);
            return true;
        } else if (id == R.id.action_auth_logout) {
            // AlertDialog xác nhận -> logout() -> LoginActivity với NEW_TASK | CLEAR_TASK
            LogoutHelper.confirmLogout(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
    // === A: hết ===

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
