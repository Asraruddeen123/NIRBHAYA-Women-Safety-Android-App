package com.example.finalproject;

import android.content.ContentValues;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;

public class RegisterActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;
    private DatabaseHelper dbHelper;
    private Uri imageUri;
    private static final String TAG = "RegisterActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Initialize views
        EditText etName = findViewById(R.id.username);
        EditText etEmail = findViewById(R.id.EMail);
        EditText etPassword = findViewById(R.id.password);
        EditText etPhone = findViewById(R.id.phone);
        ImageView imageView = findViewById(R.id.imageView);
        Button btnRegister = findViewById(R.id.RegisterButton);
        TextView tvLogin = findViewById(R.id.tvlogin);

        // Initialize database helper
        dbHelper = new DatabaseHelper(this);

        // Handle image selection
        imageView.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        });

        btnRegister.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            String phone = etPhone.getText().toString().trim();

            // Check if any field is empty
            if (name.isEmpty() || email.isEmpty() || password.isEmpty() || phone.isEmpty() || imageUri == null) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            // Validate email
            if (!email.contains("@")) {
                Toast.makeText(this, "Invalid email. '@' is required", Toast.LENGTH_SHORT).show();
                return;
            }

            // Validate phone number
            if (phone.length() != 10 || !phone.matches("[0-9]{10}")) {
                Toast.makeText(this, "Phone number must be exactly 10 digits", Toast.LENGTH_SHORT).show();
                return;
            }

            // Validate password
            if (password.length() < 6) {
                Toast.makeText(this, "Password must be at least 6 characters long", Toast.LENGTH_SHORT).show();
                return;
            }

            // Password complexity check (optional)
            if (!password.matches(".*[A-Z].*") || !password.matches(".*[a-z].*") || !password.matches(".*[0-9].*") || !password.matches(".*[!@#$%^&*()].*")) {
                Toast.makeText(this, "Password must contain upper case, lower case, numbers, and special characters", Toast.LENGTH_SHORT).show();
                return;
            }

            // Check if email or phone is already registered
            if (dbHelper.isEmailRegistered(email)) {
                Toast.makeText(this, "Email is already registered", Toast.LENGTH_SHORT).show();
                return;
            }

            if (dbHelper.isPhoneRegistered(phone)) {
                Toast.makeText(this, "Phone number is already registered", Toast.LENGTH_SHORT).show();
                return;
            }

            // Copy image to internal storage
            String imagePath = saveImageToInternalStorage(imageUri);

            // Insert user data into the database
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            ContentValues values = new ContentValues();
            values.put(DatabaseHelper.COLUMN_USERNAME, name);
            values.put(DatabaseHelper.COLUMN_EMAIL, email);
            values.put(DatabaseHelper.COLUMN_PASSWORD, password);
            values.put(DatabaseHelper.COLUMN_PHONE, phone);
            values.put(DatabaseHelper.COLUMN_IMAGE_URI, imagePath);

            long result = db.insert(DatabaseHelper.TABLE_USERS, null, values);

            if (result != -1) {
                Toast.makeText(this, "Registered Successfully!", Toast.LENGTH_SHORT).show();
                // Navigate back to Login Activity after successful registration
                Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Registration failed", Toast.LENGTH_SHORT).show();
            }
        });

        tvLogin.setOnClickListener(v -> {
            Intent intent = new Intent(RegisterActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            ImageView imageView = findViewById(R.id.imageView);
            imageView.setImageURI(imageUri);
        }
    }

    private String saveImageToInternalStorage(Uri imageUri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            String fileName = "IMG_" + new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".jpg";
            File directory = getFilesDir();
            File file = new File(directory, fileName);

            OutputStream outputStream = new FileOutputStream(file);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            inputStream.close();
            outputStream.close();
            return file.getAbsolutePath();

        } catch (IOException e) {
            e.printStackTrace();
            Log.e(TAG, "Error saving image to internal storage", e);
            return null;
        }
    }
}
