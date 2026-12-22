package com.nhom.foodtrip.tour;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.TourDao;
import com.nhom.foodtrip.model.Tour;
import com.nhom.foodtrip.util.Constants;
import com.nhom.foodtrip.util.SessionManager;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * (Phần C) Tab Lịch trình: danh sách các chuyến food tour của tôi.
 * - FAB tạo chuyến mới bằng AlertDialog (tên + DatePickerDialog chọn ngày).
 * - Vuốt để xóa, có Snackbar "Hoàn tác" (ItemTouchHelper).
 */
public class TourFragment extends Fragment {
    private TourDao tourDao;
    private TourAdapter adapter;
    private TextView tvEmpty;
    private RecyclerView rvTours;
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tour, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        tourDao = new TourDao(requireContext());
        root = view.findViewById(R.id.tour_root);
        tvEmpty = view.findViewById(R.id.tv_empty);
        rvTours = view.findViewById(R.id.rv_tours);
        FloatingActionButton fab = view.findViewById(R.id.fab_add_tour);

        adapter = new TourAdapter(tourDao, tour -> {
            Intent intent = new Intent(requireContext(), TourDetailActivity.class);
            intent.putExtra(Constants.EXTRA_TOUR_ID, tour.getId());
            startActivity(intent);
        });
        rvTours.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTours.setAdapter(adapter);
        attachSwipeToDelete();

        fab.setOnClickListener(v -> {
            if (!SessionManager.getInstance(requireContext()).isLoggedIn()) {
                Toast.makeText(requireContext(), R.string.tour_login_required, Toast.LENGTH_SHORT).show();
                return;
            }
            showCreateDialog();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadTours(); // nạp lại khi quay về từ màn hình chi tiết (số điểm dừng có thể đổi)
    }

    /**
     * MainActivity dùng add + show/hide nên khi chuyển tab, onResume KHÔNG được gọi lại;
     * onHiddenChanged(false) là lúc tab này hiện lại -> nạp lại dữ liệu.
     */
    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) loadTours();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (rvTours != null) rvTours.setAdapter(null);
    }

    private void loadTours() {
        if (adapter == null) return;
        long userId = SessionManager.getInstance(requireContext()).getCurrentUserId();
        List<Tour> tours = userId > 0 ? tourDao.getByUser(userId) : new java.util.ArrayList<>();
        adapter.setItems(tours);
        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = adapter.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvTours.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // ===== Tạo chuyến mới =====

    private void showCreateDialog() {
        View content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_tour_create, null);
        TextInputLayout tilName = content.findViewById(R.id.til_tour_name);
        TextInputEditText etName = content.findViewById(R.id.et_tour_name);
        MaterialButton btnDate = content.findViewById(R.id.btn_tour_date);

        // Ngày mặc định là hôm nay; lưu vào Calendar để DatePickerDialog đọc/ghi
        final Calendar picked = Calendar.getInstance();
        final SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        btnDate.setText(getString(R.string.tour_create_date_label, fmt.format(picked.getTime())));
        btnDate.setOnClickListener(v -> new DatePickerDialog(requireContext(),
                (picker, year, month, day) -> {
                    picked.set(year, month, day);
                    btnDate.setText(getString(R.string.tour_create_date_label, fmt.format(picked.getTime())));
                },
                picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH))
                .show());

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.tour_create)
                .setView(content)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_save, null) // gán listener sau để kiểm soát việc đóng
                .create();
        dialog.show();

        // Ghi đè nút Lưu: nếu dữ liệu sai thì giữ dialog mở (mặc định bấm nút sẽ tự đóng)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText() != null ? etName.getText().toString().trim() : "";
            if (name.isEmpty()) {
                tilName.setError(getString(R.string.tour_create_name_error));
                return;
            }
            // Chuẩn hóa về 00:00 của ngày đã chọn để so sánh/hiển thị ngày cho gọn
            Calendar day = (Calendar) picked.clone();
            day.set(Calendar.HOUR_OF_DAY, 0);
            day.set(Calendar.MINUTE, 0);
            day.set(Calendar.SECOND, 0);
            day.set(Calendar.MILLISECOND, 0);

            Tour tour = new Tour();
            tour.setUserId(SessionManager.getInstance(requireContext()).getCurrentUserId());
            tour.setName(name);
            tour.setTourDate(day.getTimeInMillis());
            tourDao.insert(tour);

            Toast.makeText(requireContext(), R.string.tour_created, Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            loadTours();
        });
    }

    // ===== Vuốt để xóa + Hoàn tác =====

    private void attachSwipeToDelete() {
        ItemTouchHelper.SimpleCallback callback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false; // không hỗ trợ kéo thả đổi chỗ
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                deleteWithUndo(position);
            }
        };
        new ItemTouchHelper(callback).attachToRecyclerView(rvTours);
    }

    /**
     * Gỡ dòng khỏi danh sách NGAY nhưng CHƯA xóa trong DB. Chỉ khi Snackbar tắt mà người dùng
     * không bấm "Hoàn tác" mới xóa thật (kèm hủy báo thức, xóa điểm dừng nhờ CASCADE).
     */
    private void deleteWithUndo(int position) {
        Tour removed = adapter.removeAt(position);
        updateEmptyState();

        Snackbar.make(root, R.string.tour_deleted, Snackbar.LENGTH_LONG)
                .setAction(R.string.tour_undo, v -> {
                    adapter.insertAt(position, removed);
                    updateEmptyState();
                })
                .addCallback(new Snackbar.Callback() {
                    @Override
                    public void onDismissed(Snackbar sb, int event) {
                        if (event != DISMISS_EVENT_ACTION) {
                            tourDao.delete(removed.getId());
                        }
                    }
                })
                .show();
    }
}
