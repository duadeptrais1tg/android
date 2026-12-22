package com.nhom.foodtrip.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.nhom.foodtrip.model.Restaurant;
import com.nhom.foodtrip.util.Constants;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * (Phần B) DAO truy cập bảng restaurants.
 * Lưu ý khóa ngoại: destination_id và created_by có giá trị <= 0 trong model Java
 * sẽ được lưu là NULL trong SQLite để không vi phạm ràng buộc FOREIGN KEY.
 */
public class RestaurantDao {
    public static final String TABLE = "restaurants";

    // Tên các cột của bảng restaurants
    public static final String COL_ID = "id";
    public static final String COL_NAME = "name";
    public static final String COL_ADDRESS = "address";
    public static final String COL_AREA = "area";
    public static final String COL_CATEGORY = "category";
    public static final String COL_PHONE = "phone";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_PRICE_RANGE = "price_range";
    public static final String COL_IMAGE = "image";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_DESTINATION_ID = "destination_id";
    public static final String COL_CREATED_BY = "created_by";

    public static final String CREATE_TABLE = "CREATE TABLE " + TABLE + " ("
            + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_NAME + " TEXT NOT NULL, "
            + COL_ADDRESS + " TEXT, "
            + COL_AREA + " TEXT, "
            + COL_CATEGORY + " TEXT, "
            + COL_PHONE + " TEXT, "
            + COL_LATITUDE + " REAL, "
            + COL_LONGITUDE + " REAL, "
            + COL_PRICE_RANGE + " TEXT, "
            + COL_IMAGE + " TEXT, "
            + COL_DESCRIPTION + " TEXT, "
            + COL_DESTINATION_ID + " INTEGER REFERENCES destinations(id), "
            + COL_CREATED_BY + " INTEGER REFERENCES users(id))";

    private final DatabaseHelper helper;

    public RestaurantDao(Context context) {
        helper = DatabaseHelper.getInstance(context);
    }

