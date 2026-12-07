package com.nhom.foodtrip.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.nhom.foodtrip.R;

/**
 * Tiện ích hiển thị ảnh dùng chung cho cả nhóm.
 * Cột "image" trong CSDL có 2 dạng:
 *  - Bắt đầu bằng "content://" hoặc "file://": ảnh người dùng chọn từ máy.
 *  - Còn lại: TÊN drawable của dữ liệu mẫu (vd "pho_bo" -> R.drawable.pho_bo).
 */
public final class ImageUtils {
    private ImageUtils() {
    }

    /** true nếu chuỗi là ảnh do người dùng chọn (URI). */
    public static boolean isUserImage(String image) {
        return image != null && (image.startsWith("content://") || image.startsWith("file://"));
    }

    /** Hiển thị ảnh vào ImageView cho MỌI trường hợp (URI, tên drawable, rỗng). */
    public static void load(Context context, String image, ImageView imageView) {
        if (image == null || image.trim().isEmpty()) {
            Glide.with(context).clear(imageView);
            imageView.setImageResource(R.drawable.ic_image_placeholder);
            return;
        }
        if (isUserImage(image)) {
            // Glide tự đọc nội dung từ ContentResolver, chạy nền, có cache
            Glide.with(context)
                    .load(Uri.parse(image))
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .centerCrop()
                    .into(imageView);
            return;
        }
        // Tra tên drawable -> id tài nguyên; 0 nghĩa là không tồn tại
        int resId = context.getResources().getIdentifier(image, "drawable", context.getPackageName());
        if (resId == 0) {
            Glide.with(context).clear(imageView);
            imageView.setImageResource(R.drawable.ic_image_placeholder);
        } else {
            Glide.with(context)
                    .load(resId)
                    .placeholder(R.drawable.ic_image_placeholder)
                    .centerCrop()
                    .into(imageView);
        }
    }

    /**
     * Giữ quyền đọc lâu dài cho URI chọn bằng ACTION_OPEN_DOCUMENT,
     * để sau khi khởi động lại app vẫn đọc được ảnh đã lưu trong CSDL.
     */
    public static void persistReadPermission(Context context, Uri uri) {
        try {
            context.getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // URI không hỗ trợ quyền lâu dài (vd từ Photo Picker cũ) – vẫn dùng được trong phiên hiện tại
        }
    }
}
