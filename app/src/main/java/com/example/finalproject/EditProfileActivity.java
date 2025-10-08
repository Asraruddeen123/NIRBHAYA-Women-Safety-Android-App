package com.example.finalproject;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;

public class EditProfileActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    private ImageView profileImageView;
    private EditText editUsername, editEmail, editPhone;
    private Button btnChangePhoto, btnSaveChanges;

    private Uri imageUri;

    private DatabaseHelper dbHelper;
    private String currentUsername;  // old username for locating user row

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.edit_profile_activity);

        profileImageView = findViewById(R.id.editProfileImageView);
        editUsername = findViewById(R.id.editUsername);
        editEmail = findViewById(R.id.editEmail);
        editPhone = findViewById(R.id.editPhone);
        btnChangePhoto = findViewById(R.id.btnChangePhoto);
        btnSaveChanges = findViewById(R.id.btnSaveChanges);

        dbHelper = new DatabaseHelper(this);

        // Load current data from SharedPreferences
        currentUsername = getSharedPreferences("user_session", MODE_PRIVATE).getString("user_name", "");
        String email = getSharedPreferences("user_session", MODE_PRIVATE).getString("user_email", "");
        String phone = getSharedPreferences("user_session", MODE_PRIVATE).getString("user_phone", "");
        String image = getSharedPreferences("user_session", MODE_PRIVATE).getString("user_image_uri", "");

        editUsername.setText(currentUsername);
        editEmail.setText(email);
        editPhone.setText(phone);

        if (image != null && !image.isEmpty()) {
            imageUri = Uri.parse(image);
            Glide.with(this).load(imageUri).into(profileImageView);
        }

        btnChangePhoto.setOnClickListener(v -> openImagePicker());

        btnSaveChanges.setOnClickListener(v -> saveProfileChanges());
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            imageUri = data.getData();

            // Show the selected image immediately using Glide
            Glide.with(this)
                    .load(imageUri)
                    .into(profileImageView);
        }
    }


    private void saveProfileChanges() {
        String newUsername = editUsername.getText().toString().trim();
        String newEmail = editEmail.getText().toString().trim();
        String newPhone = editPhone.getText().toString().trim();
        String newImageUri = (imageUri != null) ? imageUri.toString() : "";

        if (newUsername.isEmpty() || newEmail.isEmpty() || newPhone.isEmpty()) {
            Toast.makeText(this, "All fields are required!", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean updated = dbHelper.updateUserProfile(currentUsername, newUsername, newEmail, newPhone, newImageUri);

        if (updated) {
            // Update SharedPreferences
            getSharedPreferences("user_session", MODE_PRIVATE).edit()
                    .putString("user_name", newUsername)
                    .putString("user_email", newEmail)
                    .putString("user_phone", newPhone)
                    .putString("user_image_uri", newImageUri)
                    .apply();

            Toast.makeText(this, "Profile updated successfully!", Toast.LENGTH_SHORT).show();

            Intent resultIntent = new Intent();
            resultIntent.putExtra("updated_username", newUsername);
            resultIntent.putExtra("updated_email", newEmail);
            resultIntent.putExtra("updated_phone", newPhone);
            resultIntent.putExtra("updated_image_uri", newImageUri);
            setResult(RESULT_OK, resultIntent); // send data back
            finish();
            // go back to ProfileActivity

        } else {
            Toast.makeText(this, "Failed to update profile.", Toast.LENGTH_SHORT).show();
        }
    }
}
