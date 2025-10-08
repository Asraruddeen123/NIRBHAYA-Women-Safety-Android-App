package com.example.finalproject;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.telephony.SmsManager;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

import java.util.ArrayList;
import java.util.List;

public class AlertOptionsActivity extends AppCompatActivity {

    private Button btnReroute, btnSendSMS, btnCancel;
    private FusedLocationProviderClient fusedLocationClient;

    private Handler timeoutHandler = new Handler();
    private Runnable timeoutRunnable;
    private boolean userResponded = false;

    private static final int REQUEST_SMS_PERMISSION = 1001;
    private static final String TAG = "AlertOptionsActivity";
    private static final String SENT_ACTION = "SMS_SENT_ACTION";
    private static final String DELIVERED_ACTION = "SMS_DELIVERED_ACTION";

    private BroadcastReceiver smsSentReceiver;
    private BroadcastReceiver smsDeliveredReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alert_options);

        btnReroute = findViewById(R.id.btnReroute);
        btnSendSMS = findViewById(R.id.btnSendSMS);
        btnCancel = findViewById(R.id.btnCancel);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Request permission
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.SEND_SMS}, REQUEST_SMS_PERMISSION);
        }

        btnReroute.setOnClickListener(v -> {
            respondAndCancelTimeout();
            startActivity(new Intent(AlertOptionsActivity.this, SetDestinationActivity.class));
            finish();
        });

        btnSendSMS.setOnClickListener(v -> {
            respondAndCancelTimeout();
            sendEmergencySMS();
        });

        btnCancel.setOnClickListener(v -> {
            respondAndCancelTimeout();
            finish();
        });

        timeoutRunnable = () -> {
            if (!userResponded) {
                sendEmergencySMS();
            }
        };
        timeoutHandler.postDelayed(timeoutRunnable, 20000);
    }

    private void respondAndCancelTimeout() {
        userResponded = true;
        timeoutHandler.removeCallbacks(timeoutRunnable);
    }

    private void sendEmergencySMS() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "SMS permission not granted!", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        int userId = getSharedPreferences("user_session", MODE_PRIVATE).getInt("user_id", -1);
        if (userId == -1) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        DatabaseHelper dbHelper = new DatabaseHelper(this);
        String[] contacts = dbHelper.getEmergencyContactsByUserId(userId);
        if (contacts == null || contacts.length == 0) {
            Toast.makeText(this, "No trusted contacts found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        SharedPreferences prefs = getSharedPreferences("RoutePrefs", MODE_PRIVATE);
        String qrData = prefs.getString("qr_data", "");
        String destinationData = prefs.getString("destination_data", "");

        List<String> contactNumbers = new ArrayList<>();
        for (String c : contacts) {
            if (c != null) {
                contactNumbers.add(c.replaceAll("\\s+", "").trim());
            }
        }

        String details = !qrData.isEmpty() ? qrData : (!destinationData.isEmpty() ? destinationData : "Unknown Trip");

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                String locationLink = "https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
                String message = "Emergency! Trip: " + details + "\nLocation: " + locationLink;

                SmsManager smsManager = SmsManager.getDefault();

                if (smsSentReceiver == null) {
                    smsSentReceiver = new BroadcastReceiver() {
                        @Override
                        public void onReceive(Context context, Intent intent) {
                            String number = intent.getStringExtra("number");
                            switch (getResultCode()) {
                                case RESULT_OK:
                                    Log.d(TAG, "✅ SMS sent to " + number);
                                    break;
                                case SmsManager.RESULT_ERROR_GENERIC_FAILURE:
                                    Log.e(TAG, "❌ Generic failure sending SMS to " + number);
                                    break;
                                case SmsManager.RESULT_ERROR_NO_SERVICE:
                                    Log.e(TAG, "❌ No service for SMS to " + number);
                                    break;
                                case SmsManager.RESULT_ERROR_NULL_PDU:
                                    Log.e(TAG, "❌ Null PDU for SMS to " + number);
                                    break;
                                case SmsManager.RESULT_ERROR_RADIO_OFF:
                                    Log.e(TAG, "❌ Radio off for SMS to " + number);
                                    break;
                                default:
                                    Log.e(TAG, "❌ Unknown error sending SMS to " + number);
                            }
                        }
                    };
                    registerReceiver(smsSentReceiver, new IntentFilter(SENT_ACTION));
                }

                if (smsDeliveredReceiver == null) {
                    smsDeliveredReceiver = new BroadcastReceiver() {
                        @Override
                        public void onReceive(Context context, Intent intent) {
                            String number = intent.getStringExtra("number");
                            switch (getResultCode()) {
                                case RESULT_OK:
                                    Log.d(TAG, "📬 SMS delivered to " + number);
                                    break;
                                case RESULT_CANCELED:
                                    Log.e(TAG, "❌ SMS not delivered to " + number);
                                    break;
                                default:
                                    Log.d(TAG, "📬 Delivery status unknown for " + number + ", code: " + getResultCode());
                            }
                        }
                    };
                    registerReceiver(smsDeliveredReceiver, new IntentFilter(DELIVERED_ACTION));
                }

                for (String number : contactNumbers) {
                    Intent sentIntent = new Intent(SENT_ACTION);
                    sentIntent.putExtra("number", number);

                    Intent deliveredIntent = new Intent(DELIVERED_ACTION);
                    deliveredIntent.putExtra("number", number);

                    int requestCode = (int) (System.currentTimeMillis() % Integer.MAX_VALUE);
                    PendingIntent sentPI = PendingIntent.getBroadcast(this, requestCode, sentIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                    PendingIntent deliveredPI = PendingIntent.getBroadcast(this, requestCode + 1, deliveredIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

                    try {
                        smsManager.sendTextMessage(number, null, message, sentPI, deliveredPI);
                        Log.d(TAG, "📤 Sending SMS to " + number);
                    } catch (Exception e) {
                        Log.e(TAG, "❌ Exception sending SMS to " + number + ": " + e.getMessage());
                    }
                }

                Toast.makeText(this, "Emergency message sent.", Toast.LENGTH_SHORT).show();

                // Wait a bit for broadcasts to finish
                new Handler().postDelayed(() -> finish(), 5000);
            } else {
                Toast.makeText(this, "Location not available.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Location fetch failed", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Location failure", e);
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        timeoutHandler.removeCallbacks(timeoutRunnable);
        try {
            if (smsSentReceiver != null) {
                unregisterReceiver(smsSentReceiver);
            }
            if (smsDeliveredReceiver != null) {
                unregisterReceiver(smsDeliveredReceiver);
            }
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "Receiver not registered or already unregistered");
        }
        super.onDestroy();
    }
}
