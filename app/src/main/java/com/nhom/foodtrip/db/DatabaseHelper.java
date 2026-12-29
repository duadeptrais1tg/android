package com.nhom.foodtrip.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {
    public static final String DATABASE_NAME = "foodtrip.db";
    public static final int DATABASE_VERSION = 2;

    private static DatabaseHelper instance;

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
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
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
        if (oldVersion == 1) {
            db.execSQL("ALTER TABLE " + TourDao.TABLE + " ADD COLUMN rating INTEGER DEFAULT 0");
            db.execSQL("ALTER TABLE " + TourDao.TABLE + " ADD COLUMN review TEXT");
            db.execSQL("ALTER TABLE " + TourDao.TABLE_STOPS + " ADD COLUMN done INTEGER DEFAULT 0");
            return;
        }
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
