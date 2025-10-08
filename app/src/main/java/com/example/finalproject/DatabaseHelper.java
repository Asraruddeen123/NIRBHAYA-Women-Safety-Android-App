package com.example.finalproject;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "User_DB";
    private static final int DATABASE_VERSION = 9;

    // Users Table
    public static final String TABLE_USERS = "users";
    public static final String COLUMN_USER_ID = "user_id";
    public static final String COLUMN_USERNAME = "username";
    public static final String COLUMN_PASSWORD = "password";
    public static final String COLUMN_EMAIL = "email";
    public static final String COLUMN_PHONE = "phone";
    public static final String COLUMN_IMAGE_URI = "image_uri";

    // QR Codes Table
    public static final String TABLE_QR_CODES = "qr_codes";
    public static final String COLUMN_QR_ID = "qr_id";
    public static final String COLUMN_QR_CONTENT = "qr_content";
    public static final String COLUMN_USER_ID_FK = "user_id";
    public static final String COLUMN_START_TIME = "start_time";

    // Contacts Table
    public static final String TABLE_CONTACTS = "contacts";
    public static final String COLUMN_CONTACT_ID = "contact_id";
    public static final String COLUMN_CONTACT_NAME = "contact_name";
    public static final String COLUMN_CONTACT_PHONE = "contact_phone";

    // SQL for table creation
    private static final String TABLE_CREATE_USERS =
            "CREATE TABLE " + TABLE_USERS + " (" +
                    COLUMN_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_USERNAME + " TEXT NOT NULL UNIQUE, " +
                    COLUMN_PASSWORD + " TEXT NOT NULL, " +
                    COLUMN_EMAIL + " TEXT NOT NULL UNIQUE, " +
                    COLUMN_PHONE + " TEXT NOT NULL, " +
                    COLUMN_IMAGE_URI + " TEXT);";

    private static final String TABLE_CREATE_QR_CODES =
            "CREATE TABLE " + TABLE_QR_CODES + " (" +
                    COLUMN_QR_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_QR_CONTENT + " TEXT NOT NULL, " +
                    COLUMN_USER_ID_FK + " INTEGER, " +
                    COLUMN_START_TIME + " INTEGER, " +
                    "FOREIGN KEY(" + COLUMN_USER_ID_FK + ") REFERENCES " + TABLE_USERS + "(" + COLUMN_USER_ID + ") ON DELETE CASCADE);";

    private static final String TABLE_CREATE_CONTACTS =
            "CREATE TABLE " + TABLE_CONTACTS + " (" +
                    COLUMN_CONTACT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    COLUMN_CONTACT_NAME + " TEXT NOT NULL, " +
                    COLUMN_CONTACT_PHONE + " TEXT NOT NULL, " +
                    COLUMN_USER_ID_FK + " INTEGER, " +
                    "FOREIGN KEY(" + COLUMN_USER_ID_FK + ") REFERENCES " + TABLE_USERS + "(" + COLUMN_USER_ID + ") ON DELETE CASCADE);";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(TABLE_CREATE_USERS);
        db.execSQL(TABLE_CREATE_QR_CODES);
        db.execSQL(TABLE_CREATE_CONTACTS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 9) {
            db.execSQL("ALTER TABLE " + TABLE_QR_CODES + " ADD COLUMN " + COLUMN_START_TIME + " INTEGER");
        }
    }

    // ✅ FIXED QR Save Method
    public void saveQrCodeForUser(int userId, String qrCode, long startTime) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_QR_CONTENT, qrCode);           // ✅ correct
        values.put(COLUMN_USER_ID_FK, userId);           // ✅ correct FK
        values.put(COLUMN_START_TIME, startTime);        // ✅ use parameter
        db.insert(TABLE_QR_CODES, null, values);
        db.close();
    }


    // User Methods
    public boolean updatePasswordByPhone(String phone, String newPassword) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_PASSWORD, newPassword);
        int rowsAffected = db.update(TABLE_USERS, values, COLUMN_PHONE + " = ?", new String[]{phone});
        db.close();
        Log.d("Database", "Rows affected: " + rowsAffected);
        return rowsAffected > 0;
    }

    public boolean isEmailRegistered(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null, COLUMN_EMAIL + " = ?", new String[]{email}, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return exists;
    }

    public boolean isPhoneRegistered(String phone) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(TABLE_USERS, null, COLUMN_PHONE + " = ?", new String[]{phone}, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        db.close();
        return exists;
    }

    public Cursor getUserByUsernameAndPassword(String username, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        String query = "SELECT * FROM " + TABLE_USERS + " WHERE " + COLUMN_USERNAME + " = ? AND " + COLUMN_PASSWORD + " = ?";
        return db.rawQuery(query, new String[]{username, password});
    }

    // QR Code Methods
    public long insertQrCode(String qrCodeContent, long startTime) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_QR_CONTENT, qrCodeContent);
        values.put(COLUMN_START_TIME, startTime);
        long result = db.insert(TABLE_QR_CODES, null, values);
        db.close();
        return result;
    }

    public Cursor getAllQrCodes() {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(TABLE_QR_CODES, null, null, null, null, null, COLUMN_QR_ID + " DESC");
    }

    public boolean deleteQrCode(long qrCodeId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(TABLE_QR_CODES, COLUMN_QR_ID + " = ?", new String[]{String.valueOf(qrCodeId)});
        db.close();
        return result > 0;
    }

    // Contacts Methods
    public long insertContact(String contactName, String contactPhone, int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_CONTACT_NAME, contactName);
        values.put(COLUMN_CONTACT_PHONE, contactPhone);
        values.put(COLUMN_USER_ID_FK, userId);
        long result = db.insert(TABLE_CONTACTS, null, values);
        db.close();
        return result;
    }

    public Cursor getContactsByUserId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.query(
                TABLE_CONTACTS,
                new String[]{COLUMN_CONTACT_NAME, COLUMN_CONTACT_PHONE, COLUMN_CONTACT_ID},
                COLUMN_USER_ID_FK + " = ?",
                new String[]{String.valueOf(userId)},
                null, null, null);
    }

    public boolean updateContact(int contactId, String contactName, String contactPhone) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_CONTACT_NAME, contactName);
        values.put(COLUMN_CONTACT_PHONE, contactPhone);
        int result = db.update(TABLE_CONTACTS, values, COLUMN_CONTACT_ID + " = ?", new String[]{String.valueOf(contactId)});
        db.close();
        return result > 0;
    }

    public boolean deleteContact(int contactId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(TABLE_CONTACTS, COLUMN_CONTACT_ID + " = ?", new String[]{String.valueOf(contactId)});
        db.close();
        return result > 0;
    }

    public boolean deleteContactsByUserId(int userId) {
        SQLiteDatabase db = this.getWritableDatabase();
        int result = db.delete(TABLE_CONTACTS, COLUMN_USER_ID_FK + " = ?", new String[]{String.valueOf(userId)});
        db.close();
        return result > 0;
    }

    public String[] getEmergencyContactsByUserId(int userId) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(
                TABLE_CONTACTS,
                new String[]{COLUMN_CONTACT_PHONE},
                COLUMN_USER_ID_FK + " = ?",
                new String[]{String.valueOf(userId)},
                null, null, null);

        List<String> contactsList = new ArrayList<>();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String phone = cursor.getString(cursor.getColumnIndex(COLUMN_CONTACT_PHONE));
                contactsList.add(phone.trim());
            } while (cursor.moveToNext());
        }
        if (cursor != null) cursor.close();
        db.close();
        return contactsList.toArray(new String[0]);
    }

    public boolean updateUserProfile(String oldUsername, String newUsername, String newEmail, String newPhone, String imageUri) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_USERNAME, newUsername);
        values.put(COLUMN_EMAIL, newEmail);
        values.put(COLUMN_PHONE, newPhone);
        values.put(COLUMN_IMAGE_URI, imageUri);

        int rowsAffected = db.update(TABLE_USERS, values, COLUMN_USERNAME + " = ?", new String[]{oldUsername});
        db.close();
        return rowsAffected > 0;
    }
}
