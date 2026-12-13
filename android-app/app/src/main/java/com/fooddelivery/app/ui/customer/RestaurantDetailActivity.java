package com.fooddelivery.app.ui.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.local.CartManager;
import com.fooddelivery.app.data.model.MenuItemDto;
import com.fooddelivery.app.data.model.RestaurantDto;
import com.fooddelivery.app.data.model.ReviewDto;
import com.fooddelivery.app.utils.DemoImageUtils;
import com.fooddelivery.app.utils.ImageLoaderHelper;
import com.fooddelivery.app.utils.RoleNavigationHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RestaurantDetailActivity extends AppCompatActivity {

    private long restaurantId;
    private String restaurantName;
    private MenuAdapter menuAdapter;
    private ReviewAdapter reviewAdapter;
    private MaterialToolbar toolbar;

    private RecyclerView rvMenu;
    private LinearLayout layoutReviewsSection;
    private CardView cardDetailBanner;
    private ImageView imgCover, imgDetailBanner;
    private TextView tvName, tvAddress, tvDetailBannerText;
    private Chip chipTabReviews;
    private TextView tvDetailRatingSummary, tvReviewAvgScore, tvReviewTotalCount, tvEmptyReviews;
    private RatingBar rbRestaurantAvg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_restaurant_detail);

        restaurantId = getIntent().getLongExtra("restaurantId", -1L);
        restaurantName = getIntent().getStringExtra("restaurantName");
        String address = getIntent().getStringExtra("restaurantAddress");
        String initialImageUrl = getIntent().getStringExtra("restaurantImageUrl");

        toolbar = findViewById(R.id.toolbar);
        RoleNavigationHelper.setupBackToolbar(
                this,
                toolbar,
                restaurantName != null ? restaurantName : "Thực đơn nhà hàng"
        );
        RoleNavigationHelper.attachCustomerCartToolbarAction(this, toolbar);
        RoleNavigationHelper.attachCustomerBottomNav(this, findViewById(R.id.bottomNav), R.id.nav_home);

        imgCover = findViewById(R.id.imgDetailCover);
        tvName = findViewById(R.id.tvDetailName);
        tvAddress = findViewById(R.id.tvDetailAddress);
        cardDetailBanner = findViewById(R.id.cardDetailBanner);
        imgDetailBanner = findViewById(R.id.imgDetailBanner);
        tvDetailBannerText = findViewById(R.id.tvDetailBannerText);
        tvDetailRatingSummary = findViewById(R.id.tvDetailRatingSummary);
        LinearLayout layoutRatingBadge = findViewById(R.id.layoutDetailRatingBadge);

        ChipGroup chipGroupTabs = findViewById(R.id.chipGroupRestaurantTab);
        chipTabReviews = findViewById(R.id.chipTabReviews);
        rvMenu = findViewById(R.id.rvMenu);
        layoutReviewsSection = findViewById(R.id.layoutReviewsSection);
        tvReviewAvgScore = findViewById(R.id.tvReviewAvgScore);
        tvReviewTotalCount = findViewById(R.id.tvReviewTotalCount);
        tvEmptyReviews = findViewById(R.id.tvEmptyReviews);
        rbRestaurantAvg = findViewById(R.id.rbRestaurantAvg);
        RecyclerView rvReviews = findViewById(R.id.rvReviews);

        Button btnViewCart = findViewById(R.id.btnViewCart);
        btnViewCart.setVisibility(View.GONE);

        ImageLoaderHelper.loadInto(imgCover, initialImageUrl, DemoImageUtils.getRestaurantImage(restaurantName), 900);
        tvName.setText(restaurantName != null ? restaurantName : "Chi tiết nhà hàng");
        tvAddress.setText(address != null ? address : "");

        menuAdapter = new MenuAdapter(item -> {
            CartManager cart = CartManager.getInstance();
            cart.addItem(restaurantId, restaurantName, item);
            RoleNavigationHelper.refreshCustomerCartBadge(toolbar);
            Toast.makeText(
                    this,
                    "Đã thêm " + item.getName() + " vào giỏ (" + cart.getTotalCount() + " món)",
                    Toast.LENGTH_SHORT
            ).show();
        });
        rvMenu.setLayoutManager(new LinearLayoutManager(this));
        rvMenu.setAdapter(menuAdapter);

        reviewAdapter = new ReviewAdapter();
        rvReviews.setLayoutManager(new LinearLayoutManager(this));
        rvReviews.setAdapter(reviewAdapter);

        chipGroupTabs.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            boolean showReviews = checkedIds.get(0) == R.id.chipTabReviews;
            rvMenu.setVisibility(showReviews ? View.GONE : View.VISIBLE);
            layoutReviewsSection.setVisibility(showReviews ? View.VISIBLE : View.GONE);
        });

        layoutRatingBadge.setOnClickListener(v -> chipGroupTabs.check(R.id.chipTabReviews));

        loadRestaurantInfo();
        loadMenu();
        loadReviews();
    }

    @Override
    protected void onResume() {
        super.onResume();
        RoleNavigationHelper.refreshCustomerCartBadge(toolbar);
        RoleNavigationHelper.refreshNotificationBadge(this, toolbar);
        loadRestaurantInfo();
        loadReviews();
    }

    private void loadRestaurantInfo() {
        ApiClient.getService(this).getRestaurant(restaurantId).enqueue(new Callback<RestaurantDto>() {
            @Override
            public void onResponse(Call<RestaurantDto> call, Response<RestaurantDto> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }
                RestaurantDto r = response.body();
                if (r.getName() != null) {
                    restaurantName = r.getName();
                    tvName.setText(restaurantName);
                    toolbar.setTitle(restaurantName);
                }
                ImageLoaderHelper.loadInto(imgCover, r.getImageUrl(), DemoImageUtils.getRestaurantImage(restaurantName), 900);
                if (r.getAddress() != null) {
                    tvAddress.setText(r.getAddress());
                }

                String bannerUrl = r.getBannerImageUrl();
                String bannerText = r.getBannerText();
                boolean hasImage = bannerUrl != null && !bannerUrl.trim().isEmpty();
                boolean hasText = bannerText != null && !bannerText.trim().isEmpty();

                if (!hasImage && !hasText) {
                    cardDetailBanner.setVisibility(View.GONE);
                    return;
                }

                cardDetailBanner.setVisibility(View.VISIBLE);
                if (hasImage) {
                    imgDetailBanner.setVisibility(View.VISIBLE);
                    ImageLoaderHelper.loadInto(imgDetailBanner, bannerUrl, DemoImageUtils.getRestaurantImage(restaurantName));
                } else {
                    imgDetailBanner.setVisibility(View.GONE);
                }
                if (hasText) {
                    tvDetailBannerText.setVisibility(View.VISIBLE);
                    tvDetailBannerText.setText(bannerText.trim());
                } else {
                    tvDetailBannerText.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<RestaurantDto> call, Throwable t) {
            }
        });
    }

    private void loadMenu() {
        ApiClient.getService(this).getPublicMenu(restaurantId).enqueue(new Callback<List<MenuItemDto>>() {
            @Override
            public void onResponse(Call<List<MenuItemDto>> call, Response<List<MenuItemDto>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    menuAdapter.setItems(response.body());
                }
            }

            @Override
            public void onFailure(Call<List<MenuItemDto>> call, Throwable t) {
                Toast.makeText(RestaurantDetailActivity.this, "Lỗi tải thực đơn", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadReviews() {
        ApiClient.getService(this).getRestaurantReviews(restaurantId).enqueue(new Callback<List<ReviewDto>>() {
            @Override
            public void onResponse(Call<List<ReviewDto>> call, Response<List<ReviewDto>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    return;
                }
                List<ReviewDto> reviews = response.body();
                reviewAdapter.setItems(reviews);
                int count = reviews.size();
                chipTabReviews.setText("Đánh giá (" + count + ")");
                tvEmptyReviews.setVisibility(count == 0 ? View.VISIBLE : View.GONE);

                if (count == 0) {
                    tvDetailRatingSummary.setText("Chưa có đánh giá (bấm để xem)");
                    tvReviewAvgScore.setText("0.0");
                    rbRestaurantAvg.setRating(0f);
                    tvReviewTotalCount.setText("Chưa có lượt đánh giá nào");
                } else {
                    double sum = 0;
                    for (ReviewDto r : reviews) {
                        sum += r.getRating();
                    }
                    double avg = sum / count;
                    String avgFormatted = String.format(Locale.US, "%.1f", avg);
                    tvDetailRatingSummary.setText(avgFormatted + " (" + count + " đánh giá) • Xem nhận xét");
                    tvReviewAvgScore.setText(avgFormatted);
                    rbRestaurantAvg.setRating((float) avg);
                    tvReviewTotalCount.setText("Dựa trên " + count + " lượt đánh giá của khách hàng");
                }
            }

            @Override
            public void onFailure(Call<List<ReviewDto>> call, Throwable t) {
            }
        });
    }
}