    /** Lấy toàn bộ danh sách quán ăn (mới nhất lên đầu). */
    public List<Restaurant> getAll() {
        List<Restaurant> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE, null, null, null, null, null, COL_ID + " DESC")) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    /** Lấy thông tin 1 quán ăn theo id; trả về null nếu không tồn tại. */
    public Restaurant getById(long id) {
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(
                TABLE,
                null,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null)) {
            if (c.moveToFirst()) {
                return fromCursor(c);
            }
        }
        return null;
    }

    /**
     * Tìm kiếm kết hợp lọc theo khu vực, loại món và sắp xếp.
     * - Mọi giá trị người dùng nhập đều truyền qua mảng tham số "?" (selectionArgs)
     *   để chống tấn công SQL Injection.
     * - Tham số null hoặc chuỗi rỗng sẽ được bỏ qua điều kiện lọc đó.
     * - Từ khóa được so khớp KHÔNG phân biệt dấu và hoa/thường ("vit" tìm ra "Vịt",
     *   "quan 5" tìm ra "Quận 5") trên tên quán, loại món, mô tả, địa chỉ và khu vực.
     * - sortBy: Constants.SORT_NAME (tên A-Z) hoặc Constants.SORT_NEWEST (mới nhất).
     */
    public List<Restaurant> search(String keyword, String area, String category, String sortBy) {
        List<Restaurant> list = new ArrayList<>();
        StringBuilder where = new StringBuilder();
        List<String> args = new ArrayList<>();

        String normalizedKeyword = (keyword != null && !keyword.trim().isEmpty())
                ? removeAccents(keyword.trim())
                : null;

        // 1. Lọc theo khu vực (Spinner)
        if (area != null && !area.trim().isEmpty()) {
            if (where.length() > 0) {
                where.append(" AND ");
            }
            where.append(COL_AREA).append(" = ?");
            args.add(area.trim());
        }

        // 2. Lọc theo loại món ăn (ChipGroup)
        if (category != null && !category.trim().isEmpty()) {
            if (where.length() > 0) {
                where.append(" AND ");
            }
            where.append(COL_CATEGORY).append(" = ?");
            args.add(category.trim());
        }

        // 3. Sắp xếp kết quả trên tầng SQLite
        String orderBy;
        if (Constants.SORT_NAME.equals(sortBy)) {
            orderBy = COL_NAME + " COLLATE NOCASE ASC";
        } else {
            // Mặc định hoặc Constants.SORT_NEWEST
            orderBy = COL_ID + " DESC";
        }

        String selection = where.length() > 0 ? where.toString() : null;
        String[] selectionArgs = args.isEmpty() ? null : args.toArray(new String[0]);

        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(TABLE, null, selection, selectionArgs, null, null, orderBy)) {
            while (c.moveToNext()) {
                Restaurant r = fromCursor(c);
                if (normalizedKeyword == null || matchesKeyword(r, normalizedKeyword)) {
                    list.add(r);
                }
            }
        }
        return list;
    }

    private static boolean matchesKeyword(Restaurant r, String normalizedKeyword) {
        String haystack = removeAccents(r.getName()) + " "
                + removeAccents(r.getCategory()) + " "
                + removeAccents(r.getDescription()) + " "
                + removeAccents(r.getAddress()) + " "
                + removeAccents(r.getArea());
        return haystack.contains(normalizedKeyword);
    }

    static String removeAccents(String text) {
        if (text == null) return "";
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    /** Lấy danh sách các khu vực không trùng lặp để đổ vào Spinner. */
    public List<String> getAreas() {
        List<String> areas = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT DISTINCT " + COL_AREA + " FROM " + TABLE
                + " WHERE " + COL_AREA + " IS NOT NULL AND TRIM(" + COL_AREA + ") != ''"
                + " ORDER BY " + COL_AREA + " COLLATE NOCASE ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                areas.add(c.getString(0));
            }
        }
        return areas;
    }

    /** Lấy danh sách các loại món không trùng lặp để tạo ChipGroup. */
    public List<String> getCategories() {
        List<String> categories = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        String sql = "SELECT DISTINCT " + COL_CATEGORY + " FROM " + TABLE
                + " WHERE " + COL_CATEGORY + " IS NOT NULL AND TRIM(" + COL_CATEGORY + ") != ''"
                + " ORDER BY " + COL_CATEGORY + " COLLATE NOCASE ASC";
        try (Cursor c = db.rawQuery(sql, null)) {
            while (c.moveToNext()) {
                categories.add(c.getString(0));
            }
        }
        return categories;
    }

    /**
     * Lấy danh sách quán theo danh sách id (HỢP ĐỒNG cho phần A - FavoritesActivity).
     * Bỏ qua các id không tồn tại và giữ nguyên thứ tự truyền vào của danh sách ids.
     */
    public List<Restaurant> getByIds(List<Long> ids) {
        List<Restaurant> result = new ArrayList<>();
        if (ids == null || ids.isEmpty()) {
            return result;
        }

        StringBuilder placeholders = new StringBuilder();
        List<String> args = new ArrayList<>();
        for (Long id : ids) {
            if (id == null) continue;
            if (placeholders.length() > 0) {
                placeholders.append(", ");
            }
            placeholders.append("?");
            args.add(String.valueOf(id));
        }
        if (args.isEmpty()) {
            return result;
        }

        Map<Long, Restaurant> map = new HashMap<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(
                TABLE,
                null,
                COL_ID + " IN (" + placeholders + ")",
                args.toArray(new String[0]),
                null,
                null,
                null)) {
            while (c.moveToNext()) {
                Restaurant r = fromCursor(c);
                map.put(r.getId(), r);
            }
        }

        // Sắp xếp lại theo đúng thứ tự danh sách id đầu vào (ví dụ thứ tự yêu thích mới nhất)
        for (Long id : ids) {
            if (id != null && map.containsKey(id)) {
                result.add(map.remove(id));
            }
        }
        return result;
    }

    /** Lấy các quán ăn thuộc về 1 điểm đến du lịch (dùng trong DestinationDetailActivity). */
    public List<Restaurant> getByDestination(long destinationId) {
        List<Restaurant> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query(
                TABLE,
                null,
                COL_DESTINATION_ID + " = ?",
                new String[]{String.valueOf(destinationId)},
                null,
                null,
                COL_ID + " ASC")) {
            while (c.moveToNext()) {
                list.add(fromCursor(c));
            }
        }
        return list;
    }

    /** Thêm quán mới. Trả về id dòng mới, hoặc -1 nếu xảy ra lỗi. */
    public long insert(Restaurant r) {
        if (r == null) return -1;
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = toContentValues(r);
        return db.insert(TABLE, null, values);
    }

    /** Cập nhật thông tin quán ăn theo id. Trả về số dòng bị ảnh hưởng. */
    public int update(Restaurant r) {
        if (r == null || r.getId() <= 0) return 0;
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = toContentValues(r);
        return db.update(TABLE, values, COL_ID + " = ?", new String[]{String.valueOf(r.getId())});
    }

    /** Xóa quán ăn theo id. Các review liên quan tự động xóa nhờ ON DELETE CASCADE. */
    public int delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.delete(TABLE, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    /** Đóng gói dữ liệu từ đối tượng Restaurant vào ContentValues để insert/update. */
    private ContentValues toContentValues(Restaurant r) {
        ContentValues v = new ContentValues();
        v.put(COL_NAME, r.getName());
        v.put(COL_ADDRESS, r.getAddress());
        v.put(COL_AREA, r.getArea());
        v.put(COL_CATEGORY, r.getCategory());
        v.put(COL_PHONE, r.getPhone());
        v.put(COL_LATITUDE, r.getLatitude());
        v.put(COL_LONGITUDE, r.getLongitude());
        v.put(COL_PRICE_RANGE, r.getPriceRange());
        v.put(COL_IMAGE, r.getImage());
        v.put(COL_DESCRIPTION, r.getDescription());

        // Bắt buộc lưu NULL nếu khóa ngoại <= 0 vì DatabaseHelper bật setForeignKeyConstraintsEnabled(true)
        if (r.getDestinationId() > 0) {
            v.put(COL_DESTINATION_ID, r.getDestinationId());
        } else {
            v.putNull(COL_DESTINATION_ID);
        }

        if (r.getCreatedBy() > 0) {
            v.put(COL_CREATED_BY, r.getCreatedBy());
        } else {
            v.putNull(COL_CREATED_BY);
        }
        return v;
    }

    /** Ánh xạ 1 dòng Cursor sang đối tượng Restaurant. */
    private Restaurant fromCursor(Cursor c) {
        Restaurant r = new Restaurant();
        r.setId(c.getLong(c.getColumnIndexOrThrow(COL_ID)));
        r.setName(c.getString(c.getColumnIndexOrThrow(COL_NAME)));
        r.setAddress(c.getString(c.getColumnIndexOrThrow(COL_ADDRESS)));
        r.setArea(c.getString(c.getColumnIndexOrThrow(COL_AREA)));
        r.setCategory(c.getString(c.getColumnIndexOrThrow(COL_CATEGORY)));
        r.setPhone(c.getString(c.getColumnIndexOrThrow(COL_PHONE)));
        r.setLatitude(c.getDouble(c.getColumnIndexOrThrow(COL_LATITUDE)));
        r.setLongitude(c.getDouble(c.getColumnIndexOrThrow(COL_LONGITUDE)));
        r.setPriceRange(c.getString(c.getColumnIndexOrThrow(COL_PRICE_RANGE)));
        r.setImage(c.getString(c.getColumnIndexOrThrow(COL_IMAGE)));
        r.setDescription(c.getString(c.getColumnIndexOrThrow(COL_DESCRIPTION)));

        int destIdx = c.getColumnIndexOrThrow(COL_DESTINATION_ID);
        r.setDestinationId(c.isNull(destIdx) ? 0L : c.getLong(destIdx));

        int createdIdx = c.getColumnIndexOrThrow(COL_CREATED_BY);
        r.setCreatedBy(c.isNull(createdIdx) ? 0L : c.getLong(createdIdx));
        return r;
    }
}
