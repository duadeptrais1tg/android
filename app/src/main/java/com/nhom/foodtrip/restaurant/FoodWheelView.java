package com.nhom.foodtrip.restaurant;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.model.Restaurant;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * (Phần B) Custom View vẽ & quay hiệu ứng "Vòng quay ẩm thực".
 * Kiến thức Android thể hiện (phục vụ vấn đáp):
 *  - Kế thừa View, override onMeasure() giữ tỉ lệ hình vuông và onDraw(Canvas) vẽ đồ họa 2D.
 *  - Dùng Canvas.drawArc(), Canvas.rotate(), Path vẽ các múi quạt, tâm vòng quay và kim chỉ ở đỉnh 12h.
 *  - Dùng ValueAnimator + DecelerateInterpolator tạo chuyển động quay nhanh rồi giảm tốc mượt mà,
 *    tính toán chính xác góc dừng để múi trúng thưởng nằm ngay dưới kim chỉ (270 độ trên hệ tọa độ Canvas).
 */
public class FoodWheelView extends View {

    public interface OnSpinFinishedListener {
        void onSpinFinished(@NonNull Restaurant winner);
    }

    // Bảng màu ấm áp chủ đề ẩm thực cho các múi vòng quay
    private static final int[] SLICE_COLORS = new int[]{
            0xFFE8580C, // Cam chủ đạo FoodTrip
            0xFFF59E0B, // Vàng nghệ
            0xFF2E7D32, // Xanh lá
            0xFF00897B, // Xanh ngọc
            0xFF1E88E5, // Xanh dương
            0xFF8E24AA, // Tím
            0xFFD81B60, // Hồng đậm
            0xFF6D4C41  // Nâu cà phê
    };

    private final List<Restaurant> items = new ArrayList<>();
    private final Random random = new Random();

    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint slicePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointerStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint sliceTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint centerTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    private final RectF wheelRect = new RectF();
    private final Path pointerPath = new Path();

    private float currentRotation = 0f;
    private boolean spinning = false;
    private ValueAnimator spinAnimator;

    public FoodWheelView(Context context) {
        super(context);
        init();
    }

    public FoodWheelView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public FoodWheelView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        rimPaint.setStyle(Paint.Style.FILL);
        rimPaint.setColor(0xFF5D2506);

        slicePaint.setStyle(Paint.Style.FILL);

        dividerPaint.setStyle(Paint.Style.STROKE);
        dividerPaint.setColor(Color.WHITE);
        dividerPaint.setStrokeWidth(dp(1.8f));

        hubPaint.setStyle(Paint.Style.FILL);

        pointerFillPaint.setStyle(Paint.Style.FILL);
        pointerFillPaint.setColor(0xFFD32F2F);

        pointerStrokePaint.setStyle(Paint.Style.STROKE);
        pointerStrokePaint.setColor(Color.WHITE);
        pointerStrokePaint.setStrokeWidth(dp(2f));
        pointerStrokePaint.setStrokeJoin(Paint.Join.ROUND);

        sliceTextPaint.setColor(Color.WHITE);
        sliceTextPaint.setTextSize(sp(11.5f));
        sliceTextPaint.setFakeBoldText(true);
        sliceTextPaint.setShadowLayer(dp(1.5f), 0f, dp(0.8f), 0x66000000);

