package com.nhom.foodtrip.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.nhom.foodtrip.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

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

    /** Thư mục con trong bộ nhớ trong (filesDir) chứa ảnh người dùng chọn. */
    private static final String IMAGE_DIR = "images";
    private static final String TAG = "ImageUtils";

    /**
     * Sao chép ảnh người dùng chọn (content://... từ GetContent / thư viện ảnh)
     * vào bộ nhớ trong của app: /data/data/com.nhom.foodtrip/files/images/.
     *
     * VÌ SAO cần sao chép: URI từ GetContent chỉ được cấp quyền đọc TẠM THỜI;
     * khởi động lại app hoặc người dùng xóa ảnh gốc thì URI đó không đọc được nữa.
     * Bản sao trong filesDir thuộc riêng app, luôn đọc được, không cần quyền gì.
     *
     * Lưu ý: là thao tác đọc/ghi file. Ảnh điện thoại vài MB copy rất nhanh nên đồ án
     * cho phép gọi trực tiếp; nếu muốn chuẩn hơn thì gọi trong 1 luồng nền.
     *
     * @return chuỗi "file:///..." để lưu vào cột image/avatar_uri
     *         (ImageUtils.load hiểu được), hoặc null nếu sao chép lỗi.
     */
    public static String copyToInternalStorage(Context context, Uri source) {
        if (source == null) return null;
        File dir = new File(context.getFilesDir(), IMAGE_DIR);
        if (!dir.exists() && !dir.mkdirs()) return null;

        // Tên file ngẫu nhiên để không ghi đè ảnh cũ (và Glide không dùng nhầm cache cũ)
        File dest = new File(dir, "img_" + UUID.randomUUID() + ".jpg");
        try (InputStream in = context.getContentResolver().openInputStream(source);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) return null;
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return Uri.fromFile(dest).toString(); // "file:///data/user/0/..."
        } catch (IOException | SecurityException e) {
            Log.e(TAG, "Không sao chép được ảnh", e);
            //noinspection ResultOfMethodCallIgnored
            dest.delete();
            return null;
        }
    }

    /**
     * Xóa file ảnh nếu nó do copyToInternalStorage tạo ra (dùng khi thay ảnh mới hoặc xóa bản ghi).
     * Ảnh drawable mẫu hay URI bên ngoài thì bỏ qua.
     */
    public static void deleteInternalImage(Context context, String image) {
        if (image == null || !image.startsWith("file://")) return;
        String path = Uri.parse(image).getPath();
        if (path == null) return;
        File file = new File(path);
        File dir = new File(context.getFilesDir(), IMAGE_DIR);
        // Chỉ xóa file nằm trong thư mục images của app
        if (dir.equals(file.getParentFile())) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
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
