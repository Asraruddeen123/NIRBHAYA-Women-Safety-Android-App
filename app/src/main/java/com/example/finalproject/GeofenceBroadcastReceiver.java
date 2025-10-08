package com.example.finalproject;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.Build;
import android.os.Vibrator;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

import java.util.List;

public class GeofenceBroadcastReceiver extends BroadcastReceiver {

    private static final String TAG = "GeofenceReceiver";
    private static final String CHANNEL_ID = "geofence_channel";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            Log.e(TAG, "❌ Intent is null");
            return;
        }

        GeofencingEvent event = GeofencingEvent.fromIntent(intent);
        if (event == null || event.hasError()) {
            Log.e(TAG, "❌ GeofencingEvent error: " + (event != null ? event.getErrorCode() : "null"));
            return;
        }

        int transition = event.getGeofenceTransition();
        List<Geofence> triggered = event.getTriggeringGeofences();

        if (triggered == null || triggered.isEmpty()) {
            Log.w(TAG, "⚠️ No geofences triggered");
            return;
        }

        // ✅ Check if route is active
        SharedPreferences prefs = context.getSharedPreferences("RoutePrefs", Context.MODE_PRIVATE);
        boolean isRouteActive = prefs.getBoolean("route_active", false);
        if (!isRouteActive) {
            Log.w(TAG, "⛔ Route is not active. Ignoring geofence event.");
            return;
        }

        if (transition == Geofence.GEOFENCE_TRANSITION_EXIT) {
            Log.i(TAG, "🚨 Geofence EXIT detected!");

            // Vibrate device
            Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                v.vibrate(1000);
            }

            // Get triggered location
            Location location = event.getTriggeringLocation();
            if (location != null) {
                double lat = location.getLatitude();
                double lng = location.getLongitude();

                Log.d(TAG, "📍 Location: " + lat + ", " + lng);

                // 🔔 Show notification
                showNotification(context, "Route Deviation", "You have exited the safe route. Tap to take action.");

                // 🚨 Send SMS to contacts
                sendAlertSMS(context, lat, lng);

                // 🔁 Start AlertActivity (Popup UI) using AlertService
                try {
                    Intent serviceIntent = new Intent(context, AlertService.class);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent);
                    } else {
                        context.startService(serviceIntent);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "❌ Failed to start AlertService: " + e.getMessage());
                }
            } else {
                Log.e(TAG, "❌ Triggering location is null");
            }
        }
    }

    private void sendAlertSMS(Context context, double lat, double lng) {
        SharedPreferences prefs = context.getSharedPreferences("contacts", Context.MODE_PRIVATE);
        SmsManager smsManager = SmsManager.getDefault();
        String message = "🚨 NIRBHAYA ALERT!\nThe user has deviated from the route.\nLive Location: https://maps.google.com/?q=" + lat + "," + lng;

        for (int i = 1; i <= 3; i++) {
            String contact = prefs.getString("contact" + i, null);
            if (contact != null && !contact.trim().isEmpty()) {
                smsManager.sendTextMessage(contact, null, message, null, null);
                Log.d(TAG, "📤 SMS sent to contact" + i + ": " + contact);
            }
        }

        String police = prefs.getString("police", null);
        if (police != null && !police.trim().isEmpty()) {
            smsManager.sendTextMessage(police, null, message, null, null);
            Log.d(TAG, "📤 SMS sent to police: " + police);
        }
    }

    private void showNotification(Context context, String title, String content) {
        createNotificationChannel(context);

        Intent popupIntent = new Intent(context, AlertOptionsActivity.class);
        popupIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.warning)
                .setContentTitle("📍 " + title)
                .setContentText(content)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(
                        PendingIntent.getActivity(context, 0, popupIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)
                )
                .setAutoCancel(true);

        NotificationManagerCompat manager = NotificationManagerCompat.from(context);
        manager.notify((int) System.currentTimeMillis(), builder.build());
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Geofence Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Alerts when user exits a safe geofenced area");

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
