package com.nhom.foodtrip.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLiteOpenHelper dùng chung (singleton) cho toàn app.
 * - Câu CREATE TABLE của từng bảng nằm trong DAO tương ứng (hằng số CREATE_TABLE).
 * - Dữ liệu mẫu nằm trong SeedData (mỗi bảng 1 hàm seedXxx).
 * Đổi lược đồ: báo cả nhóm và TĂNG DATABASE_VERSION.
 */
public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "foodtrip.db";
    public static final int DATABASE_VERSION = 1;

    private static DatabaseHelper instance;

    /** Dùng 1 thể hiện duy nhất để tránh mở nhiều kết nối tới cùng file DB. */
    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // SQLite mặc định TẮT khóa ngoại -> bật để ON DELETE CASCADE hoạt động
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Thứ tự tạo bảng: bảng cha trước, bảng con sau
        db.execSQL(UserDao.CREATE_TABLE);
        db.execSQL(DestinationDao.CREATE_TABLE);
        db.execSQL(RestaurantDao.CREATE_TABLE);
        db.execSQL(DishDao.CREATE_TABLE);
        db.execSQL(ReviewDao.CREATE_TABLE);
        db.execSQL(FavoriteDao.CREATE_TABLE);
        db.execSQL(TourDao.CREATE_TABLE);
        db.execSQL(TourDao.CREATE_TABLE_STOPS);

        SeedData.seedAll(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Đồ án: xóa hết và tạo lại (mất dữ liệu cũ) – đơn giản, dễ giải thích
        db.execSQL("DROP TABLE IF EXISTS " + TourDao.TABLE_STOPS);
        db.execSQL("DROP TABLE IF EXISTS " + TourDao.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + FavoriteDao.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + ReviewDao.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + DishDao.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + RestaurantDao.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + DestinationDao.TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + UserDao.TABLE);
        onCreate(db);
    }
}
