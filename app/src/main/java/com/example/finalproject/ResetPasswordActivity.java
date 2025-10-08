package com.example.finalproject;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class ResetPasswordActivity extends AppCompatActivity {

    private EditText otpInput, newPasswordInput, retypePasswordInput;
    private String receivedOtp;
    private String phoneNumber;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reset_password);

        // Retrieve data from intent
        receivedOtp = getIntent().getStringExtra("otp");
        phoneNumber = getIntent().getStringExtra("phone");

        // Initialize views and database
        otpInput = findViewById(R.id.otpInput);
        newPasswordInput = findViewById(R.id.newPasswordInput);
        retypePasswordInput = findViewById(R.id.retypePasswordInput);
        Button resetPasswordButton = findViewById(R.id.resetPasswordButton);
        dbHelper = new DatabaseHelper(this);

        resetPasswordButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String enteredOtp = otpInput.getText().toString().trim();
                String newPassword = newPasswordInput.getText().toString().trim();
                String retypePassword = retypePasswordInput.getText().toString().trim();

                if (enteredOtp.isEmpty() || newPassword.isEmpty() || retypePassword.isEmpty()) {
                    Toast.makeText(ResetPasswordActivity.this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                } else if (!enteredOtp.equals(receivedOtp)) {
                    Toast.makeText(ResetPasswordActivity.this, "Invalid OTP", Toast.LENGTH_SHORT).show();
                } else if (!newPassword.equals(retypePassword)) {
                    Toast.makeText(ResetPasswordActivity.this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                } else {
                    updatePassword(newPassword);
                }
            }
        });
    }

    // Update the password in the database
    private void updatePassword(String newPassword) {
        boolean isUpdated = dbHelper.updatePasswordByPhone(phoneNumber, newPassword);
        if (isUpdated) {
            Toast.makeText(this, "Password updated successfully", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(ResetPasswordActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        } else {
            Toast.makeText(this, "Failed to update password", Toast.LENGTH_SHORT).show();
        }
    }
}
