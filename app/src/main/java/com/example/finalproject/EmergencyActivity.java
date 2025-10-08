package com.example.finalproject;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class EmergencyActivity extends AppCompatActivity {

    private ImageButton btnPolice, btnHospital, btnFire, btnSOS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency);

        // Set up toolbar
        Toolbar toolbar = findViewById(R.id.toolbarEmergency);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Emergency Help");
        }

        // Initialize buttons
        btnPolice = findViewById(R.id.btnPolice);
        btnHospital = findViewById(R.id.btnHospital);
        btnFire = findViewById(R.id.btnFire);
        btnSOS = findViewById(R.id.btnSOS);

        // Set click listeners for emergency services
        btnPolice.setOnClickListener(v -> dialNumber("100"));       // Police
        btnHospital.setOnClickListener(v -> dialNumber("108"));     // Ambulance
        btnFire.setOnClickListener(v -> dialNumber("101"));         // Fire
        btnSOS.setOnClickListener(v -> dialNumber("112"));          // Universal Emergency (India)
    }

    // Method to open dialer
    private void dialNumber(String phoneNumber) {
        try {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Dialer not available", Toast.LENGTH_SHORT).show();
        }
    }

    // Handle back button in toolbar
    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Back to previous screen
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
