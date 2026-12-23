package com.example.notes.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.notes.model.Note;

import java.util.ArrayList;
import java.util.List;

public class NotesDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "notes.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_NOTES = "notes";
    public static final String COLUMN_ID = "id";
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_TEXT = "text";
    public static final String COLUMN_IS_TRASHED = "is_trashed";
    public static final String COLUMN_UPDATED_AT = "updated_at";

    public NotesDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTableQuery = "CREATE TABLE " + TABLE_NOTES + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NAME + " TEXT NOT NULL, "
                + COLUMN_TEXT + " TEXT, "
                + COLUMN_IS_TRASHED + " INTEGER DEFAULT 0, "
                + COLUMN_UPDATED_AT + " INTEGER"
                + ");";
        db.execSQL(createTableQuery);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTES);
        onCreate(db);
    }

    public long insertNote(Note note) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_NAME, note.getName());
        values.put(COLUMN_TEXT, note.getText());
        values.put(COLUMN_IS_TRASHED, note.isTrashed() ? 1 : 0);
        values.put(COLUMN_UPDATED_AT, note.getUpdatedAt());

        long id = db.insert(TABLE_NOTES, null, values);
        if (id != -1) {
            note.setId(id);
        }
        return id;
    }

    public boolean updateNote(Note note) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_NAME, note.getName());
        values.put(COLUMN_TEXT, note.getText());
        values.put(COLUMN_IS_TRASHED, note.isTrashed() ? 1 : 0);
        values.put(COLUMN_UPDATED_AT, System.currentTimeMillis());

        int rows = db.update(TABLE_NOTES, values, COLUMN_ID + " = ?", new String[]{String.valueOf(note.getId())});
        return rows > 0;
    }

    public boolean setTrashed(long id, boolean isTrashed) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_IS_TRASHED, isTrashed ? 1 : 0);
        values.put(COLUMN_UPDATED_AT, System.currentTimeMillis());

        int rows = db.update(TABLE_NOTES, values, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean deleteNote(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_NOTES, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean isNameExists(String name, long excludeId) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = COLUMN_NAME + " = ? AND " + COLUMN_IS_TRASHED + " = 0 AND " + COLUMN_ID + " != ?";
        String[] selectionArgs = new String[]{name.trim(), String.valueOf(excludeId)};
        Cursor cursor = db.query(TABLE_NOTES, new String[]{COLUMN_ID}, selection, selectionArgs, null, null, null);
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public Note getNoteByName(String name) {
        SQLiteDatabase db = this.getReadableDatabase();
        String selection = COLUMN_NAME + " = ? AND " + COLUMN_IS_TRASHED + " = 0";
        String[] selectionArgs = new String[]{name.trim()};
        Cursor cursor = db.query(TABLE_NOTES, null, selection, selectionArgs, null, null, null);
        Note note = null;
        if (cursor.moveToFirst()) {
            note = cursorToNote(cursor);
        }
        cursor.close();
        return note;
    }

    public List<Note> getNotes(boolean isTrashed, String query) {
        List<Note> notes = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();

        StringBuilder selectionBuilder = new StringBuilder(COLUMN_IS_TRASHED + " = ?");
        List<String> selectionArgsList = new ArrayList<>();
        selectionArgsList.add(isTrashed ? "1" : "0");

        if (query != null && !query.trim().isEmpty()) {
            selectionBuilder.append(" AND ").append(COLUMN_NAME).append(" LIKE ?");
            selectionArgsList.add("%" + query.trim() + "%");
        }

        String selection = selectionBuilder.toString();
        String[] selectionArgs = selectionArgsList.toArray(new String[0]);
        String orderBy = COLUMN_UPDATED_AT + " DESC";

        Cursor cursor = db.query(TABLE_NOTES, null, selection, selectionArgs, null, null, orderBy);
        if (cursor.moveToFirst()) {
            do {
                notes.add(cursorToNote(cursor));
            } while (cursor.moveToNext());
        }
        cursor.close();
        return notes;
    }

    private Note cursorToNote(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String name = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_NAME));
        String text = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TEXT));
        boolean isTrashed = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_IS_TRASHED)) == 1;
        long updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_UPDATED_AT));
        return new Note(id, name, text, isTrashed, updatedAt);
    }
}
