package com.nhom.foodtrip.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nhom.foodtrip.model.Tour;
import com.nhom.foodtrip.model.TourStop;
import com.nhom.foodtrip.tour.TourAlarmHelper;

import java.util.ArrayList;
import java.util.List;

public class TourDao {
    public static final String TABLE = "tours";
    public static final String TABLE_STOPS = "tour_stops";

    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "user_id INTEGER REFERENCES users(id), "
            + "name TEXT, "
            + "tour_date INTEGER, "
            + "rating INTEGER DEFAULT 0, "
            + "review TEXT)";

    public static final String CREATE_TABLE_STOPS = "CREATE TABLE " + TABLE_STOPS + " ("
            + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
            + "tour_id INTEGER REFERENCES tours(id) ON DELETE CASCADE, "
            + "restaurant_id INTEGER REFERENCES restaurants(id), "
            + "visit_time INTEGER, "
            + "note TEXT, "
            + "done INTEGER DEFAULT 0)";

    private final DatabaseHelper helper;
    private final Context appContext;

    public TourDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
        appContext = context.getApplicationContext();
    }

    public List<Tour> getByUser(long userId) {
        List<Tour> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE, null, "user_id = ?", new String[]{String.valueOf(userId)},
                null, null, "tour_date DESC, id DESC")) {
            while (c.moveToNext()) {
                list.add(tourFromCursor(c));
            }
        }
        return list;
    }

    public Tour getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE, null, "id = ?", new String[]{String.valueOf(id)},
                null, null, null)) {
            if (c.moveToFirst()) {
                return tourFromCursor(c);
            }
        }
        return null;
    }

    public long insert(Tour t) {
        ContentValues v = new ContentValues();
        v.put("user_id", t.getUserId());
        v.put("name", t.getName());
        v.put("tour_date", t.getTourDate());
        return helper.getWritableDatabase().insert(TABLE, null, v);
    }

    public int delete(long tourId) {
        for (TourStop stop : getStops(tourId)) {
            TourAlarmHelper.cancel(appContext, stop.getId());
        }
        return helper.getWritableDatabase().delete(TABLE, "id = ?", new String[]{String.valueOf(tourId)});
    }

    public int updateReview(long tourId, int rating, String review) {
        ContentValues v = new ContentValues();
        v.put("rating", rating);
        v.put("review", review);
        return helper.getWritableDatabase().update(TABLE, v, "id = ?", new String[]{String.valueOf(tourId)});
    }

    public int countStops(long tourId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_STOPS + " WHERE tour_id = ?",
                new String[]{String.valueOf(tourId)})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    public List<TourStop> getStops(long tourId) {
        List<TourStop> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE_STOPS, null, "tour_id = ?", new String[]{String.valueOf(tourId)},
                null, null, "visit_time ASC")) {
            while (c.moveToNext()) {
                list.add(stopFromCursor(c));
            }
        }
        return list;
    }

    public TourStop getStopById(long stopId) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE_STOPS, null, "id = ?", new String[]{String.valueOf(stopId)},
                null, null, null)) {
            if (c.moveToFirst()) {
                return stopFromCursor(c);
            }
        }
        return null;
    }

    public long insertStop(TourStop s) {
        ContentValues v = new ContentValues();
        v.put("tour_id", s.getTourId());
        v.put("restaurant_id", s.getRestaurantId());
        v.put("visit_time", s.getVisitTime());
        v.put("note", s.getNote());
        return helper.getWritableDatabase().insert(TABLE_STOPS, null, v);
    }

    public int setStopDone(long stopId, boolean done) {
        ContentValues v = new ContentValues();
        v.put("done", done ? 1 : 0);
        return helper.getWritableDatabase().update(TABLE_STOPS, v, "id = ?", new String[]{String.valueOf(stopId)});
    }

    public int deleteStop(long stopId) {
        TourAlarmHelper.cancel(appContext, stopId);
        return helper.getWritableDatabase().delete(TABLE_STOPS, "id = ?", new String[]{String.valueOf(stopId)});
    }

    public List<TourStop> getUpcomingStops(long afterMillis) {
        List<TourStop> list = new ArrayList<>();
        String sql = "SELECT s.id, s.tour_id, s.restaurant_id, s.visit_time, s.note, s.done "
                + "FROM " + TABLE_STOPS + " s JOIN " + TABLE + " t ON s.tour_id = t.id "
                + "WHERE s.visit_time > ? ORDER BY s.visit_time ASC";
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, new String[]{String.valueOf(afterMillis)})) {
            while (c.moveToNext()) {
                list.add(stopFromCursor(c));
            }
        }
        return list;
    }

    private static Tour tourFromCursor(Cursor c) {
        Tour t = new Tour();
        t.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        t.setUserId(c.getLong(c.getColumnIndexOrThrow("user_id")));
        t.setName(c.getString(c.getColumnIndexOrThrow("name")));
        t.setTourDate(c.getLong(c.getColumnIndexOrThrow("tour_date")));
        t.setRating(c.getInt(c.getColumnIndexOrThrow("rating")));
        t.setReview(c.getString(c.getColumnIndexOrThrow("review")));
        return t;
    }

    private static TourStop stopFromCursor(Cursor c) {
        TourStop s = new TourStop();
        s.setId(c.getLong(c.getColumnIndexOrThrow("id")));
        s.setTourId(c.getLong(c.getColumnIndexOrThrow("tour_id")));
        s.setRestaurantId(c.getLong(c.getColumnIndexOrThrow("restaurant_id")));
        s.setVisitTime(c.getLong(c.getColumnIndexOrThrow("visit_time")));
        s.setNote(c.getString(c.getColumnIndexOrThrow("note")));
        s.setDone(c.getInt(c.getColumnIndexOrThrow("done")) == 1);
        return s;
    }
}
