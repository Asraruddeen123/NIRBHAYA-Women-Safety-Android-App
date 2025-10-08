package com.example.finalproject;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;

import com.example.finalproject.databinding.ActivityAboutUsBinding;

public class AboutUsActivity extends AppCompatActivity {

    private ActivityAboutUsBinding binding; // Declare View Binding object

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Inflate View Binding
        binding = ActivityAboutUsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Set up the toolbar with a back arrow
        setSupportActionBar(binding.toolbarAboutUs);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Setting content for the About Us page using View Binding
        binding.aboutUsText.setText(android.text.Html.fromHtml(
                "<b>NIRBHAYA</b> is more than just an app—it's a movement toward ensuring women's safety through the power of technology. Named after a symbol of strength and resilience, the app is designed to provide immediate support and smart solutions during vulnerable situations, especially while commuting or traveling alone.<br><br>" +

                        "<b>🔷 Our Mission</b><br>" +
                        "To empower women with smart safety tools that make them feel secure, connected, and confident at all times. We aim to build a world where women no longer have to compromise on their freedom or safety.<br><br>" +

                        "<b>🔷 Our Vision</b><br>" +
                        "To become a trusted companion for every woman by creating a digital shield that integrates safety, support, and communication into one seamless platform.<br><br>" +

                        "<b>🔷 The Problem We Address</b><br>" +
                        "In today's world, incidents of harassment and unsafe journeys are still far too common. Lack of quick communication or uncertain routes can put lives at risk. NIRBHAYA addresses these issues by offering real-time monitoring, emergency alert systems, and verified ride tracking.<br><br>" +

                        "<b>🔷 How NIRBHAYA Works</b><br>" +
                        "• <b>Set Destination:</b> User sets the drop location and app draws safest route.<br>" +
                        "• <b>Smart Geofence:</b> If deviated, app auto-triggers alerts to contacts and police.<br>" +
                        "• <b>Trusted Notifications:</b> Contacts get live updates of location and driver details.<br>" +
                        "• <b>QR Code Verification:</b> Vehicle & driver scanned before journey.<br><br>" +

                        "<b>🔷 Key Features</b><br>" +
                        "• <b>🚨 Panic Button:</b> One-tap SOS alert to trusted contacts and nearby police station<br>" +
                        "• <b>📍 Real-Time Tracking:</b> Constant location updates visible to selected contacts<br>" +
                        "• <b>🧭 Geofence Monitoring:</b> Alerts triggered if the user deviates from the selected route<br>" +
                        "• <b>🔍 QR Code Verification:</b> Scan vehicle and driver details before boarding<br>" +
                        "• <b>📨 Auto SMS:</b> Sends SMS with live location and vehicle details to contacts<br>" +
                        "• <b>👨‍👩‍👧‍👦 Trusted Circle:</b> Register 3 trusted contacts and a dynamic police contact<br>" +
                        "• <b>🕐 Timed Journey Monitoring:</b> Auto-alerts if the journey exceeds expected time<br>" +
                        "• <b>📶 Offline Support:</b> Sends SMS even without internet<br>" +
                        "• <b>🛠️ Easy Contact Editing:</b> Modify trusted contacts anytime<br>" +
                        "• <b>🧠 Smart Alert Filtering:</b> Avoids false alerts using intelligent logic<br><br>" +

                        "<b>🔷 Impact Statement</b><br>" +
                        "NIRBHAYA is built not only to react to danger but to prevent it. By combining location intelligence with instant communication, we are building a safer and more responsive ecosystem for women in distress. We believe that safety should be proactive—not reactive.<br><br>"


        ));
    }

        @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            // Handle back arrow click
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
