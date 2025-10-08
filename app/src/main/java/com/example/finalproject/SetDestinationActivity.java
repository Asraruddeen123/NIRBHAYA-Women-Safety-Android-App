package com.example.finalproject;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;
import org.osmdroid.views.overlay.Polyline;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class SetDestinationActivity extends AppCompatActivity {
    private static final int LOCATION_PERMISSION_REQUEST = 1;
    private static final int REQUEST_BACKGROUND_LOCATION_PERMISSION = 2001;
    private static final String GEOFENCE_CHANNEL_ID = "geofence_channel";

    private org.locationtech.jts.geom.Geometry redJtsPolygon = null;

    private final org.locationtech.jts.geom.GeometryFactory geometryFactory = new org.locationtech.jts.geom.GeometryFactory();


    private MapView mapView;
    private GeoPoint userLocation;
    private GeoPoint fixedSourceLocation = null;
    private Marker userMarker;
    private List<GeoPoint> mainRoutePoints = new ArrayList<>();
    private List<Polyline> routePolylines = new ArrayList<>();
    private Polygon redPolygon = null;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private EditText destinationInput;
    private Button confirmButton, goButton, clearButton;
    private ImageButton recenterButton;

    private boolean manualRouteConfirmation = false;
    private boolean alertTriggered = false;

    private GeofencingClient geofencingClient;
    private PendingIntent geofencePendingIntent;


    private LinearLayout routeInfoLayout;
    private TextView routeInfoText;

    private final String API_KEY = "3a13a7d9-0f7e-475d-8155-13669ed244c2";
    private boolean firstLocationUpdate = true;
    private boolean shouldLoadSavedRoute = false;

    // NEW: Track if alert is ongoing (to prevent duplicate alerts for same deviation)
    public static boolean isAlertOngoing = false;

    // NEW: Keep last alert point to detect if new deviation is far enough to retrigger
    private GeoPoint lastAlertPoint = null;

    @SuppressLint("MissingPermission")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(getApplicationContext(), PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));
        Configuration.getInstance().setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_set_destination);

        mapView = findViewById(R.id.map);
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setVisibility(View.INVISIBLE);

        destinationInput = findViewById(R.id.destinationInput);
        confirmButton = findViewById(R.id.btnConfirmDestination);
        goButton = findViewById(R.id.btnGo);
        clearButton = findViewById(R.id.btnClearRoute);
        recenterButton = findViewById(R.id.btnRecenter);
        routeInfoLayout = findViewById(R.id.routeInfoLayout);
        routeInfoText = findViewById(R.id.routeInfoText);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        geofencingClient = LocationServices.getGeofencingClient(this);

        createNotificationChannel();

        SharedPreferences prefs = getSharedPreferences("RoutePrefs", MODE_PRIVATE);
        if (prefs.getBoolean("route_active", false)) {
            shouldLoadSavedRoute = true;
            destinationInput.setVisibility(View.GONE);
            confirmButton.setVisibility(View.GONE);
            goButton.setVisibility(View.VISIBLE);
            clearButton.setVisibility(View.VISIBLE);
        } else {
            clearButton.setVisibility(View.GONE);
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST);
        } else {
            startLocationUpdates();
            checkAndRequestBackgroundLocationPermission();
        }

        confirmButton.setOnClickListener(v -> {
            String dest = destinationInput.getText().toString().trim();
            if (!dest.isEmpty()) {
                fixedSourceLocation = userLocation;
                saveSourceToPrefs(fixedSourceLocation);


                manualRouteConfirmation = true;
                geocodeDestination(dest);
            } else {
                Toast.makeText(this, "Enter a destination", Toast.LENGTH_SHORT).show();
            }

        });

        goButton.setOnClickListener(v -> {
            if (!mainRoutePoints.isEmpty()) {
                fixedSourceLocation = userLocation;
                GeoPoint destination = mainRoutePoints.get(mainRoutePoints.size() - 1);
                saveRouteToPrefs(destination);

                if (fixedSourceLocation != null) {
                    addGeofence(fixedSourceLocation); // ✅ Added here\

                    Intent serviceIntent = new Intent(this, LocationForegroundService.class);
                    ContextCompat.startForegroundService(this, serviceIntent);
                }

                SharedPreferences.Editor editor = prefs.edit();
                editor.putBoolean("trip_started", true);
                if (!prefs.contains("start_time")) {
                    editor.putLong("start_time", System.currentTimeMillis());
                }
                editor.apply();

                // Reset alert flags on new trip start
                isAlertOngoing = false;
                lastAlertPoint = null;
                alertTriggered = false;

                if (fusedLocationClient != null && locationCallback != null) {
                    fusedLocationClient.removeLocationUpdates(locationCallback);
                }

                Intent intent = new Intent(SetDestinationActivity.this, HomeActivity.class);
                intent.putExtra("tripStarted", true);
                intent.putExtra("destination_lat", destination.getLatitude());
                intent.putExtra("destination_lng", destination.getLongitude());
                startActivity(intent);
                finish();
            }
        });

        clearButton.setOnClickListener(v -> {
            SharedPreferences.Editor editor = getSharedPreferences("RoutePrefs", MODE_PRIVATE).edit();
            editor.clear().apply();

            // ✅ Stop foreground service when route is cleared
            Intent stopIntent = new Intent(this, LocationForegroundService.class);
            stopService(stopIntent);

            mainRoutePoints.clear();
            alertTriggered = false;

            mapView.getOverlays().removeAll(routePolylines);
            if (redPolygon != null) {
                mapView.getOverlays().remove(redPolygon);
                redPolygon = null;
            }
            routePolylines.clear();

            // Reset alert flags when clearing route
            isAlertOngoing = false;
            lastAlertPoint = null;

            Toast.makeText(this, "Route cleared", Toast.LENGTH_SHORT).show();

            destinationInput.setVisibility(View.VISIBLE);
            confirmButton.setVisibility(View.VISIBLE);
            goButton.setVisibility(View.VISIBLE);
            clearButton.setVisibility(View.GONE);

            mapView.invalidate();
        });

        recenterButton.setOnClickListener(v -> {
            if (userLocation != null) {
                mapView.getController().setZoom(17.0);
                mapView.getController().setCenter(userLocation);
            }
        });
    }




    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        LocationRequest req = LocationRequest.create().setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY).setInterval(5000);
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult res) {
                Location loc = res.getLastLocation();
                if (loc == null) return;
                userLocation = new GeoPoint(loc.getLatitude(), loc.getLongitude());

                runOnUiThread(() -> {
                    if (userMarker != null) mapView.getOverlays().remove(userMarker);
                    userMarker = new Marker(mapView);
                    userMarker.setIcon(getResources().getDrawable(R.drawable.assistant_navigation));
                    userMarker.setPosition(userLocation);
                    userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
                    userMarker.setTitle("You are here");
                    userMarker.setInfoWindow(null);
                    mapView.getOverlays().add(userMarker);

                    if (firstLocationUpdate) {
                        mapView.getController().setZoom(17.0);
                        mapView.getController().setCenter(userLocation);
                        mapView.setVisibility(View.VISIBLE);
                        firstLocationUpdate = false;
                    }

                    if (shouldLoadSavedRoute) {
                        SharedPreferences prefs = getSharedPreferences("RoutePrefs", MODE_PRIVATE);
                        GeoPoint source = new GeoPoint(Double.parseDouble(prefs.getString("source_lat", "0")),
                                Double.parseDouble(prefs.getString("source_lng", "0")));
                        GeoPoint destination = new GeoPoint(Double.parseDouble(prefs.getString("destination_lat", "0")),
                                Double.parseDouble(prefs.getString("destination_lng", "0")));
                        drawRoutes(source, destination);
                        shouldLoadSavedRoute = false;
                    }

                    if (redJtsPolygon != null &&
                            !redJtsPolygon.contains(
                                    geometryFactory.createPoint(
                                            new org.locationtech.jts.geom.Coordinate(userLocation.getLongitude(), userLocation.getLatitude())
                                    )
                            ) &&
                            !isAlertOngoing) {

                        if (lastAlertPoint == null || distanceBetween(userLocation, lastAlertPoint) > 100) {
                            isAlertOngoing = true;
                            lastAlertPoint = userLocation;
                            triggerGeofenceAlert();
                        }
                    }



                    mapView.invalidate();
                });
            }
        };
        fusedLocationClient.requestLocationUpdates(req, locationCallback, null);
    }

    // Helper to calculate distance between GeoPoints in meters
    private double distanceBetween(GeoPoint p1, GeoPoint p2) {
        float[] results = new float[1];
        Location.distanceBetween(p1.getLatitude(), p1.getLongitude(), p2.getLatitude(), p2.getLongitude(), results);
        return results[0];
    }

    private boolean isUserOnRoute(GeoPoint userLoc, List<GeoPoint> routePoints, double thresholdMeters) {
        for (GeoPoint point : routePoints) {
            float[] results = new float[1];
            Location.distanceBetween(userLoc.getLatitude(), userLoc.getLongitude(), point.getLatitude(), point.getLongitude(), results);
            if (results[0] <= thresholdMeters) return true;
        }
        return false;
    }

    private void saveSourceToPrefs(GeoPoint source) {
        SharedPreferences.Editor editor = getSharedPreferences("RoutePrefs", MODE_PRIVATE).edit();
        editor.putString("source_lat", String.valueOf(source.getLatitude()));
        editor.putString("source_lng", String.valueOf(source.getLongitude()));
        editor.apply();
    }

    private void saveRouteToPrefs(GeoPoint destination) {
        SharedPreferences.Editor editor = getSharedPreferences("RoutePrefs", MODE_PRIVATE).edit();
        editor.putString("destination_lat", String.valueOf(destination.getLatitude()));
        editor.putString("destination_lng", String.valueOf(destination.getLongitude()));
        editor.putBoolean("route_active", true);
        editor.apply();
    }

    private void checkAndRequestBackgroundLocationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                new AlertDialog.Builder(this)
                        .setTitle("Background Location Needed")
                        .setMessage("To detect if you go off the route, please allow background location access.")
                        .setPositiveButton("Allow", (dialog, which) -> ActivityCompat.requestPermissions(this,
                                new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, REQUEST_BACKGROUND_LOCATION_PERMISSION))
                        .setNegativeButton("Deny", (dialog, which) -> Toast.makeText(this, "Background location is required.", Toast.LENGTH_LONG).show())
                        .show();
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(GEOFENCE_CHANNEL_ID, "Geofence Alerts", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("Notifications for geofence events");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void geocodeDestination(String locationName) {
        try {
            List<Address> list = new Geocoder(this).getFromLocationName(locationName, 1);
            if (list != null && !list.isEmpty()) {
                drawRoutes(fixedSourceLocation, new GeoPoint(list.get(0).getLatitude(), list.get(0).getLongitude()));
            } else {
                Toast.makeText(this, "Location not found", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "Geocoding failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void drawRoutes(GeoPoint start, GeoPoint end) {
        String url = "https://graphhopper.com/api/1/route?point=" + start.getLatitude() + "," + start.getLongitude()
                + "&point=" + end.getLatitude() + "," + end.getLongitude()
                + "&profile=car&points_encoded=false&alternative_routes.max_paths=1&key=" + API_KEY;

        new OkHttpClient().newCall(new Request.Builder().url(url).build()).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> Toast.makeText(SetDestinationActivity.this, "Failed to fetch route", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) return;

                try {
                    JSONObject obj = new JSONObject(response.body().string());
                    JSONArray coords = obj.getJSONArray("paths").getJSONObject(0).getJSONObject("points").getJSONArray("coordinates");
                    List<GeoPoint> points = new ArrayList<>();

                    for (int j = 0; j < coords.length(); j++) {
                        JSONArray pt = coords.getJSONArray(j);
                        points.add(new GeoPoint(pt.getDouble(1), pt.getDouble(0)));
                    }

                    runOnUiThread(() -> {
                        mapView.getOverlays().removeAll(routePolylines);
                        if (redPolygon != null) mapView.getOverlays().remove(redPolygon);

                        routePolylines.clear();
                        mainRoutePoints.clear();
                        drawStaticPolyline(points);
                        // Draw dotted line from actual GPS to route start point
                        if (userLocation != null && !points.isEmpty()) {
                            List<GeoPoint> connectionLine = new ArrayList<>();
                            connectionLine.add(userLocation); // your real location
                            connectionLine.add(points.get(0)); // first point of snapped route

                            Polyline connection = new Polyline();
                            connection.setPoints(connectionLine);
                            connection.setColor(Color.GRAY);
                            connection.setWidth(5f);
                            connection.getOutlinePaint().setPathEffect(new android.graphics.DashPathEffect(new float[]{10, 10}, 0)); // dotted line

                            mapView.getOverlays().add(connection);
                            routePolylines.add(connection); // optional if you want to clear later
                        }


                        if (userLocation != null) {
                            points.add(0, userLocation); // ensure your actual starting point is in the buffer
                        }
                        redPolygon = createBufferedPolygonFromJTS(points, 70); // optionally increase buffer size
                        mapView.getOverlays().add(redPolygon);

                        try {
                            JSONArray polygonPoints = new JSONArray();
                            for (GeoPoint point : redPolygon.getActualPoints()) {
                                JSONObject pointObj = new JSONObject();
                                pointObj.put("lat", point.getLatitude());
                                pointObj.put("lng", point.getLongitude());
                                polygonPoints.put(pointObj);

                            }
                            SharedPreferences.Editor editor = getSharedPreferences("RoutePrefs", MODE_PRIVATE).edit();
                            editor.putString("buffer_polygon", polygonPoints.toString());
                            editor.apply();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }


                        mapView.invalidate();

                        alertTriggered = false;

                        // Reset alert flags on new route
                        isAlertOngoing = false;
                        lastAlertPoint = null;
                    });

                } catch (JSONException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private void drawStaticPolyline(List<GeoPoint> points) {
        Polyline polyline = new Polyline();
        polyline.setColor(Color.BLUE);
        polyline.setWidth(8f);
        polyline.setPoints(points);
        mapView.getOverlays().add(polyline);
        routePolylines.add(polyline);
        mainRoutePoints.clear();
        mainRoutePoints.addAll(points);
    }

    private Polygon createBufferedPolygonFromJTS(List<GeoPoint> geoPoints, double bufferMeters) {
        org.locationtech.jts.geom.GeometryFactory gf = new org.locationtech.jts.geom.GeometryFactory();
        org.locationtech.jts.geom.Coordinate[] coords = new org.locationtech.jts.geom.Coordinate[geoPoints.size()];

        for (int i = 0; i < geoPoints.size(); i++) {
            coords[i] = new org.locationtech.jts.geom.Coordinate(geoPoints.get(i).getLongitude(), geoPoints.get(i).getLatitude());
        }

        org.locationtech.jts.geom.LineString line = gf.createLineString(coords);
        org.locationtech.jts.geom.Geometry buffer = line.buffer(bufferMeters / 111320.0);

        // Store JTS polygon for contains check
        redJtsPolygon = buffer;

        // Convert to OSM Polygon to draw
        List<GeoPoint> polygonPoints = new ArrayList<>();
        for (org.locationtech.jts.geom.Coordinate c : buffer.getCoordinates()) {
            polygonPoints.add(new GeoPoint(c.y, c.x));
        }

        Polygon osmPolygon = new Polygon();
        osmPolygon.setPoints(polygonPoints);
        osmPolygon.setFillColor(0x33FF0000);
        osmPolygon.setStrokeColor(Color.RED);
        osmPolygon.setStrokeWidth(2f);
        return osmPolygon;
    }

    @SuppressLint("MissingPermission")
    private void addGeofence(GeoPoint location) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Location permission not granted", Toast.LENGTH_SHORT).show();
            return;
        }

        Geofence geofence = new Geofence.Builder()
                .setRequestId("source_geofence")
                .setCircularRegion(location.getLatitude(), location.getLongitude(), 100) // radius 100m
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_EXIT)
                .build();

        GeofencingRequest geofencingRequest = new GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_EXIT)
                .addGeofence(geofence)
                .build();

        geofencingClient.addGeofences(geofencingRequest, getGeofencePendingIntent())
                .addOnSuccessListener(unused -> Toast.makeText(this, "Geofence added", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to add geofence: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
    private PendingIntent getGeofencePendingIntent() {
        if (geofencePendingIntent != null) return geofencePendingIntent;

        Intent intent = new Intent(this, GeofenceBroadcastReceiver.class);
        geofencePendingIntent = PendingIntent.getBroadcast(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        return geofencePendingIntent;
    }
    private void triggerGeofenceAlert() {
        // 1. Show popup
        Intent popupIntent = new Intent(this, AlertOptionsActivity.class);
        popupIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(popupIntent);

        // 2. Show notification as backup
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, popupIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "geofence_channel")
                .setSmallIcon(R.drawable.warning)
                .setContentTitle("You deviated from the route!")
                .setContentText("Tap to take action.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(1001, builder.build());
    }



}
