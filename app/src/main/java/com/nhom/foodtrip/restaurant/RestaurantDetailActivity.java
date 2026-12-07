package com.nhom.foodtrip.restaurant;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.util.Constants;

/** (Phần B) Chi tiết quán. KHUNG – giữ nguyên chữ ký start(Context, long). */
public class RestaurantDetailActivity extends AppCompatActivity {

    /** HỢP ĐỒNG: các phần khác mở chi tiết quán qua hàm này. */
    public static void start(Context context, long restaurantId) {
        Intent intent = new Intent(context, RestaurantDetailActivity.class);
        intent.putExtra(Constants.EXTRA_RESTAURANT_ID, restaurantId);
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_placeholder);
    }
}
