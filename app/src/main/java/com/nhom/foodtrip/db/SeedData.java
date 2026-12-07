package com.nhom.foodtrip.db;

import android.database.sqlite.SQLiteDatabase;

/**
 * Dữ liệu mẫu nạp 1 lần khi tạo CSDL (gọi từ DatabaseHelper.onCreate).
 * MỖI PHẦN CHỈ SỬA HÀM SEED CỦA BẢNG MÌNH:
 *  - A: seedUsers, seedFavorites
 *  - B: seedDestinations, seedRestaurants, seedDishes
 *  - C: seedReviews, seedTours
 * Thứ tự gọi quan trọng vì có khóa ngoại (bảng cha nạp trước).
 */
final class SeedData {
    private SeedData() {
    }

    static void seedAll(SQLiteDatabase db) {
        seedUsers(db);
        seedDestinations(db);
        seedRestaurants(db);
        seedDishes(db);
        seedReviews(db);
        seedFavorites(db);
        seedTours(db);
    }

    // ===== Phần A =====
    static void seedUsers(SQLiteDatabase db) {
        // TODO phần A
    }

    static void seedFavorites(SQLiteDatabase db) {
        // TODO phần A
    }

    // ===== Phần B =====
    static void seedDestinations(SQLiteDatabase db) {
        // TODO phần B
    }

    static void seedRestaurants(SQLiteDatabase db) {
        // TODO phần B
    }

    static void seedDishes(SQLiteDatabase db) {
        // TODO phần B
    }

    // ===== Phần C =====
    static void seedReviews(SQLiteDatabase db) {
        // TODO phần C
    }

    static void seedTours(SQLiteDatabase db) {
        // TODO phần C (gồm cả tour_stops)
    }
}
