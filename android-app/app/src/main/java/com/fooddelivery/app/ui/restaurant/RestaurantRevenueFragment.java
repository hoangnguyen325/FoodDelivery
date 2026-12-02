package com.fooddelivery.app.ui.restaurant;

import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.data.model.OrderEventDto;
import com.fooddelivery.app.data.realtime.WebSocketManager;
import com.fooddelivery.app.utils.BaseRevenueFragment;

import java.util.List;

import retrofit2.Call;

public class RestaurantRevenueFragment extends BaseRevenueFragment implements WebSocketManager.RealtimeListener {

    @Override
    protected boolean isDriverMode() {
        return false;
    }

    @Override
    protected String getScreenTitle() {
        return "Doanh thu cửa hàng";
    }

    @Override
    protected String getPrimaryLabel() {
        return "Tổng doanh thu tiền món (đơn hoàn tất)";
    }

    @Override
    protected Call<List<OrderDto>> createOrdersCall() {
        return ApiClient.getService(requireContext()).getRestaurantOrders(null);
    }

    @Override
    public void onStart() {
        super.onStart();
        WebSocketManager.getInstance().addListener(requireContext(), this);
    }

    @Override
    public void onStop() {
        super.onStop();
        WebSocketManager.getInstance().removeListener(this);
    }

    @Override
    public void onOrderEvent(OrderEventDto event) {
        if (isAdded()) {
            loadOrders();
        }
    }
}
