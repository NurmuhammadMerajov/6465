package com.nurmuhammad.app6465;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.HashMap;

public class DatabaseHelper extends SQLiteOpenHelper {
    
    // Eski bazaga xalaqit bermasligi uchun nomini o'zgartirdik
    private static final String DATABASE_NAME = "App6465_v2.db"; 
    private static final int DATABASE_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Macro vazifalar jadvali
        String createMacros = "CREATE TABLE macros (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, cycles INTEGER, break_time INTEGER)";
        db.execSQL(createMacros);

        // 2. Micro vazifalar jadvali (macro_id bilan bog'langan)
        String createMicros = "CREATE TABLE micros (id INTEGER PRIMARY KEY AUTOINCREMENT, macro_id INTEGER, name TEXT, is_completed INTEGER DEFAULT 0)";
        db.execSQL(createMicros);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS macros");
        db.execSQL("DROP TABLE IF EXISTS micros");
        onCreate(db);
    }

    // ================= MACRO FUNKSIYALAR =================

    public long addMacro(String name, int cycles, int breakTime) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("cycles", cycles);
        values.put("break_time", breakTime);
        return db.insert("macros", null, values);
    }

    public ArrayList<HashMap<String, String>> getAllMacros() {
        ArrayList<HashMap<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM macros", null);
        if (cursor.moveToFirst()) {
            do {
                HashMap<String, String> map = new HashMap<>();
                map.put("id", cursor.getString(0));
                map.put("name", cursor.getString(1));
                map.put("cycles", cursor.getString(2));
                map.put("break_time", cursor.getString(3));
                list.add(map);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public void updateMacro(int id, String name, int cycles, int breakTime) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("cycles", cycles);
        values.put("break_time", breakTime);
        db.update("macros", values, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteMacro(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("macros", "id=?", new String[]{String.valueOf(id)});
        // Macro o'chsa, uning ichidagi hamma micro'lar ham o'chib ketishi kerak
        db.delete("micros", "macro_id=?", new String[]{String.valueOf(id)}); 
    }

    // ================= MICRO FUNKSIYALAR =================

    public long addMicro(int macroId, String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("macro_id", macroId);
        values.put("name", name);
        values.put("is_completed", 0);
        return db.insert("micros", null, values);
    }

    public ArrayList<HashMap<String, String>> getMicrosByMacro(int macroId) {
        ArrayList<HashMap<String, String>> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM micros WHERE macro_id=?", new String[]{String.valueOf(macroId)});
        if (cursor.moveToFirst()) {
            do {
                HashMap<String, String> map = new HashMap<>();
                map.put("id", cursor.getString(0));
                map.put("name", cursor.getString(2));
                map.put("is_completed", cursor.getString(3));
                list.add(map);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public void updateMicroStatus(int id, boolean isCompleted) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("is_completed", isCompleted ? 1 : 0);
        db.update("micros", values, "id=?", new String[]{String.valueOf(id)});
    }

    public void updateMicroName(int id, String newName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", newName);
        db.update("micros", values, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteMicro(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("micros", "id=?", new String[]{String.valueOf(id)});
    }
}
