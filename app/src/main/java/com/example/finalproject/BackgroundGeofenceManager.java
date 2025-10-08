package com.example.finalproject;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

public class BackgroundGeofenceManager {

    private static final String TAG = "GeoManager";
    private static final int MAX_GEOFENCES = 99;
    private int geofenceCount = 0;

    private final Context context;
    private final GeofencingClient geofencingClient;
    private Activity activity;

    public BackgroundGeofenceManager(Context context) {
        this.context = context;

        int status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context);
        if (status != ConnectionResult.SUCCESS) {
            Toast.makeText(context, "Google Play Services unavailable. Geofencing will not work.", Toast.LENGTH_LONG).show();
            Log.e(TAG, "Google Play Services not available: " + status);
        }

        this.geofencingClient = LocationServices.getGeofencingClient(context);
    }

    @SuppressLint("MissingPermission")
    public void addGeofence(double lat, double lng, float radius, String requestId) {
        if (!isLocationEnabled()) {
            Log.e(TAG, "Location services are disabled");
            return;
        }

        if (!hasRequiredPermissions()) {
            Log.e(TAG, "Missing location permissions");
            return;
        }

        if (geofenceCount >= MAX_GEOFENCES) {
            Log.w(TAG, "Geofence limit reached. Skipping: " + requestId);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ActivityCompat.requestPermissions(
                    activity,
                    new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                    102
            );
        }

        Geofence geofence = new Geofence.Builder()
                .setRequestId(requestId)
                .setCircularRegion(lat, lng, radius)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER | Geofence.GEOFENCE_TRANSITION_EXIT)
                .build();

        GeofencingRequest request = new GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER | GeofencingRequest.INITIAL_TRIGGER_EXIT)

                .addGeofence(geofence)
                .build();

        geofencingClient.addGeofences(request, getPendingIntent())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ Geofence added: " + requestId);
                    geofenceCount++;
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Failed to add geofence: " + requestId + " | " + e.getMessage(), e);
                });
    }

    public void removeAllGeofences() {
        geofencingClient.removeGeofences(getPendingIntent())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "✅ All geofences removed");
                    geofenceCount = 0;
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "❌ Failed to remove geofences: " + e.getMessage(), e);
                });
    }

    public void resetGeofences() {
        removeAllGeofences();
        geofenceCount = 0;
    }

    private boolean hasRequiredPermissions() {
        return ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private PendingIntent getPendingIntent() {
        Intent intent = new Intent(context, GeofenceBroadcastReceiver.class);
        return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private boolean isLocationEnabled() {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        return lm != null && (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
    }
}
