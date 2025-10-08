//package com.example.finalproject;
//
//import android.content.Intent;
//import android.database.Cursor;
//import android.os.Bundle;
//import android.util.Log;  // Added for debugging
//import android.view.MenuItem; // Import this for handling the back arrow click
//import android.widget.ImageView;
//import android.widget.TextView;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.appcompat.widget.Toolbar;
//
//public class ProfileActivity extends AppCompatActivity {
//
//    private TextView usernameTextView, emailTextView, phoneTextView, passwordTextView;
//    private ImageView profileImageView;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.profile_activity); // Ensure this layout contains the required TextViews and ImageView
//
//        // Initialize the Toolbar
//        Toolbar toolbar = findViewById(R.id.toolbar);
//        setSupportActionBar(toolbar);  // Set the toolbar as the action bar
//
//        // Enable the back arrow
//        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
//        getSupportActionBar().setTitle("Profile");  // Set the title of the toolbar
//
//        // Initialize views
//        usernameTextView = findViewById(R.id.usernameTextView);
//        emailTextView = findViewById(R.id.emailTextView);
//        phoneTextView = findViewById(R.id.phoneTextView);
//        passwordTextView = findViewById(R.id.passwordTextView);
//        profileImageView = findViewById(R.id.profileImageView);
//
//        // Get the logged-in username from the intent
//        Intent intent = getIntent();
//        String loggedInUsername = intent.getStringExtra("username");
//
//        if (loggedInUsername == null) {
//            Log.e("ProfileActivity", "Username is null");
//            return;  // Exit the activity if no username is passed
//        }
//
//        // Get the user data from the database
//        DatabaseHelper dbHelper = new DatabaseHelper(this);
//        Cursor cursor = dbHelper.getUserByUsername(loggedInUsername);
//
//        if (cursor == null) {
//            Log.e("ProfileActivity", "Cursor is null");
//            return;  // Exit if cursor is null
//        }
//
//        // If a matching user is found
//        if (cursor.moveToFirst()) {
//            String username = cursor.getString(cursor.getColumnIndex(DatabaseHelper.COLUMN_USERNAME));
//            String email = cursor.getString(cursor.getColumnIndex(DatabaseHelper.COLUMN_EMAIL));
//            String phone = cursor.getString(cursor.getColumnIndex(DatabaseHelper.COLUMN_PHONE));
//            String password = cursor.getString(cursor.getColumnIndex(DatabaseHelper.COLUMN_PASSWORD));
//            String imageUri = cursor.getString(cursor.getColumnIndex(DatabaseHelper.COLUMN_IMAGE_URI));
//
//            // Display the data in the views
//            usernameTextView.setText(username);
//            emailTextView.setText(email);
//            phoneTextView.setText(phone);
//            passwordTextView.setText(password);
//
//            // Set the image URI in the ImageView (Use Picasso or Glide if needed)
//            if (imageUri != null && !imageUri.isEmpty()) {
//                profileImageView.setImageURI(android.net.Uri.parse(imageUri));
//            } else {
//                profileImageView.setImageResource(R.drawable.baseline_person_24);  // Placeholder if no image is available
//            }
//        } else {
//            Log.e("ProfileActivity", "No user found with username: " + loggedInUsername);
//            // Handle case when no user data is found (cursor is empty)
//            usernameTextView.setText("No user found.");
//            emailTextView.setText("No data available.");
//            phoneTextView.setText("No data available.");
//            passwordTextView.setText("No data available.");
//            profileImageView.setImageResource(R.drawable.baseline_person_24);  // Set a default placeholder image
//        }
//
//        // Close the cursor
//        cursor.close();
//    }
//
//    // Handle the back arrow click in the toolbar
//    @Override
//    public boolean onOptionsItemSelected(MenuItem item) {
//        switch (item.getItemId()) {
//            case android.R.id.home:
//                // Navigate back to the navigation bar or previous screen
//                Intent intent = new Intent(ProfileActivity.this, HomeActivity.class);  // Replace with your main or navigation screen
//                startActivity(intent);
//                finish();  // Close the current activity
//                return true;
//            default:
//                return super.onOptionsItemSelected(item);
//        }
//    }
//}
package com.example.finalproject;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;

public class ProfileActivity extends AppCompatActivity {

    private TextView textViewUsername, textViewEmail, textViewPhone;
    private ImageView imageViewProfilePicture;
    private Toolbar toolbar;

    private static final String PREFERENCES_FILE = "user_session";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_PHONE = "user_phone";
    private static final String KEY_USER_IMAGE_URI = "user_image_uri";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.profile_activity);

        // Initialize UI elements
        textViewUsername = findViewById(R.id.usernameTextView);
        textViewEmail = findViewById(R.id.emailTextView);
        textViewPhone = findViewById(R.id.phoneTextView);
        imageViewProfilePicture = findViewById(R.id.profileImageView);
        toolbar = findViewById(R.id.toolbar);

        // Set up the toolbar as the action bar
        setSupportActionBar(toolbar);
        // Enable the back button in the toolbar
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        // Set the page title
        getSupportActionBar().setTitle("Profile");

        // Retrieve user data from SharedPreferences
        SharedPreferences preferences = getSharedPreferences(PREFERENCES_FILE, MODE_PRIVATE);
        String username = preferences.getString(KEY_USER_NAME, "Default Name");
        String email = preferences.getString(KEY_USER_EMAIL, "Default Email");
        String phone = preferences.getString(KEY_USER_PHONE, "Default Phone");
        String imageUri = preferences.getString(KEY_USER_IMAGE_URI, "");

        // Set data to views
        textViewUsername.setText(username);
        textViewEmail.setText(email);
        textViewPhone.setText(phone);

        // Load profile image if available
        if (imageUri != null && !imageUri.isEmpty()) {
            Glide.with(this)
                    .load(imageUri)
                    .into(imageViewProfilePicture);
        }

        MaterialButton btnEditProfile = findViewById(R.id.btnEditProfile);

        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            intent.putExtra("username", textViewUsername.getText().toString());
            intent.putExtra("email", textViewEmail.getText().toString());
            intent.putExtra("phone", textViewPhone.getText().toString());
            intent.putExtra("imageUri", getSharedPreferences(PREFERENCES_FILE, MODE_PRIVATE)
                    .getString(KEY_USER_IMAGE_URI, ""));
            startActivityForResult(intent, 100); // ✅ use this
        });






    }



    // Handle the back arrow click
    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                // Navigate to HomeActivity when back arrow is clicked
                Intent intent = new Intent(ProfileActivity.this, HomeActivity.class);

                startActivityForResult(intent, 100);

                finish(); // Close ProfileActivity
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            String updatedUsername = data.getStringExtra("updated_username");
            String updatedEmail = data.getStringExtra("updated_email");
            String updatedPhone = data.getStringExtra("updated_phone");
            String updatedImageUri = data.getStringExtra("updated_image_uri");

            // Update views
            textViewUsername.setText(updatedUsername);
            textViewEmail.setText(updatedEmail);
            textViewPhone.setText(updatedPhone);

            // Update image
            if (updatedImageUri != null && !updatedImageUri.isEmpty()) {
                Glide.with(this)
                        .load(updatedImageUri)
                        .skipMemoryCache(true)
                        .into(imageViewProfilePicture);
            }

            // Update SharedPreferences
            getSharedPreferences("user_session", MODE_PRIVATE).edit()
                    .putString("user_name", updatedUsername)
                    .putString("user_email", updatedEmail)
                    .putString("user_phone", updatedPhone)
                    .putString("user_image_uri", updatedImageUri)
                    .apply();
        }
    }


}
