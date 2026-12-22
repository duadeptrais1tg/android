package com.nhom.foodtrip.restaurant;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.nhom.foodtrip.R;
import com.nhom.foodtrip.db.DestinationDao;
import com.nhom.foodtrip.model.Destination;
import com.nhom.foodtrip.util.Constants;

import java.util.List;

/**
 * (Phần B) Tab Khám phá – Danh sách Điểm đến du lịch ẩm thực.
 * Kiến thức Android thể hiện:
 *  - ListView gắn với DestinationAdapter (extends BaseAdapter + ViewHolder).
 *  - ListView.setEmptyView(...) tự động hiển thị trạng thái rỗng khi danh sách trống.
 *  - ListView.setOnItemClickListener mở DestinationDetailActivity bằng Intent tường minh
 *    kèm khóa Constants.EXTRA_DESTINATION_ID.
 */
public class DestinationFragment extends Fragment {

    private DestinationDao destinationDao;
    private DestinationAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dest_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        destinationDao = new DestinationDao(requireContext());
        adapter = new DestinationAdapter(requireContext());

        ListView lvDestinations = view.findViewById(R.id.lv_destinations);
        TextView tvEmpty = view.findViewById(R.id.tv_dest_empty);

        // Gắn empty view chuẩn của AdapterView / ListView
        lvDestinations.setEmptyView(tvEmpty);
        lvDestinations.setAdapter(adapter);

        // Bấm vào 1 điểm đến -> mở màn hình chi tiết điểm đến
        lvDestinations.setOnItemClickListener((parent, itemView, position, id) -> {
            Destination selected = adapter.getItem(position);
            if (selected != null) {
                Intent intent = new Intent(requireContext(), DestinationDetailActivity.class);
                intent.putExtra(Constants.EXTRA_DESTINATION_ID, selected.getId());
                startActivity(intent);
            }
        });

        loadDestinations();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isHidden()) {
            requireActivity().setTitle(R.string.rest_dest_explore_title);
        }
        // Làm mới lại số lượng quán ăn của từng điểm đến (nếu Admin vừa thêm/xóa quán)
        loadDestinations();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden && isAdded()) {
            requireActivity().setTitle(R.string.rest_dest_explore_title);
            loadDestinations();
        }
    }

    private void loadDestinations() {
        if (destinationDao == null || adapter == null) return;
        List<Destination> list = destinationDao.getAll();
        adapter.submitList(list);
    }
}
