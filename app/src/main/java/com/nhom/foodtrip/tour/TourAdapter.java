package com.nhom.foodtrip.tour;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.TourDao;
import com.nhom.foodtrip.model.Tour;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** (Phần C) Adapter danh sách các chuyến food tour trong tab Lịch trình. */
public class TourAdapter extends RecyclerView.Adapter<TourAdapter.TourHolder> {

    public interface Listener {
        void onTourClick(Tour tour);
    }

    private final TourDao tourDao;
    private final Listener listener;
    private final List<Tour> items = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

    public TourAdapter(TourDao tourDao, Listener listener) {
        this.tourDao = tourDao;
        this.listener = listener;
    }

    public void setItems(List<Tour> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    public Tour getItem(int position) {
        return items.get(position);
    }

    /** Gỡ tạm 1 dòng khỏi danh sách (khi vuốt xóa, chờ Snackbar Hoàn tác). */
    public Tour removeAt(int position) {
        Tour t = items.remove(position);
        notifyItemRemoved(position);
        return t;
    }

    /** Đưa dòng trở lại đúng vị trí cũ (khi bấm Hoàn tác). */
    public void insertAt(int position, Tour tour) {
        items.add(position, tour);
        notifyItemInserted(position);
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    @NonNull
    @Override
    public TourHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tour, parent, false);
        return new TourHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TourHolder h, int position) {
        Tour t = items.get(position);
        h.tvName.setText(t.getName());
        h.tvDate.setText(dateFormat.format(new Date(t.getTourDate())));
        int stops = tourDao.countStops(t.getId());
        h.tvStops.setText(h.itemView.getContext().getResources()
                .getQuantityString(R.plurals.tour_item_stops, stops, stops));
        h.itemView.setOnClickListener(v -> listener.onTourClick(t));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class TourHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvDate;
        final TextView tvStops;

        TourHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_tour_name);
            tvDate = itemView.findViewById(R.id.tv_tour_date);
            tvStops = itemView.findViewById(R.id.tv_tour_stops);
        }
    }
}
