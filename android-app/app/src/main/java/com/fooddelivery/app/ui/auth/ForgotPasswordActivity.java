package com.fooddelivery.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.ForgotPasswordRequest;
import com.fooddelivery.app.data.model.ForgotPasswordResponse;
import com.fooddelivery.app.data.model.ResetPasswordRequest;
import com.fooddelivery.app.data.model.SimpleMessageResponse;
import com.fooddelivery.app.utils.ApiErrorUtils;
import com.fooddelivery.app.utils.AppNotificationHelper;
import com.fooddelivery.app.utils.RoleNavigationHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ForgotPasswordActivity extends AppCompatActivity {

    private EditText etPhone, etEmail, etOtp, etNewPassword, etConfirmPassword;
    private Button btnSendOtp, btnConfirmReset;
    private LinearLayout layoutStep2;
    private TextView tvOtpSentInfo;
    private String verifiedAccountEmail;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        RoleNavigationHelper.setupBackToolbar(this, findViewById(R.id.toolbar), "Quên mật khẩu");
        RoleNavigationHelper.requestNotificationPermissionIfNeeded(this);

        etPhone = findViewById(R.id.etForgotPhone);
        etEmail = findViewById(R.id.etForgotEmail);
        etOtp = findViewById(R.id.etResetOtp);
        etNewPassword = findViewById(R.id.etResetNewPassword);
        etConfirmPassword = findViewById(R.id.etResetConfirmPassword);
        btnSendOtp = findViewById(R.id.btnSendOtp);
        btnConfirmReset = findViewById(R.id.btnConfirmResetPassword);
        layoutStep2 = findViewById(R.id.layoutResetStep2);
        tvOtpSentInfo = findViewById(R.id.tvOtpSentInfo);

        String prefillEmail = getIntent().getStringExtra("email");
        if (prefillEmail != null && !prefillEmail.isEmpty()) {
            etEmail.setText(prefillEmail);
        }

        btnSendOtp.setOnClickListener(v -> requestOtp());
        btnConfirmReset.setOnClickListener(v -> performResetPassword());
    }

    private void requestOtp() {
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();

        if (phone.isEmpty()) {
            etPhone.setError("Vui lòng nhập số điện thoại đã đăng ký");
            return;
        }

        btnSendOtp.setEnabled(false);
        btnSendOtp.setText("Đang gửi OTP...");

        ApiClient.getService(this)
                .forgotPassword(new ForgotPasswordRequest(phone, email.isEmpty() ? null : email))
                .enqueue(new Callback<ForgotPasswordResponse>() {
                    @Override
                    public void onResponse(Call<ForgotPasswordResponse> call, Response<ForgotPasswordResponse> response) {
                        btnSendOtp.setEnabled(true);
                        btnSendOtp.setText("Gửi lại mã OTP");

                        if (response.isSuccessful() && response.body() != null) {
                            ForgotPasswordResponse body = response.body();
                            verifiedAccountEmail = body.getEmail();
                            layoutStep2.setVisibility(View.VISIBLE);

                            boolean shownSystemSms = AppNotificationHelper.showSimulatedSmsOtpNotification(
                                    ForgotPasswordActivity.this,
                                    body.getMaskedPhone(),
                                    body.getDemoOtp()
                            );

                            String info = "Tài khoản: " + body.getEmail()
                                    + "\n" + body.getMessage() + " (hiệu lực 5 phút).";
                            if (!shownSystemSms && body.getDemoOtp() != null) {
                                info += "\n[SMS giả lập] Mã OTP của bạn là: " + body.getDemoOtp();
                            } else {
                                info += "\nKiểm tra thanh thông báo phía trên màn hình để lấy mã OTP!";
                            }
                            tvOtpSentInfo.setText(info);
                            etOtp.requestFocus();
                        } else {
                            Toast.makeText(
                                    ForgotPasswordActivity.this,
                                    ApiErrorUtils.extractMessage(response, "Không thể gửi mã OTP"),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ForgotPasswordResponse> call, Throwable t) {
                        btnSendOtp.setEnabled(true);
                        btnSendOtp.setText("Gửi mã OTP về SĐT");
                        Toast.makeText(ForgotPasswordActivity.this, "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void performResetPassword() {
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String otp = etOtp.getText().toString().trim();
        String newPass = etNewPassword.getText().toString();
        String confirmPass = etConfirmPassword.getText().toString();

        if (otp.length() != 6) {
            etOtp.setError("Vui lòng nhập đủ mã OTP 6 số");
            return;
        }
        if (newPass.length() < 6) {
            etNewPassword.setError("Mật khẩu mới phải từ 6 ký tự trở lên");
            return;
        }
        if (!newPass.equals(confirmPass)) {
            etConfirmPassword.setError("Xác nhận mật khẩu không khớp");
            return;
        }

        btnConfirmReset.setEnabled(false);
        ApiClient.getService(this)
                .resetPassword(new ResetPasswordRequest(phone, email.isEmpty() ? null : email, otp, newPass))
                .enqueue(new Callback<SimpleMessageResponse>() {
                    @Override
                    public void onResponse(Call<SimpleMessageResponse> call, Response<SimpleMessageResponse> response) {
                        btnConfirmReset.setEnabled(true);
                        if (response.isSuccessful()) {
                            Toast.makeText(
                                    ForgotPasswordActivity.this,
                                    "Đặt lại mật khẩu thành công! Vui lòng đăng nhập.",
                                    Toast.LENGTH_LONG
                            ).show();
                            Intent result = new Intent();
                            if (verifiedAccountEmail != null) {
                                result.putExtra("email", verifiedAccountEmail);
                            }
                            setResult(RESULT_OK, result);
                            finish();
                        } else {
                            Toast.makeText(
                                    ForgotPasswordActivity.this,
                                    ApiErrorUtils.extractMessage(response, "Đặt lại mật khẩu thất bại"),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<SimpleMessageResponse> call, Throwable t) {
                        btnConfirmReset.setEnabled(true);
                        Toast.makeText(ForgotPasswordActivity.this, "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
