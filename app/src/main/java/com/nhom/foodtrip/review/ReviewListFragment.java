package com.nhom.foodtrip.review;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.util.Constants;

/** (Phần C) Danh sách đánh giá của 1 quán (B nhúng vào trang chi tiết). KHUNG. */
public class ReviewListFragment extends Fragment {

    /** HỢP ĐỒNG: tạo fragment cho quán restaurantId. */
    public static ReviewListFragment newInstance(long restaurantId) {
        ReviewListFragment f = new ReviewListFragment();
        Bundle args = new Bundle();
        args.putLong(Constants.EXTRA_RESTAURANT_ID, restaurantId);
        f.setArguments(args);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_placeholder, container, false);
    }
}
