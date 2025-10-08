package com.example.finalproject;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Vibrator;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;

public class AlertService extends Service {

    private static final String CHANNEL_ID = "geofence_channel";
    private static final int NOTIFICATION_ID = 202;

    private FusedLocationProviderClient fusedLocationClient;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        createNotificationChannel();
        startForeground(NOTIFICATION_ID, buildForegroundNotification());

        triggerVibration();

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        sendLocationAndLaunchUI();

        return START_NOT_STICKY;
    }

    private void sendLocationAndLaunchUI() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e("AlertService", "Location permission not granted");
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                sendSMSAlerts(location);
            } else {
                Log.e("AlertService", "Location is null");
            }

            // Launch emergency alert screen
            Intent alertIntent = new Intent(this, AlertOptionsActivity.class);
            alertIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(alertIntent);

            stopSelf(); // Stop service after everything is done
        });
    }

    private void sendSMSAlerts(Location location) {
        SharedPreferences prefs = getSharedPreferences("TrustedContacts", MODE_PRIVATE);
        String[] numbers = new String[]{
                prefs.getString("contact1", null),
                prefs.getString("contact2", null),
                prefs.getString("contact3", null)
        };

        String locationLink = "https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
        String message = "🚨 Route deviation detected! User's current location: " + locationLink;

        SmsManager smsManager = SmsManager.getDefault();

        for (String number : numbers) {
            if (number != null && !number.isEmpty()) {
                smsManager.sendTextMessage(number, null, message, null, null);
            }
        }

        Log.d("AlertService", "SMS alerts sent to trusted contacts.");
    }

    private void triggerVibration() {
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(
                        1000, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(1000);
            }
        }
    }

    private Notification buildForegroundNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.warning)
                .setContentTitle("Route Deviation Alert")
                .setContentText("You have deviated from your route!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setAutoCancel(true)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Geofence Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
