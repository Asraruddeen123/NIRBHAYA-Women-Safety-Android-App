package com.example.finalproject;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.Random;

public class ForgotPasswordActivity extends AppCompatActivity {

    private static final int SMS_PERMISSION_CODE = 101;

    private EditText phoneNumberInput;
    private String generatedOtp;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        // Initialize views and DB helper
        dbHelper = new DatabaseHelper(this);
        phoneNumberInput = findViewById(R.id.phoneNumberInput);
        Button sendOtpButton = findViewById(R.id.sendOtpButton);

        // Ask SMS permission at runtime
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, SMS_PERMISSION_CODE);
        }

        sendOtpButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String phoneNumber = phoneNumberInput.getText().toString().trim();

                if (phoneNumber.isEmpty()) {
                    Toast.makeText(ForgotPasswordActivity.this, "Please enter your phone number", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (!phoneNumber.matches("\\d{10}")) {
                    Toast.makeText(ForgotPasswordActivity.this, "Enter a valid 10-digit phone number", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (isPhoneNumberRegistered(phoneNumber)) {
                    sendOtp(phoneNumber);
                } else {
                    Toast.makeText(ForgotPasswordActivity.this, "Phone number is not registered", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    // Check if the phone number is registered
    private boolean isPhoneNumberRegistered(String phoneNumber) {
        return dbHelper.isPhoneRegistered(phoneNumber);
    }

    // Generate a 6-digit OTP
    private String generateOtp() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }

    // Send OTP via SMS
    private void sendOtp(String phoneNumber) {
        generatedOtp = generateOtp();

        try {
            SmsManager smsManager = SmsManager.getDefault();
            smsManager.sendTextMessage(phoneNumber, null, "Your OTP is: " + generatedOtp, null, null);
            Toast.makeText(this, "OTP sent successfully", Toast.LENGTH_SHORT).show();

            // Move to ResetPasswordActivity
            Intent intent = new Intent(ForgotPasswordActivity.this, ResetPasswordActivity.class);
            intent.putExtra("otp", generatedOtp);
            intent.putExtra("phone", phoneNumber);  // Pass the phone number to verify during reset
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Failed to send OTP: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
