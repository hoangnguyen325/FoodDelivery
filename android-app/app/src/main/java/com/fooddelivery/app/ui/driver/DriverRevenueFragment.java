package com.fooddelivery.app.ui.driver;

import android.content.Intent;

import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.OrderDto;
import com.fooddelivery.app.utils.BaseRevenueFragment;

import java.util.List;

import retrofit2.Call;

public class DriverRevenueFragment extends BaseRevenueFragment {

    @Override
    protected boolean isDriverMode() {
        return true;
    }

    @Override
    protected String getScreenTitle() {
        return "Doanh thu tài xế";
    }

    @Override
    protected String getPrimaryLabel() {
        return "Tổng thu nhập phí giao hàng (đơn hoàn tất)";
    }

    @Override
    protected Call<List<OrderDto>> createOrdersCall() {
        return ApiClient.getService(requireContext()).getDriverHistory();
    }

    @Override
    protected void onOrderClicked(OrderDto order) {
        if (!isAdded() || order == null) {
            return;
        }
        Intent intent = new Intent(requireContext(), DriverOrderDetailActivity.class);
        intent.putExtra("orderId", order.getId());
        startActivity(intent);
    }
}