        centerTextPaint.setColor(0xFFE8580C);
        centerTextPaint.setTextSize(sp(11f));
        centerTextPaint.setFakeBoldText(true);
        centerTextPaint.setTextAlign(Paint.Align.CENTER);
    }

    /** Gán danh sách quán ăn lên các múi của vòng quay. */
    public void setItems(@Nullable List<Restaurant> restaurants) {
        cancelSpin();
        items.clear();
        if (restaurants != null) {
            items.addAll(restaurants);
        }
        currentRotation = 0f;
        invalidate();
    }

    public boolean isSpinning() {
        return spinning;
    }

    /**
     * Quay ngẫu nhiên 1 quán trong danh sách hiện tại với hiệu ứng giảm tốc 3 giây.
     */
    public void spin(@Nullable OnSpinFinishedListener listener) {
        if (spinning || items.isEmpty()) {
            return;
        }
        spinning = true;

        final int count = items.size();
        final int winnerIndex = random.nextInt(count);
        final Restaurant winner = items.get(winnerIndex);

        float sweep = 360f / count;
        // Tạo độ lệch nhỏ ngẫu nhiên trong phạm vi an toàn của múi để điểm dừng tự nhiên
        float jitter = (count > 1) ? (random.nextFloat() - 0.5f) * (sweep * 0.5f) : 0f;

        // Kim chỉ cố định ở đỉnh trên cùng (góc 270 độ theo hệ tọa độ Canvas).
        // Tâm múi winnerIndex nằm ở currentRotation + (winnerIndex + 0.5f) * sweep -> cần trùng với 270 độ.
        float targetMod = normalizeAngle(270f - (winnerIndex + 0.5f) * sweep + jitter);
        float startMod = normalizeAngle(currentRotation);
        float extraAngle = normalizeAngle(targetMod - startMod);
        float endRotation = currentRotation + 360f * 5f + extraAngle;

        spinAnimator = ValueAnimator.ofFloat(currentRotation, endRotation);
        spinAnimator.setDuration(3000L);
        spinAnimator.setInterpolator(new DecelerateInterpolator(2.2f));
        spinAnimator.addUpdateListener(animation -> {
            currentRotation = (float) animation.getAnimatedValue();
            invalidate();
        });
        spinAnimator.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled = false;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
                spinning = false;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                spinning = false;
                currentRotation = normalizeAngle(currentRotation);
                if (!cancelled && listener != null) {
                    listener.onSpinFinished(winner);
                }
            }
        });
        spinAnimator.start();
    }

    public void cancelSpin() {
        if (spinAnimator != null) {
            spinAnimator.cancel();
            spinAnimator = null;
        }
        spinning = false;
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelSpin();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int defaultSize = (int) dp(240f);
        int w = resolveSize(defaultSize, widthMeasureSpec);
        int h = resolveSize(defaultSize, heightMeasureSpec);
        int square = Math.min(w, h);
        setMeasuredDimension(square, square);
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float outerPadding = dp(10f);
        float outerRadius = Math.min(cx, cy) - outerPadding;
        if (outerRadius <= 0f) return;

        // 1. Vẽ viền ngoài vòng quay
        rimPaint.setColor(0xFF5D2506);
        canvas.drawCircle(cx, cy, outerRadius, rimPaint);

        float wheelRadius = outerRadius - dp(8f);
        wheelRect.set(cx - wheelRadius, cy - wheelRadius, cx + wheelRadius, cy + wheelRadius);

        // Nếu không có quán nào khớp bộ lọc -> vẽ mặt trống
        if (items.isEmpty()) {
            slicePaint.setColor(0xFFFFEDE4);
            canvas.drawCircle(cx, cy, wheelRadius, slicePaint);
            centerTextPaint.setColor(0xFF77574A);
            String emptyMsg = getContext().getString(R.string.rest_wheel_empty);
            canvas.drawText(emptyMsg, cx, cy + dp(4f), centerTextPaint);
            return;
        }

        // 2. Vẽ từng múi quạt (slice) và tên quán
        int count = items.size();
        float sweep = 360f / count;
        float hubRadius = wheelRadius * 0.21f;
        float maxTextWidth = wheelRadius - hubRadius - dp(16f);

        for (int i = 0; i < count; i++) {
            float startAngle = currentRotation + i * sweep;
            slicePaint.setColor(pickSliceColor(i, count));
            canvas.drawArc(wheelRect, startAngle, sweep, true, slicePaint);
            canvas.drawArc(wheelRect, startAngle, sweep, true, dividerPaint);

            // Vẽ tên quán rút gọn dọc theo đường phân giác của múi
            String rawName = items.get(i).getName() != null ? items.get(i).getName() : "";
            CharSequence label = TextUtils.ellipsize(
                    rawName, sliceTextPaint, Math.max(dp(40f), maxTextWidth), TextUtils.TruncateAt.END);

            float midAngle = startAngle + sweep / 2f;
            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(midAngle);
            Paint.FontMetrics fm = sliceTextPaint.getFontMetrics();
            float textY = -(fm.ascent + fm.descent) / 2f;
            canvas.drawText(label, 0, label.length(), hubRadius + dp(8f), textY, sliceTextPaint);
            canvas.restore();
        }

        // 3. Vẽ các chấm đèn trang trí quanh vành vòng quay
        hubPaint.setColor(0xFFFFE082);
        float dotOrbit = outerRadius - dp(4f);
        for (int d = 0; d < 16; d++) {
            double rad = Math.toRadians(d * 22.5);
            float dx = cx + (float) (Math.cos(rad) * dotOrbit);
            float dy = cy + (float) (Math.sin(rad) * dotOrbit);
            canvas.drawCircle(dx, dy, dp(2.1f), hubPaint);
        }

        // 4. Vẽ tâm vòng quay ở giữa
        hubPaint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, hubRadius, hubPaint);
        hubPaint.setColor(0xFFFFDBCB);
        canvas.drawCircle(cx, cy, hubRadius - dp(3f), hubPaint);

        centerTextPaint.setColor(0xFFE8580C);
        Paint.FontMetrics cfm = centerTextPaint.getFontMetrics();
        float centerTextY = cy - (cfm.ascent + cfm.descent) / 2f;
        canvas.drawText(getContext().getString(R.string.rest_wheel_center_label), cx, centerTextY, centerTextPaint);

        // 5. Vẽ kim chỉ tam giác cố định ở vị trí 12 giờ (trên đỉnh vòng quay)
        float pointerHalfW = dp(10f);
        float pointerTopY = cy - outerRadius - dp(5f);
        float pointerTipY = cy - wheelRadius + dp(12f);

        pointerPath.reset();
        pointerPath.moveTo(cx - pointerHalfW, pointerTopY);
        pointerPath.lineTo(cx + pointerHalfW, pointerTopY);
        pointerPath.lineTo(cx, pointerTipY);
        pointerPath.close();

        canvas.drawPath(pointerPath, pointerFillPaint);
        canvas.drawPath(pointerPath, pointerStrokePaint);
    }

    /** Chọn màu cho múi thứ i, đảm bảo múi cuối không trùng màu với múi đầu tiên (0). */
    private int pickSliceColor(int index, int total) {
        int colorIdx = index % SLICE_COLORS.length;
        if (total > 1 && index == total - 1 && colorIdx == 0) {
            colorIdx = 1;
        }
        return SLICE_COLORS[colorIdx];
    }

    private static float normalizeAngle(float angle) {
        float mod = angle % 360f;
        return mod < 0f ? mod + 360f : mod;
    }

    private float dp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private float sp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }
}
