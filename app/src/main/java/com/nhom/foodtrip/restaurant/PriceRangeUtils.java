package com.nhom.foodtrip.restaurant;

import android.content.Context;

import androidx.annotation.Nullable;

import com.nhom.foodtrip.R;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * (Phần B) Tiện ích phân tích chuỗi khoảng giá (price_range) của quán ăn để lọc theo mức ngân sách.
 * Hỗ trợ nhiều cách ghi giá thực tế tại Việt Nam:
 *  - "25.000đ - 38.000đ", "45,000 - 85,000 VNĐ"
 *  - "35k - 65k", "50.000đ"
 */
final class PriceRangeUtils {

    static final int BRACKET_ALL = 0;
    static final int BRACKET_UNDER_40K = 1;
    static final int BRACKET_40K_TO_80K = 2;
    static final int BRACKET_OVER_80K = 3;

    private static final long THRESHOLD_LOW = 40_000L;
    private static final long THRESHOLD_HIGH = 80_000L;

    // Bắt cụm chữ số có dấu chấm/phẩy ngăn cách hàng nghìn và hậu tố k/K tùy chọn
    private static final Pattern PRICE_TOKEN_PATTERN =
            Pattern.compile("(\\d+(?:[.,]\\d{3})*|\\d+)\\s*([kK])?");

    private PriceRangeUtils() {
    }

    /** Danh sách nhãn hiển thị cho Spinner chọn mức giá ở HomeFragment & FoodWheelDialog. */
    static String[] getBracketLabels(Context context) {
        return new String[]{
                context.getString(R.string.rest_price_all),
                context.getString(R.string.rest_price_under_40k),
                context.getString(R.string.rest_price_40k_to_80k),
                context.getString(R.string.rest_price_over_80k)
        };
    }

    /**
     * Kiểm tra chuỗi price_range có nằm trong (hoặc giao với) khung giá người dùng chọn không.
     * Ví dụ quán "35.000đ - 65.000đ" có món 35k và món 65k nên khớp cả "Dưới 40.000đ" lẫn "40.000đ – 80.000đ".
     */
    static boolean matches(@Nullable String priceRange, int bracket) {
        if (bracket <= BRACKET_ALL) {
            return true;
        }
        long[] bounds = parseBounds(priceRange);
        if (bounds == null) {
            return false;
        }
        long min = bounds[0];
        long max = bounds[1];

        switch (bracket) {
            case BRACKET_UNDER_40K:
                return min < THRESHOLD_LOW;
            case BRACKET_40K_TO_80K:
                return max >= THRESHOLD_LOW && min <= THRESHOLD_HIGH;
            case BRACKET_OVER_80K:
                return max > THRESHOLD_HIGH;
            default:
                return true;
        }
    }

    /**
     * Trích xuất cặp [minVnd, maxVnd] từ chuỗi giá. Trả về null nếu chuỗi rỗng hoặc không có số.
     */
    @Nullable
    static long[] parseBounds(@Nullable String priceRange) {
        if (priceRange == null || priceRange.trim().isEmpty()) {
            return null;
        }
        Matcher matcher = PRICE_TOKEN_PATTERN.matcher(priceRange);
        List<Long> values = new ArrayList<>(2);

        while (matcher.find()) {
            String rawDigits = matcher.group(1);
            String kSuffix = matcher.group(2);
            if (rawDigits == null) continue;

            String cleanDigits = rawDigits.replace(".", "").replace(",", "");
            try {
                long val = Long.parseLong(cleanDigits);
                // Nếu viết tắt kiểu "35k" hoặc số nhỏ < 1000 (VD "35 - 70k") thì quy đổi sang nghìn đồng
                if ((kSuffix != null && !kSuffix.isEmpty()) || (val > 0 && val < 1000)) {
                    val *= 1000L;
                }
                if (val > 0) {
                    values.add(val);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        if (values.isEmpty()) {
            return null;
        }
        long min = values.get(0);
        long max = values.get(0);
        for (long v : values) {
            if (v < min) min = v;
            if (v > max) max = v;
        }
        return new long[]{min, max};
    }
}
