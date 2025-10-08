package com.example.finalproject;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.provider.Settings;
import android.telephony.SmsManager;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

public class HomeActivity extends AppCompatActivity {

    private static final String PREFERENCES_FILE = "user_session";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String USER_ID = "user_id";
    private static final int REQUEST_SMS_PERMISSION = 1;
    private static final int REQUEST_LOCATION_PERMISSION = 2;
    private static final String TAG = "HomeActivity";

    private Button btnHelp, btnQrScanner, btnDiscard, btnSetDestination;
    private FloatingActionButton fabEmergency;
    private DrawerLayout drawerLayout;
    private ActionBarDrawerToggle toggle;
    private NavigationView navigationView;
    private LinearLayout mainLayout;
    private TextView timerTextView;

    private long startTime;
    private boolean timerRunning = false;
    private DatabaseHelper dbHelper;
    private long elapsedTime = 0;
    private String scannedQrCodeData = "";
    private String destinationData = "";

    private FusedLocationProviderClient fusedLocationClient;
    private Handler timerHandler = new Handler(Looper.getMainLooper(), msg -> {
        if (timerRunning) updateTimer();
        return true;
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        checkUserSession();
        initializeUI();
        setupToolbarAndDrawer();
        setupButtonListeners();

        dbHelper = new DatabaseHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        new Handler().postDelayed(() -> {
            SharedPreferences prefs = getSharedPreferences("RoutePrefs", MODE_PRIVATE);
            boolean routeActive = prefs.getBoolean("route_active", false);
            boolean tripStarted = prefs.getBoolean("trip_started", false);
            if (routeActive && tripStarted) {
                startTime = prefs.getLong("start_time", System.currentTimeMillis());
                timerRunning = true;
                timerHandler.sendEmptyMessage(0);
                timerTextView.setVisibility(View.VISIBLE);
                btnDiscard.setVisibility(View.VISIBLE);
            }
        }, 5000);

        requestPermissions();
        checkForDestinationIntent();
        checkForDeviationIntent();
        checkRouteStatus();
        restoreScannedQrCode();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "geofence_channel",
                    "Geofence Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivityForResult(intent, 1234);
        }
    }
    private void triggerGeofenceAlert() {
        // Send standard notification
        Intent notifIntent = new Intent(this, HomeActivity.class);
        notifIntent.putExtra("DEVIATION_ALERT", true);
        notifIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notifIntent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "geofence_channel")
                .setSmallIcon(R.drawable.warning)
                .setContentTitle("Route Deviation Detected")
                .setContentText("You have deviated from the route. Tap to view.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(101, builder.build());

        // Start floating popup if permission granted
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)) {
            Intent overlayIntent = new Intent(this, FloatingPopupService.class);
            startService(overlayIntent);
        }
    }



    private void checkForDeviationIntent() {
        if (getIntent().getBooleanExtra("DEVIATION_ALERT", false)) {
            triggerDeviationAlert();
        }
    }

    private void checkUserSession() {
        SharedPreferences preferences = getSharedPreferences(PREFERENCES_FILE, MODE_PRIVATE);
        if (!preferences.getBoolean(KEY_IS_LOGGED_IN, false)) {
            navigateToLogin();
        }
    }

    private void initializeUI() {
        btnHelp = findViewById(R.id.btn_help);
        btnQrScanner = findViewById(R.id.btn_qr_scanner);
        btnDiscard = findViewById(R.id.btn_discard);
        fabEmergency = findViewById(R.id.fab);
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        mainLayout = findViewById(R.id.main_layout);
        timerTextView = findViewById(R.id.timer_text_view);
        btnSetDestination = findViewById(R.id.btn_set_destination);
    }

    private void setupToolbarAndDrawer() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (drawerLayout != null) {
            toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar,
                    R.string.navigation_drawer_open, R.string.navigation_drawer_close);
            drawerLayout.addDrawerListener(toggle);
            toggle.syncState();
        }

        if (navigationView != null) {
            navigationView.setNavigationItemSelectedListener(this::handleNavigationItemSelection);
        }
    }

    private void scanQrCode() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setOrientationLocked(false);
        integrator.setPrompt("Scan a QR Code");
        integrator.setCameraId(0);
        integrator.setBeepEnabled(true);
        integrator.setBarcodeImageEnabled(true);
        integrator.setCaptureActivity(PortraitCaptureActivity.class); // your QR activity
        integrator.initiateScan();
    }

    private void setupButtonListeners() {
        btnHelp.setOnClickListener(v -> triggerEmergency());
        fabEmergency.setOnClickListener(v -> triggerEmergency());
        btnQrScanner.setOnClickListener(v -> scanQrCode());
        btnDiscard.setOnClickListener(v -> discardQrData());
        btnSetDestination.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, SetDestinationActivity.class);
            btnSetDestination.setEnabled(false);
            startActivity(intent);
            new Handler().postDelayed(() -> btnSetDestination.setEnabled(true), 1000);
        });
    }

    private void checkForDestinationIntent() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("DESTINATION_SET")) {
            destinationData = intent.getStringExtra("DESTINATION_SET");
        }
    }

    private void checkRouteStatus() {
        SharedPreferences prefs = getSharedPreferences("RoutePrefs", MODE_PRIVATE);
        boolean routeActive = prefs.getBoolean("route_active", false);
        long savedStartTime = prefs.getLong("start_time", -1);
        if (routeActive && savedStartTime != -1) {
            startTime = savedStartTime;
            timerRunning = true;
            timerHandler.sendEmptyMessage(0);
            timerTextView.setVisibility(View.VISIBLE);
            btnDiscard.setVisibility(View.VISIBLE);
        }
    }

    private void restoreScannedQrCode() {
        SharedPreferences prefs = getSharedPreferences("RoutePrefs", MODE_PRIVATE);
        scannedQrCodeData = prefs.getString("qr_data", "");
        if (!scannedQrCodeData.isEmpty()) {
            btnQrScanner.setText(scannedQrCodeData);
            btnQrScanner.setEnabled(false);
        }
    }

    private void updateTimer() {
        elapsedTime = System.currentTimeMillis() - startTime;

        int seconds = (int) (elapsedTime / 1000) % 60;
        int minutes = (int) ((elapsedTime / (1000 * 60)) % 60);
        int hours = (int) ((elapsedTime / (1000 * 60 * 60)) % 24);

        String timeFormatted = String.format("%02d:%02d:%02d", hours, minutes, seconds);
        timerTextView.setText("Time: " + timeFormatted);

        timerHandler.sendEmptyMessageDelayed(0, 1000);
    }


    private void stopTimer() {
        timerRunning = false;
        timerHandler.removeMessages(0);
    }

    private void discardQrData() {
        getSharedPreferences("RoutePrefs", MODE_PRIVATE).edit().clear().apply();
        showToast("QR/Route data discarded and timer stopped!");
        btnQrScanner.setText("Scan QR Code");
        btnQrScanner.setEnabled(true);
        stopTimer();
        timerTextView.setVisibility(View.GONE);
        btnDiscard.setVisibility(View.GONE);
    }


    private boolean handleNavigationItemSelection(@NonNull MenuItem item) {
        int itemId = item.getItemId();

        if (itemId == R.id.nav_Profile) navigateToProfile();
        else if (itemId == R.id.nav_Contacts) navigateToContacts();
        else if (itemId == R.id.nav_Emergency) navigateToEmergency();
        else if (itemId == R.id.nav_AboutUs) navigateToAboutUs();
        else if (itemId == R.id.nav_Logout) handleLogout();
        else showToast("Unknown option selected");

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
    private void navigateToProfile() {
        startActivity(new Intent(this, ProfileActivity.class));
    }

    private void navigateToContacts() {
        int userId = getUserIdFromSession();
        if (userId != -1) {
            Intent intent = new Intent(this, ContactsActivity.class);
            intent.putExtra("user_id", userId);
            startActivity(intent);
        } else {
            showToast("No logged-in user.");
        }
    }

    private void navigateToEmergency() {
        startActivity(new Intent(this, EmergencyActivity.class));
    }

    private void navigateToAboutUs() {
        startActivity(new Intent(this, AboutUsActivity.class));
    }


    private void handleLogout() {
        getSharedPreferences(PREFERENCES_FILE, MODE_PRIVATE).edit().clear().apply();
        navigateToLogin();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void triggerEmergency() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            showToast("SMS permission not granted.");
            return;
        }

        int userId = getUserIdFromSession();
        if (userId == -1) {
            showToast("No logged-in user.");
            return;
        }

        String[] contacts = dbHelper.getEmergencyContactsByUserId(userId);
        if (contacts == null || contacts.length == 0) {
            showToast("No emergency contacts found.");
            return;
        }

        getCurrentLocation(location -> {
            String helpMessage = "Emergency! Help needed.\nQR/Destination: " +
                    (scannedQrCodeData.isEmpty() ? destinationData : scannedQrCodeData) +
                    "\nLocation: https://maps.google.com/?q=" + location.getLatitude() + "," + location.getLongitude();
            for (String contact : contacts) {
                sendSms(contact, helpMessage);
            }
            showToast("Emergency message sent with location.");
        });
    }

    private void getCurrentLocation(LocationCallback callback) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION_PERMISSION);
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                callback.onLocationReceived(location);
            } else {
                showToast("Unable to get current location.");
            }
        });
    }

    interface LocationCallback {
        void onLocationReceived(Location location);
    }

    private int getUserIdFromSession() {
        SharedPreferences preferences = getSharedPreferences(PREFERENCES_FILE, MODE_PRIVATE);
        return preferences.getInt(USER_ID, -1);
    }

    private void sendSms(String phoneNumber, String message) {
        try {
            SmsManager.getDefault().sendTextMessage(phoneNumber, null, message, null, null);
            Log.d(TAG, "SMS sent to " + phoneNumber);
        } catch (Exception e) {
            Log.e(TAG, "SMS failed", e);
            showToast("Failed to send SMS to " + phoneNumber);
        }
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void requestPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION},
                    REQUEST_SMS_PERMISSION);
        }
    }

    public void triggerDeviationAlert() {
        showToast("You have deviated from the route!");
        Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(1000, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(1000);
            }
        }
        triggerEmergency();
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            finishAffinity();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopTimer();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() != null) {
                scannedQrCodeData = result.getContents();

                // Display on button
                btnQrScanner.setText(scannedQrCodeData);
                btnQrScanner.setEnabled(false);

                // Save to shared preferences
                SharedPreferences.Editor editor = getSharedPreferences("RoutePrefs", MODE_PRIVATE).edit();
                editor.putString("qr_data", scannedQrCodeData);
                editor.apply();

                // Save to database
                int userId = getUserIdFromSession();
                if (userId != -1) {
                    dbHelper.saveQrCodeForUser(userId, scannedQrCodeData, System.currentTimeMillis());

                }

                showToast("QR Code scanned and saved.");
            } else {
                showToast("No QR code found.");
            }
        }
    }

}



















