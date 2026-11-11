package com.example.comp1786.events;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

final class EventDatabase extends SQLiteOpenHelper {
    EventDatabase(Context context) {
        super(context, "events.db", null, 4);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE events (_id INTEGER PRIMARY KEY, name TEXT NOT NULL,"
                + " date TEXT NOT NULL, location TEXT NOT NULL, organiser TEXT NOT NULL,"
                + " type TEXT NOT NULL, status TEXT NOT NULL,"
                + " description TEXT NOT NULL DEFAULT '', email TEXT NOT NULL DEFAULT '',"
                + " phone TEXT NOT NULL DEFAULT '', public_id TEXT NOT NULL)");
        createSessions(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE events ADD COLUMN description TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE events ADD COLUMN email TEXT NOT NULL DEFAULT ''");
            db.execSQL("ALTER TABLE events ADD COLUMN phone TEXT NOT NULL DEFAULT ''");
        }
        if (oldVersion < 3) createSessions(db);
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE events ADD COLUMN public_id TEXT NOT NULL DEFAULT ''");
            db.execSQL("UPDATE events SET public_id = lower(hex(randomblob(16)))");
        }
    }

    private void createSessions(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE sessions (_id INTEGER PRIMARY KEY, event_id INTEGER NOT NULL"
                + " REFERENCES events(_id) ON DELETE CASCADE, name TEXT NOT NULL,"
                + " time TEXT NOT NULL, speaker TEXT NOT NULL, room TEXT NOT NULL,"
                + " type TEXT NOT NULL, description TEXT NOT NULL)");
        db.execSQL("CREATE INDEX sessions_by_event ON sessions(event_id, time)");
    }

    List<Event> list() {
        List<Event> events = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().query("events",
                new String[]{"_id", "name", "date", "location", "organiser", "type", "status",
                        "description", "email", "phone", "public_id"},
                null, null, null, null, "_id DESC")) {
            while (rows.moveToNext()) {
                events.add(new Event(rows.getLong(0), rows.getString(1), rows.getString(2),
                        rows.getString(3), rows.getString(4), rows.getString(5), rows.getString(6),
                        rows.getString(7), rows.getString(8), rows.getString(9), rows.getString(10)));
            }
        }
        return events;
    }

    boolean hasDuplicate(Event event) {
        try (Cursor rows = getReadableDatabase().query("events", new String[]{"_id"},
                "name = ? COLLATE NOCASE AND date = ? AND _id != ?",
                new String[]{event.name, event.date, Long.toString(event.id)},
                null, null, null, "1")) {
            return rows.moveToFirst();
        }
    }

    void save(Event event) {
        ContentValues values = new ContentValues();
        values.put("name", event.name);
        values.put("date", event.date);
        values.put("location", event.location);
        values.put("organiser", event.organiser);
        values.put("type", event.type);
        values.put("status", event.status);
        values.put("description", event.description);
        values.put("email", event.email);
        values.put("phone", event.phone);
        SQLiteDatabase db = getWritableDatabase();
        if (event.id == 0) {
            values.put("public_id", UUID.randomUUID().toString());
            db.insertOrThrow("events", null, values);
        } else {
            db.update("events", values, "_id = ?", new String[]{Long.toString(event.id)});
        }
    }

    void delete(Event event) {
        getWritableDatabase().delete("events", "_id = ?",
                new String[]{Long.toString(event.id)});
    }

    List<Session> sessions(long eventId) {
        List<Session> sessions = new ArrayList<>();
        try (Cursor rows = getReadableDatabase().query("sessions",
                new String[]{"_id", "name", "time", "speaker", "room", "type", "description"},
                "event_id = ?", new String[]{Long.toString(eventId)}, null, null, "time, _id")) {
            while (rows.moveToNext()) {
                sessions.add(new Session(rows.getLong(0), eventId, rows.getString(1), rows.getString(2),
                        rows.getString(3), rows.getString(4), rows.getString(5), rows.getString(6)));
            }
        }
        return sessions;
    }

    void save(Session session) {
        ContentValues values = new ContentValues();
        values.put("event_id", session.eventId);
        values.put("name", session.name);
        values.put("time", session.time);
        values.put("speaker", session.speaker);
        values.put("room", session.room);
        values.put("type", session.type);
        values.put("description", session.description);
        SQLiteDatabase db = getWritableDatabase();
        if (session.id == 0) db.insertOrThrow("sessions", null, values);
        else db.update("sessions", values, "_id = ?", new String[]{Long.toString(session.id)});
    }

    void delete(Session session) {
        getWritableDatabase().delete("sessions", "_id = ?", new String[]{Long.toString(session.id)});
    }
}
