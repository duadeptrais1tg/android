package com.nhom.foodtrip.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * (Phần A) Nhận broadcast thay đổi mạng. MainActivity đăng ký động.
 * KHUNG – phần A cài đặt kiểm tra trạng thái mạng thật.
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

    @Override
    public void onReceive(Context context, Intent intent) {
        // TODO phần A
    }
}
