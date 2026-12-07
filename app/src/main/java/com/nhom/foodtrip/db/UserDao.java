package com.nhom.foodtrip.db;

import android.content.Context;

import com.nhom.foodtrip.model.User;

/** (Phần A) Truy cập bảng users. KHUNG – phần A cài đặt. */
public class UserDao {
    public static final String TABLE = "users";
    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "username TEXT UNIQUE NOT NULL, "
            + "password_hash TEXT NOT NULL, "
            + "full_name TEXT, "
            + "email TEXT, "
            + "phone TEXT, "
            + "avatar_uri TEXT, "
            + "role TEXT NOT NULL DEFAULT 'user')";

    private final DatabaseHelper helper;

    public UserDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /** Trả về null nếu không tìm thấy. */
    public User getById(long id) {
        return null; // TODO phần A
    }
}
