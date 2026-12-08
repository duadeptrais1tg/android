package com.nhom.foodtrip.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nhom.foodtrip.model.User;

/**
 * (Phần A) Truy cập bảng users.
 * Minh họa 2 cách đọc SQLite:
 *  - db.query(...)   : Android tự ghép câu SQL từ các tham số (getById)
 *  - db.rawQuery(...): tự viết câu SQL, tham số truyền qua dấu ? (getByUsername, isUsernameTaken)
 * Luôn dùng tham số "?" thay vì cộng chuỗi để chống SQL Injection.
 */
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

    // Tên cột – dùng hằng số để tránh gõ sai
    static final String COL_ID = "id";
    static final String COL_USERNAME = "username";
    static final String COL_PASSWORD_HASH = "password_hash";
    static final String COL_FULL_NAME = "full_name";
    static final String COL_EMAIL = "email";
    static final String COL_PHONE = "phone";
    static final String COL_AVATAR_URI = "avatar_uri";
    static final String COL_ROLE = "role";

    private final DatabaseHelper helper;

    public UserDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /** Thêm người dùng mới. Trả về id mới, hoặc -1 nếu lỗi (vd trùng username). */
    public long insert(User user) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.insert(TABLE, null, toContentValues(user));
    }

    /** Trả về null nếu không tìm thấy. (Hàm HỢP ĐỒNG – B, C dùng để lấy tên người viết review...) */
    public User getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        // try-with-resources: tự đóng Cursor khi xong, tránh rò rỉ bộ nhớ
        try (Cursor c = db.query(TABLE, null, COL_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    /** Tìm theo username (đã chuẩn hóa chữ thường). Trả về null nếu không có. */
    public User getByUsername(String username) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT * FROM " + TABLE + " WHERE " + COL_USERNAME + " = ? LIMIT 1",
                new String[]{username})) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    /** true nếu username đã có người dùng. */
    public boolean isUsernameTaken(String username) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE + " WHERE " + COL_USERNAME + " = ?",
                new String[]{username})) {
            return c.moveToFirst() && c.getInt(0) > 0;
        }
    }

    /**
     * Đổi mật khẩu: chỉ cập nhật cột password_hash của 1 user.
     * db.update(bảng, giá trị mới, điều kiện WHERE, tham số) tương đương:
     *   UPDATE users SET password_hash = ? WHERE id = ?
     * @return số dòng bị thay đổi (1 = thành công).
     */
    public int updatePassword(long userId, String newPasswordHash) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_PASSWORD_HASH, newPasswordHash);
        return db.update(TABLE, cv, COL_ID + " = ?", new String[]{String.valueOf(userId)});
    }

    /**
     * Sửa hồ sơ: chỉ cập nhật các cột người dùng được phép sửa.
     * KHÔNG đụng tới username, password_hash, role (tránh tự nâng quyền admin).
     *   UPDATE users SET full_name=?, email=?, phone=?, avatar_uri=? WHERE id=?
     * @return số dòng bị thay đổi (1 = thành công).
     */
    public int updateProfile(User user) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_FULL_NAME, user.getFullName());
        cv.put(COL_EMAIL, user.getEmail());
        cv.put(COL_PHONE, user.getPhone());
        cv.put(COL_AVATAR_URI, user.getAvatarUri());
        return db.update(TABLE, cv, COL_ID + " = ?", new String[]{String.valueOf(user.getId())});
    }

    // ===== Chuyển đổi giữa đối tượng User và dữ liệu SQLite =====

    /** User -> ContentValues (cặp tên cột - giá trị) để insert/update. */
    static ContentValues toContentValues(User u) {
        ContentValues cv = new ContentValues();
        cv.put(COL_USERNAME, u.getUsername());
        cv.put(COL_PASSWORD_HASH, u.getPasswordHash());
        cv.put(COL_FULL_NAME, u.getFullName());
        cv.put(COL_EMAIL, u.getEmail());
        cv.put(COL_PHONE, u.getPhone());
        cv.put(COL_AVATAR_URI, u.getAvatarUri());
        cv.put(COL_ROLE, u.getRole() != null ? u.getRole() : User.ROLE_USER);
        return cv;
    }

    /** Đọc dòng hiện tại của Cursor thành đối tượng User. */
    private static User fromCursor(Cursor c) {
        User u = new User();
        u.setId(c.getLong(c.getColumnIndexOrThrow(COL_ID)));
        u.setUsername(c.getString(c.getColumnIndexOrThrow(COL_USERNAME)));
        u.setPasswordHash(c.getString(c.getColumnIndexOrThrow(COL_PASSWORD_HASH)));
        u.setFullName(c.getString(c.getColumnIndexOrThrow(COL_FULL_NAME)));
        u.setEmail(c.getString(c.getColumnIndexOrThrow(COL_EMAIL)));
        u.setPhone(c.getString(c.getColumnIndexOrThrow(COL_PHONE)));
        u.setAvatarUri(c.getString(c.getColumnIndexOrThrow(COL_AVATAR_URI)));
        u.setRole(c.getString(c.getColumnIndexOrThrow(COL_ROLE)));
        return u;
    }
}
