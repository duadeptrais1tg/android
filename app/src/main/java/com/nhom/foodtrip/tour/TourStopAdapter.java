package com.nhom.foodtrip.tour;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.RestaurantDao;
import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.model.TourStop;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TourStopAdapter extends RecyclerView.Adapter<TourStopAdapter.StopHolder> {

    public interface Listener {
        void onStopClick(TourStop stop);

        void onStopDelete(TourStop stop);

        void onStopDoneChanged(TourStop stop, boolean done);
    }

    private final Context context;
    private final Listener listener;
    private final RestaurantDao restaurantDao;
    private final List<TourStop> items = new ArrayList<>();
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm\ndd/MM", Locale.getDefault());

    public TourStopAdapter(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
        this.restaurantDao = new RestaurantDao(context);
    }

    public void setItems(List<TourStop> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StopHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tour_stop, parent, false);
        return new StopHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull StopHolder h, int position) {
        TourStop s = items.get(position);
        h.tvTime.setText(context.getString(R.string.tour_stop_time, timeFormat.format(new Date(s.getVisitTime()))));

        Restaurant r = restaurantDao.getById(s.getRestaurantId());
        h.tvRestaurant.setText(r != null ? r.getName() : context.getString(R.string.tour_unknown_restaurant));
        int flags = h.tvRestaurant.getPaintFlags();
        h.tvRestaurant.setPaintFlags(s.isDone() ? flags | Paint.STRIKE_THRU_TEXT_FLAG : flags & ~Paint.STRIKE_THRU_TEXT_FLAG);

        boolean hasNote = s.getNote() != null && !s.getNote().trim().isEmpty();
        h.tvNote.setVisibility(hasNote ? View.VISIBLE : View.GONE);
        h.tvNote.setText(s.getNote());

        h.cbDone.setOnCheckedChangeListener(null);
        h.cbDone.setChecked(s.isDone());
        h.cbDone.setOnCheckedChangeListener((b, checked) -> listener.onStopDoneChanged(s, checked));

        h.itemView.setOnClickListener(v -> listener.onStopClick(s));
        h.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(context, v);
            popup.getMenuInflater().inflate(R.menu.menu_tour_stop, popup.getMenu());
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.action_stop_delete) {
                    listener.onStopDelete(s);
                    return true;
                }
                return false;
            });
            popup.show();
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class StopHolder extends RecyclerView.ViewHolder {
        final CheckBox cbDone;
        final TextView tvTime;
        final TextView tvRestaurant;
        final TextView tvNote;
        final ImageButton btnMore;

        StopHolder(@NonNull View itemView) {
            super(itemView);
            cbDone = itemView.findViewById(R.id.cb_stop_done);
            tvTime = itemView.findViewById(R.id.tv_stop_time);
            tvRestaurant = itemView.findViewById(R.id.tv_stop_restaurant);
            tvNote = itemView.findViewById(R.id.tv_stop_note);
            btnMore = itemView.findViewById(R.id.btn_stop_more);
        }
    }
}
