package com.example.foundit;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "foundit.db";
    private static final int DB_VERSION = 3;
    private static final String USERS = "users";
    private static final String TABLE = "items";

    public boolean registerUser(String name, String email, String password) {
        if (emailExists(email)) return false;

        String salt = newSalt();
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("email", email);
        v.put("salt", salt);
        v.put("password_hash", hash(password, salt));
        return getWritableDatabase().insert(USERS, null, v) != -1;
    }

    public boolean emailExists(String email) {
        Cursor c = getReadableDatabase().query(USERS, new String[]{"id"}, "email = ?",
                new String[]{email}, null, null, null);
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public String checkLogin(String email, String password) {
        Cursor c = getReadableDatabase().query(USERS,
                new String[]{"name", "salt", "password_hash"}, "email = ?",
                new String[]{email}, null, null, null);
        String name = null;
        if (c.moveToFirst()) {
            String salt = c.getString(1);
            String storedHash = c.getString(2);
            if (storedHash.equals(hash(password, salt))) {
                name = c.getString(0);
            }
        }
        c.close();
        return name;
    }

    private static String newSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    private static String hash(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] out = md.digest((salt + password).getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "description TEXT, "
                + "category TEXT, "
                + "date TEXT, "
                + "location TEXT, "
                + "type TEXT NOT NULL, "
                + "photo TEXT, "
                + "latitude REAL DEFAULT 0, "
                + "longitude REAL DEFAULT 0, "
                + "returned INTEGER DEFAULT 0,"
                + "contact TEXT)");

        db.execSQL("CREATE TABLE " + USERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "name TEXT NOT NULL, "
                + "email TEXT NOT NULL UNIQUE, "
                + "salt TEXT NOT NULL, "
                + "password_hash TEXT NOT NULL)");

        db.insert(TABLE, null, toValues(new Item(0, "Black Backpack", "Small red logo",
                "Bags", "20.11.2026", "FEEIT Campus", "LOST", null, 42.0042, 21.4090, false,
                "marko@test.com")));
        db.insert(TABLE, null, toValues(new Item(0, "Laptop Charger", "65W, black cable",
                "Electronics", "21.11.2026", "University library", "LOST", null, 0, 0, false,
                "stefan@test.com")));
        db.insert(TABLE, null, toValues(new Item(0, "Water Bottle", "Blue metal bottle",
                "Other", "21.11.2026", "FEEIT Campus", "FOUND", null, 42.0042, 21.4090, false,
                "stefan@test.com")));
        db.insert(TABLE, null, toValues(new Item(0, "AirPods Case", "White case, small scratch",
                "Electronics", "20.11.2026", "City Mall", "FOUND", null, 41.9867, 21.4651, false,
                "stefan@test.com")));
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        db.execSQL("DROP TABLE IF EXISTS " + USERS);
        onCreate(db);
    }

    public long insertItem(Item item) {
        return getWritableDatabase().insert(TABLE, null, toValues(item));
    }

    public List<Item> searchItems(String type, ItemFilter f) {

        StringBuilder where = new StringBuilder("1=1");
        List<String> args = new ArrayList<>();

        if (type != null) {
            where.append(" AND type = ?");
            args.add(type);
        }
        if (f.category != null) {
            where.append(" AND category = ?");
            args.add(f.category);
        }
        if (!f.query.isEmpty()) {
            where.append(" AND (name LIKE ? OR description LIKE ? OR location LIKE ?)");
            String like = "%" + f.query + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }

        List<Item> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(TABLE, null, where.toString(),
                args.toArray(new String[0]), null, null, "id DESC");
        while (c.moveToNext()) {
            Item item = fromCursor(c);
            if (f.days == 0 || withinDays(item.getDate(), f.days)) {
                list.add(item);
            }
        }
        c.close();
        return list;
    }

    private static boolean withinDays(String date, int days) {
        try {
            Date d = new SimpleDateFormat("dd.MM.yyyy", Locale.US).parse(date);
            Calendar cutoff = Calendar.getInstance();
            cutoff.add(Calendar.DAY_OF_YEAR, -days);
            cutoff.set(Calendar.HOUR_OF_DAY, 0);
            cutoff.set(Calendar.MINUTE, 0);
            cutoff.set(Calendar.SECOND, 0);
            cutoff.set(Calendar.MILLISECOND, 0);
            return d != null && !d.before(cutoff.getTime());
        } catch (ParseException e) {
            return true;
        }
    }
    public Item getItem(int id) {
        Cursor c = getReadableDatabase().query(TABLE, null, "id = ?",
                new String[]{String.valueOf(id)}, null, null, null);
        Item item = null;
        if (c.moveToFirst()) {
            item = fromCursor(c);
        }
        c.close();
        return item;
    }


    public int updateItem(Item item) {
        return getWritableDatabase().update(TABLE, toValues(item), "id = ?",
                new String[]{String.valueOf(item.getId())});
    }

    public void setReturned(int id, boolean returned) {
        ContentValues v = new ContentValues();
        v.put("returned", returned ? 1 : 0);
        getWritableDatabase().update(TABLE, v, "id = ?", new String[]{String.valueOf(id)});
    }

    public int deleteItem(int id) {
        return getWritableDatabase().delete(TABLE, "id = ?", new String[]{String.valueOf(id)});
    }


    private ContentValues toValues(Item item) {
        ContentValues v = new ContentValues();
        v.put("name", item.getName());
        v.put("description", item.getDescription());
        v.put("category", item.getCategory());
        v.put("date", item.getDate());
        v.put("location", item.getLocation());
        v.put("type", item.getType());
        v.put("photo", item.getPhoto());
        v.put("latitude", item.getLatitude());
        v.put("longitude", item.getLongitude());
        v.put("returned", item.isReturned() ? 1 : 0);
        v.put("contact", item.getContact());
        return v;
    }

    private Item fromCursor(Cursor c) {
        return new Item(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("name")),
                c.getString(c.getColumnIndexOrThrow("description")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getString(c.getColumnIndexOrThrow("date")),
                c.getString(c.getColumnIndexOrThrow("location")),
                c.getString(c.getColumnIndexOrThrow("type")),
                c.getString(c.getColumnIndexOrThrow("photo")),
                c.getDouble(c.getColumnIndexOrThrow("latitude")),
                c.getDouble(c.getColumnIndexOrThrow("longitude")),
                c.getInt(c.getColumnIndexOrThrow("returned")) == 1,
                c.getString(c.getColumnIndexOrThrow("contact")));
    }
    public String getUserName(String email) {
        Cursor c = getReadableDatabase().query(USERS, new String[]{"name"}, "email = ?",
                new String[]{email}, null, null, null);
        String name = null;
        if (c.moveToFirst()) {
            name = c.getString(0);
        }
        c.close();
        return name;
    }
}
