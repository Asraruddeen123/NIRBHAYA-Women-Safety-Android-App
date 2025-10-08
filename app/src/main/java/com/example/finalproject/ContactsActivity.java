package com.example.finalproject;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class ContactsActivity extends AppCompatActivity {

    private static final int PICK_CONTACT_REQUEST1 = 1;
    private static final int PICK_CONTACT_REQUEST2 = 2;
    private static final int PICK_CONTACT_REQUEST3 = 3;

    private TextView tvContact1, tvContact2, tvContact3;
    private Button btnSelectContact1, btnSelectContact2, btnSelectContact3;
    private Button saveButton, editButton;
    private int currentUserId;

    private String contactName1, contactPhone1;
    private String contactName2, contactPhone2;
    private String contactName3, contactPhone3;

    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.contacts_activity);

        // Toolbar setup
        Toolbar toolbar = findViewById(R.id.toolbarContacts);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);  // Enables the back arrow
            getSupportActionBar().setTitle("Select Contacts");
        }

        // Get the current user ID from SharedPreferences
        SharedPreferences sharedPreferences = getSharedPreferences("user_session", MODE_PRIVATE);
        currentUserId = sharedPreferences.getInt(LoginActivity.getUserIdKey(), -1); // Use the getter method

        if (currentUserId == -1) {
            Toast.makeText(this, "Invalid user session. Please log in again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        Log.d("ContactsActivity", "Current USER_ID: " + currentUserId);

        // Initializing views
        tvContact1 = findViewById(R.id.tvContact1);
        tvContact2 = findViewById(R.id.tvContact2);
        tvContact3 = findViewById(R.id.tvContact3);
        btnSelectContact1 = findViewById(R.id.btnSelectContact1);
        btnSelectContact2 = findViewById(R.id.btnSelectContact2);
        btnSelectContact3 = findViewById(R.id.btnSelectContact3);
        saveButton = findViewById(R.id.btnSaveContacts);
        editButton = findViewById(R.id.btnEditContacts);

        databaseHelper = new DatabaseHelper(this);

        // Initially hide edit and save buttons
        editButton.setVisibility(View.GONE);
        saveButton.setVisibility(View.GONE);

        // Setting up listeners for selecting contacts
        btnSelectContact1.setOnClickListener(v -> selectContact(PICK_CONTACT_REQUEST1));
        btnSelectContact2.setOnClickListener(v -> selectContact(PICK_CONTACT_REQUEST2));
        btnSelectContact3.setOnClickListener(v -> selectContact(PICK_CONTACT_REQUEST3));

        saveButton.setOnClickListener(v -> {
            saveContacts();
            toggleButtonsVisibility(false);
        });

        editButton.setOnClickListener(v -> toggleButtonsVisibility(true));

        // Load saved contacts from the database
        loadSavedContacts();
    }

    @SuppressLint("Range")
    private void loadSavedContacts() {
        // Retrieve saved contacts for the current user from the database
        Cursor cursor = databaseHelper.getContactsByUserId(currentUserId);

        if (cursor != null && cursor.getCount() > 0) {
            cursor.moveToFirst();
            contactName1 = cursor.getString(cursor.getColumnIndex("contact_name"));
            contactPhone1 = cursor.getString(cursor.getColumnIndex("contact_phone"));
            tvContact1.setText(contactName1 + " (" + contactPhone1 + ")");

            cursor.moveToNext();
            contactName2 = cursor.getString(cursor.getColumnIndex("contact_name"));
            contactPhone2 = cursor.getString(cursor.getColumnIndex("contact_phone"));
            tvContact2.setText(contactName2 + " (" + contactPhone2 + ")");

            cursor.moveToNext();
            contactName3 = cursor.getString(cursor.getColumnIndex("contact_name"));
            contactPhone3 = cursor.getString(cursor.getColumnIndex("contact_phone"));
            tvContact3.setText(contactName3 + " (" + contactPhone3 + ")");

            // Once contacts are loaded, show the edit button
            toggleButtonsVisibility(false);
        } else {
            // If no contacts are saved, allow user to select them
            toggleButtonsVisibility(true);
        }
    }

    private void toggleButtonsVisibility(boolean editing) {
        // Toggle visibility of contact selection and save buttons
        btnSelectContact1.setVisibility(editing ? View.VISIBLE : View.GONE);
        btnSelectContact2.setVisibility(editing ? View.VISIBLE : View.GONE);
        btnSelectContact3.setVisibility(editing ? View.VISIBLE : View.GONE);
        saveButton.setVisibility(editing ? View.VISIBLE : View.GONE);
        editButton.setVisibility(editing ? View.GONE : View.VISIBLE);
    }

    private void selectContact(int requestCode) {
        // Open contact picker to select contacts
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        startActivityForResult(intent, requestCode);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null) {
            Uri contactUri = data.getData();
            if (contactUri != null) {
                fetchContactDetails(requestCode, contactUri);
            } else {
                Toast.makeText(this, "Unable to retrieve contact.", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "No contact selected.", Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchContactDetails(int requestCode, Uri contactUri) {
        String[] projection = {
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
        };

        try (Cursor cursor = getContentResolver().query(contactUri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String contactName = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                String contactPhone = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER));

                Log.d("ContactsActivity", "Contact selected: " + contactName + " - " + contactPhone);

                // Store contact details based on requestCode
                switch (requestCode) {
                    case PICK_CONTACT_REQUEST1:
                        contactName1 = contactName;
                        contactPhone1 = contactPhone;
                        tvContact1.setText(contactName + " (" + contactPhone + ")");
                        break;
                    case PICK_CONTACT_REQUEST2:
                        contactName2 = contactName;
                        contactPhone2 = contactPhone;
                        tvContact2.setText(contactName + " (" + contactPhone + ")");
                        break;
                    case PICK_CONTACT_REQUEST3:
                        contactName3 = contactName;
                        contactPhone3 = contactPhone;
                        tvContact3.setText(contactName + " (" + contactPhone + ")");
                        break;
                }

                // Enable the save button if all contacts are selected
                if (contactName1 != null && contactName2 != null && contactName3 != null) {
                    saveButton.setVisibility(View.VISIBLE);
                }
            }
        } catch (Exception e) {
            Log.e("ContactsActivity", "Error fetching contact details", e);
            Toast.makeText(this, "Error retrieving contact details.", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveContacts() {
        if (contactName1 != null && contactPhone1 != null &&
                contactName2 != null && contactPhone2 != null &&
                contactName3 != null && contactPhone3 != null) {

            // Delete old contacts before saving new ones
            databaseHelper.deleteContactsByUserId(currentUserId);

            // Insert selected contacts into the database
            databaseHelper.insertContact(contactName1, contactPhone1, currentUserId);
            databaseHelper.insertContact(contactName2, contactPhone2, currentUserId);
            databaseHelper.insertContact(contactName3, contactPhone3, currentUserId);

            Toast.makeText(this, "Contacts saved successfully!", Toast.LENGTH_SHORT).show();

            // Hide the save button after saving
            saveButton.setVisibility(View.GONE);
        } else {
            Toast.makeText(this, "Please select valid contacts.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        switch (item.getItemId()) {
            case android.R.id.home:
                // Navigate to HomeActivity when back arrow is clicked
                Intent intent = new Intent(ContactsActivity.this, HomeActivity.class);
                startActivity(intent);
                finish(); // Close the ContactsActivity
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }
}
