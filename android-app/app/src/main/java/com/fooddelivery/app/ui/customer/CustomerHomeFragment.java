package com.fooddelivery.app.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.RestaurantDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CustomerHomeFragment extends Fragment {

    private EditText etSearch;
    private RestaurantAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_customer_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        etSearch = view.findViewById(R.id.etSearch);
        Button btnSearch = view.findViewById(R.id.btnSearch);
        RecyclerView rvRestaurants = view.findViewById(R.id.rvRestaurants);

        adapter = new RestaurantAdapter(restaurant -> {
            Intent intent = new Intent(requireContext(), RestaurantDetailActivity.class);
            intent.putExtra("restaurantId", restaurant.getId());
            intent.putExtra("restaurantName", restaurant.getName());
            intent.putExtra("restaurantAddress", restaurant.getAddress());
            intent.putExtra("restaurantImageUrl", restaurant.getImageUrl());
            startActivity(intent);
        });

        rvRestaurants.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvRestaurants.setAdapter(adapter);

        btnSearch.setOnClickListener(v -> loadRestaurants(etSearch.getText().toString().trim()));
        loadRestaurants("");
    }

    private void loadRestaurants(String keyword) {
        ApiClient.getService(requireContext()).searchRestaurants(keyword.isEmpty() ? null : keyword)
                .enqueue(new Callback<List<RestaurantDto>>() {
                    @Override
                    public void onResponse(Call<List<RestaurantDto>> call, Response<List<RestaurantDto>> response) {
                        if (!isAdded()) return;
                        if (response.isSuccessful() && response.body() != null) {
                            adapter.setItems(response.body());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<RestaurantDto>> call, Throwable t) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Lỗi tải danh sách quán", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
