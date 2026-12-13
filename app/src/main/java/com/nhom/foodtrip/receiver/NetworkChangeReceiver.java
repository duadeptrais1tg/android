package com.nhom.foodtrip.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/*
 * (Phần A) BROADCAST RECEIVER theo dõi thay đổi kết nối mạng.
 *
 * ── Vì sao phải ĐĂNG KÝ ĐỘNG (trong code) mà không khai báo tĩnh trong Manifest? ──
 *  • Từ Android 7.0 (API 24), app nhắm tới API 24+ KHÔNG còn nhận broadcast
 *    ConnectivityManager.CONNECTIVITY_ACTION qua receiver khai báo trong Manifest
 *    (để tiết kiệm pin – tránh đánh thức hàng loạt app mỗi khi đổi mạng).
 *    Android 8.0 (API 26) còn cấm tiếp phần lớn broadcast ngầm định khác.
 *  • Chỉ receiver đăng ký ĐỘNG bằng registerReceiver() lúc app đang chạy mới nhận được.
 *    MainActivity đăng ký trong onStart() và hủy trong onStop() -> chỉ nghe khi màn hình
 *    đang hiển thị, không rò rỉ receiver.
 *  • CONNECTIVITY_ACTION đã bị DEPRECATED (API 28) – vẫn chạy, dùng ở đây để minh họa
 *    Broadcast Receiver. Cách HIỆN ĐẠI là ConnectivityManager.NetworkCallback:
 *
 *    // ===== Code mẫu so sánh: NetworkCallback (không cần BroadcastReceiver) =====
 *    ConnectivityManager cm = context.getSystemService(ConnectivityManager.class);
 *    ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
 *        @Override public void onAvailable(Network network) {
 *            // CHẠY TRÊN LUỒNG NỀN -> cập nhật giao diện phải dùng runOnUiThread(...)
 *            runOnUiThread(() -> banner.setVisibility(View.GONE));
 *        }
 *        @Override public void onLost(Network network) {
 *            runOnUiThread(() -> banner.setVisibility(View.VISIBLE));
 *        }
 *    };
 *    cm.registerDefaultNetworkCallback(callback);   // trong onStart()
 *    cm.unregisterNetworkCallback(callback);        // trong onStop()
 *
 *    So sánh:
 *      BroadcastReceiver + CONNECTIVITY_ACTION      | NetworkCallback
 *      ---------------------------------------------+------------------------------------
 *      Deprecated từ API 28                         | Cách khuyến nghị hiện nay
 *      Nhận Intent chung, phải tự hỏi lại trạng thái| Gọi thẳng onAvailable / onLost
 *      onReceive chạy trên luồng chính (UI)         | Callback chạy trên luồng nền
 *      Không cần quyền gì thêm                      | Cần quyền ACCESS_NETWORK_STATE
 *    (Manifest đã có ACCESS_NETWORK_STATE, dùng cho isConnected() bên dưới.)
 */
public class NetworkChangeReceiver extends BroadcastReceiver {

    /** Callback báo cho màn hình biết đang có mạng hay không. */
    public interface Listener {
        void onNetworkChanged(boolean connected);
    }

    private Listener listener;

    /** Constructor rỗng: bắt buộc vì receiver được khai báo trong Manifest. */
    public NetworkChangeReceiver() {
    }

    public NetworkChangeReceiver(Listener listener) {
        this.listener = listener;
    }

    /**
     * Hệ thống gọi hàm này (trên LUỒNG CHÍNH) mỗi khi trạng thái mạng thay đổi,
     * và gọi ngay 1 lần lúc vừa đăng ký (CONNECTIVITY_ACTION là "sticky broadcast").
     * Phải xử lý NHANH – không làm việc nặng trong onReceive.
     */
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ConnectivityManager.CONNECTIVITY_ACTION.equals(intent.getAction())) return;
        if (listener != null) {
            listener.onNetworkChanged(isConnected(context));
        }
    }

    /**
     * Kiểm tra máy có kết nối Internet không (Wi-Fi, 4G...).
     * getActiveNetwork + NetworkCapabilities: cách kiểm tra hiện đại (API 23+, minSdk app = 24).
     */
    public static boolean isConnected(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
