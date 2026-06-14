package com.example.individualassignment_aimanhasan;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DATABASE_NAME = "ElectricityBill.db";
    public static final String TABLE_NAME = "bill_table";
    public static final String COL_1 = "ID";
    public static final String COL_2 = "MONTH";
    public static final String COL_3 = "UNITS";
    public static final String COL_4 = "REBATE";
    public static final String COL_5 = "TOTAL_CHARGES";
    public static final String COL_6 = "FINAL_COST";
    public static final String COL_7 = "YEAR"; // Added in version 2

    private static final int DATABASE_VERSION = 2;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_NAME +
                " (ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "MONTH TEXT, UNITS REAL, REBATE INTEGER, " +
                "TOTAL_CHARGES REAL, FINAL_COST REAL, YEAR INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            // Safe migration: ADD COLUMN preserves all existing data.
            // Existing records get the current year as a sensible default.
            try {
                int currentYear = Calendar.getInstance().get(Calendar.YEAR);
                db.execSQL("ALTER TABLE " + TABLE_NAME +
                        " ADD COLUMN YEAR INTEGER DEFAULT " + currentYear);
            } catch (Exception e) {
                // Fallback: recreate table only if ALTER fails (e.g. column already exists)
                db.execSQL("DROP TABLE IF EXISTS " + TABLE_NAME);
                onCreate(db);
            }
        }
    }

    // ─── CRUD Operations ──────────────────────────────────────────────────────

    public boolean insertData(String month, int year, double units, int rebate,
                              double totalCharges, double finalCost) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_2, month);
        cv.put(COL_7, year);
        cv.put(COL_3, units);
        cv.put(COL_4, rebate);
        cv.put(COL_5, totalCharges);
        cv.put(COL_6, finalCost);
        long result = db.insert(TABLE_NAME, null, cv);
        return result != -1;
    }

    public Cursor getAllData() {
        SQLiteDatabase db = this.getReadableDatabase();
        // Most recent year first, then most recent ID first within each year
        return db.rawQuery("SELECT * FROM " + TABLE_NAME +
                " ORDER BY YEAR DESC, ID DESC", null);
    }

    public Cursor getDataById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT * FROM " + TABLE_NAME + " WHERE ID = ?",
                new String[]{String.valueOf(id)});
    }

    public boolean updateData(String id, String month, int year, double units, int rebate,
                              double totalCharges, double finalCost) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_2, month);
        cv.put(COL_7, year);
        cv.put(COL_3, units);
        cv.put(COL_4, rebate);
        cv.put(COL_5, totalCharges);
        cv.put(COL_6, finalCost);
        int result = db.update(TABLE_NAME, cv, "ID = ?", new String[]{id});
        return result > 0;
    }

    public int deleteData(String id) {
        SQLiteDatabase db = this.getWritableDatabase();
        return db.delete(TABLE_NAME, "ID = ?", new String[]{id});
    }

    // ─── Duplicate Check ──────────────────────────────────────────────────────

    /**
     * Check if a record for the given month + year already exists.
     * Returns the existing record's ID, or -1 if no duplicate is found.
     */
    public int findDuplicateId(String month, int year) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT ID FROM " + TABLE_NAME + " WHERE MONTH = ? AND YEAR = ?",
                new String[]{month, String.valueOf(year)}
        );
        int id = -1;
        if (cursor.moveToFirst()) {
            id = cursor.getInt(0);
        }
        cursor.close();
        return id;
    }

    // ─── Analytics Queries ────────────────────────────────────────────────────

    /** Sum of all final costs for a given year */
    public double getTotalSpent(int year) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT SUM(FINAL_COST) FROM " + TABLE_NAME + " WHERE YEAR = ?",
                new String[]{String.valueOf(year)}
        );
        double total = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            total = cursor.getDouble(0);
        }
        cursor.close();
        return total;
    }

    /** Average final cost per month for a given year */
    public double getMonthlyAverage(int year) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT AVG(FINAL_COST) FROM " + TABLE_NAME + " WHERE YEAR = ?",
                new String[]{String.valueOf(year)}
        );
        double avg = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            avg = cursor.getDouble(0);
        }
        cursor.close();
        return avg;
    }

    /** Number of records saved for a given year */
    public int getRecordCount(int year) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_NAME + " WHERE YEAR = ?",
                new String[]{String.valueOf(year)}
        );
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    // ─── Year Filter ──────────────────────────────────────────────────────────

    /**
     * Returns a list of all distinct years that have records, newest first.
     * Used to build the year filter chips in the History screen.
     */
    public List<Integer> getDistinctYears() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT DISTINCT YEAR FROM " + TABLE_NAME +
                " WHERE YEAR IS NOT NULL ORDER BY YEAR DESC", null);
        List<Integer> years = new ArrayList<>();
        while (cursor.moveToNext()) {
            if (!cursor.isNull(0)) years.add(cursor.getInt(0));
        }
        cursor.close();
        return years;
    }

    /** Fetch all records for a specific year, newest first */
    public Cursor getDataByYear(int year) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT * FROM " + TABLE_NAME + " WHERE YEAR = ? ORDER BY ID DESC",
                new String[]{String.valueOf(year)});
    }

    // ─── All-Time Analytics (used when "All Years" filter is active) ──────────

    public double getTotalSpentAllTime() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT SUM(FINAL_COST) FROM " + TABLE_NAME, null);
        double total = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) total = cursor.getDouble(0);
        cursor.close();
        return total;
    }

    public double getMonthlyAverageAllTime() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT AVG(FINAL_COST) FROM " + TABLE_NAME, null);
        double avg = 0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) avg = cursor.getDouble(0);
        cursor.close();
        return avg;
    }

    public int getRecordCountAllTime() {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_NAME, null);
        int count = 0;
        if (cursor.moveToFirst()) count = cursor.getInt(0);
        cursor.close();
        return count;
    }
}
