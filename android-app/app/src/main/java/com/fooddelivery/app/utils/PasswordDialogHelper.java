package com.fooddelivery.app.utils;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.fooddelivery.app.R;
import com.fooddelivery.app.data.api.ApiClient;
import com.fooddelivery.app.data.model.ChangePasswordRequest;
import com.fooddelivery.app.data.model.SimpleMessageResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Shared dialog helper allowing authenticated users of any role (Customer, Restaurant, Driver)
 * to change their account password.
 */
public final class PasswordDialogHelper {

    private PasswordDialogHelper() {
    }

    public static void showChangePasswordDialog(@NonNull Context context) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_change_password, null);
        EditText etCurrent = view.findViewById(R.id.etCurrentPassword);
        EditText etNew = view.findViewById(R.id.etChangeNewPassword);
        EditText etConfirm = view.findViewById(R.id.etChangeConfirmPassword);

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Đổi mật khẩu")
                .setView(view)
                .setPositiveButton("Cập nhật", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String currentPass = etCurrent.getText().toString();
                String newPass = etNew.getText().toString();
                String confirmPass = etConfirm.getText().toString();

                if (currentPass.isEmpty()) {
                    etCurrent.setError("Vui lòng nhập mật khẩu hiện tại");
                    return;
                }
                if (newPass.length() < 6) {
                    etNew.setError("Mật khẩu mới phải từ 6 ký tự trở lên");
                    return;
                }
                if (!newPass.equals(confirmPass)) {
                    etConfirm.setError("Xác nhận mật khẩu không khớp");
                    return;
                }
                if (currentPass.equals(newPass)) {
                    etNew.setError("Mật khẩu mới phải khác mật khẩu hiện tại");
                    return;
                }

                btnSave.setEnabled(false);
                ApiClient.getService(context)
                        .changePassword(new ChangePasswordRequest(currentPass, newPass))
                        .enqueue(new Callback<SimpleMessageResponse>() {
                            @Override
                            public void onResponse(
                                    Call<SimpleMessageResponse> call,
                                    Response<SimpleMessageResponse> response) {
                                btnSave.setEnabled(true);
                                if (ApiErrorUtils.handleSessionExpiredIfNeeded(context, response)) {
                                    dialog.dismiss();
                                    return;
                                }
                                if (response.isSuccessful()) {
                                    dialog.dismiss();
                                    Toast.makeText(context, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show();
                                } else {
                                    Toast.makeText(
                                            context,
                                            ApiErrorUtils.extractMessage(response, "Đổi mật khẩu thất bại"),
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            }

                            @Override
                            public void onFailure(Call<SimpleMessageResponse> call, Throwable t) {
                                btnSave.setEnabled(true);
                                Toast.makeText(context, "Lỗi kết nối máy chủ", Toast.LENGTH_SHORT).show();
                            }
                        });
            });
        });

        dialog.show();
    }
}
