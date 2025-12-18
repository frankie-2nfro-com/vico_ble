package com.vico.ble.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.vico.ble.R;
import com.vico.ble.adapter.DeviceAdapter;
import com.vico.ble.model.BluetoothDevice;

public class ListFragment extends Fragment {

    private RecyclerView recyclerView;
    private DeviceAdapter deviceAdapter;
    private View tvEmpty;

    public interface DeviceListListener {
        DeviceAdapter getDeviceAdapter();
    }

    private DeviceListListener deviceListListener;

    public void setDeviceListListener(DeviceListListener listener) {
        this.deviceListListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        recyclerView = view.findViewById(R.id.recyclerView);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        deviceAdapter = new DeviceAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(deviceAdapter);

        if (deviceListListener != null) {
            deviceListListener.getDeviceAdapter();
        }
    }

    public DeviceAdapter getDeviceAdapter() {
        return deviceAdapter;
    }

    public void updateEmptyState() {
        if (tvEmpty != null && deviceAdapter != null) {
            if (deviceAdapter.getItemCount() == 0) {
                tvEmpty.setVisibility(View.VISIBLE);
                recyclerView.setVisibility(View.GONE);
            } else {
                tvEmpty.setVisibility(View.GONE);
                recyclerView.setVisibility(View.VISIBLE);
            }
        }
    }
}

