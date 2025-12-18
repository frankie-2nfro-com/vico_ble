package com.vico.ble.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.vico.ble.fragment.ListFragment;
import com.vico.ble.fragment.MapFragment;

public class ViewPagerAdapter extends FragmentStateAdapter {

    private MapFragment mapFragment;
    private ListFragment listFragment;

    public ViewPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 0) {
            mapFragment = new MapFragment();
            return mapFragment;
        } else {
            listFragment = new ListFragment();
            return listFragment;
        }
    }

    @Override
    public int getItemCount() {
        return 2;
    }

    public MapFragment getMapFragment() {
        return mapFragment;
    }

    public ListFragment getListFragment() {
        return listFragment;
    }
}

