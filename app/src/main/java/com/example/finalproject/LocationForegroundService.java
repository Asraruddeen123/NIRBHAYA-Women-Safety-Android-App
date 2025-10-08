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
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;

import org.json.JSONArray;
import org.json.JSONObject;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Point;
import org.osmdroid.util.GeoPoint;

import java.util.ArrayList;
import java.util.List;

public class LocationForegroundService extends Service {

    private static final String CHANNEL_ID = "location_channel";
    private static final int NOTIFICATION_ID = 1;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private boolean isAlertSent = false;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) return;

                for (Location location : locationResult.getLocations()) {
                    Log.d("LocationUpdate", "Lat: " + location.getLatitude() + ", Lng: " + location.getLongitude());

                    SharedPreferences prefs = getSharedPreferences("RoutePrefs", MODE_PRIVATE);

                    // ✅ Do nothing if user has discarded the route
                    boolean isRouteActive = prefs.getBoolean("route_active", false);
                    if (!isRouteActive) return;

                    String polygonJson = prefs.getString("buffer_polygon", null);



                    if (polygonJson != null) {
                        try {
                            JSONArray polygonPoints = new JSONArray(polygonJson);
                            List<GeoPoint> bufferPoints = new ArrayList<>();
                            for (int i = 0; i < polygonPoints.length(); i++) {
                                JSONObject point = polygonPoints.getJSONObject(i);
                                bufferPoints.add(new GeoPoint(point.getDouble("lat"), point.getDouble("lng")));
                            }

                            GeometryFactory gf = new GeometryFactory();
                            Coordinate[] coords = new Coordinate[bufferPoints.size()];
                            for (int i = 0; i < bufferPoints.size(); i++) {
                                GeoPoint p = bufferPoints.get(i);
                                coords[i] = new Coordinate(p.getLongitude(), p.getLatitude());
                            }

                            // Close polygon if not closed
                            if (!coords[0].equals2D(coords[coords.length - 1])) {
                                Coordinate[] closedCoords = new Coordinate[coords.length + 1];
                                System.arraycopy(coords, 0, closedCoords, 0, coords.length);
                                closedCoords[closedCoords.length - 1] = coords[0];
                                coords = closedCoords;
                            }

                            LinearRing ring = gf.createLinearRing(coords);
                            org.locationtech.jts.geom.Polygon jtsPolygon = gf.createPolygon(ring);

                            Point currentPoint = gf.createPoint(new Coordinate(location.getLongitude(), location.getLatitude()));

                            if (!jtsPolygon.contains(currentPoint)) {
                                if (!isAlertSent) {
                                    sendRouteDeviationNotification();
                                    launchAlertPopup(); // optional
                                    isAlertSent = true;
                                }
                            } else {
                                isAlertSent = false; // reset if back inside
                            }

                        } catch (Exception e) {
                            Log.e("PolygonError", "Error processing polygon: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                }
            }
        };

        startForeground(NOTIFICATION_ID, getNotification());
        requestLocationUpdates();
    }

    private void sendRouteDeviationNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.warning)
                .setContentTitle("Route Deviation Detected")
                .setContentText("You have gone off your set path.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(999, builder.build());
        }
    }

    private void launchAlertPopup() {
        Intent alertIntent = new Intent(this, AlertOptionsActivity.class);
        alertIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(alertIntent);
    }

    private void requestLocationUpdates() {
        LocationRequest locationRequest = LocationRequest.create();
        locationRequest.setInterval(10000);
        locationRequest.setFastestInterval(5000);
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e("Permission", "Location permission not granted.");
            return;
        }

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Location Updates",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Used for background location tracking");

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification getNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("NIRBHAYA Location Service")
                .setContentText("Monitoring your safety in background")
                .setSmallIcon(R.drawable.ic_my_location)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        fusedLocationClient.removeLocationUpdates(locationCallback);
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
