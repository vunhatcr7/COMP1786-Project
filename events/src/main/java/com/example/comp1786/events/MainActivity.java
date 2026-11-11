package com.example.comp1786.events;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.json.JSONException;

public class MainActivity extends Activity {
    private static final String[] TYPES = {"Conference", "Workshop", "Seminar", "Social", "Other"};
    private static final String[] STATUSES = {"Upcoming", "Completed", "Cancelled"};
    private static final String[] SESSION_TYPES = {"Workshop", "Presentation", "Panel Discussion",
            "Networking", "Keynote", "Others"};
    private static final boolean PERSIST = BuildConfig.PERSIST_EVENTS;
    private static final boolean ADMIN = BuildConfig.ADMIN;
    private static final int CREATE_SCHEDULE = 201;
    private final List<Event> temporaryEvents = new ArrayList<>();
    private EventDatabase database;
    private LinearLayout eventList;
    private String eventQuery = "", dateFilter = "", organiserFilter = "";
    private String pendingSchedule;
    private Cloud cloud;
    private TextView syncStatus;
    private int syncRequest;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (PERSIST) database = new EventDatabase(this);
        if (!PERSIST && state != null) restoreTemporaryEvents(state);
        if (ADMIN && state != null) {
            eventQuery = state.getString("query", "");
            dateFilter = state.getString("dateFilter", "");
            organiserFilter = state.getString("organiserFilter", "");
            pendingSchedule = state.getString("pendingSchedule");
        }
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = column();
        scroll.addView(page);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            page.setPadding(dp(20) + insets.getSystemWindowInsetLeft(),
                    dp(20) + insets.getSystemWindowInsetTop(),
                    dp(20) + insets.getSystemWindowInsetRight(),
                    dp(20) + insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(scroll);
        label(page, "Event Manager", 30).setTypeface(null, Typeface.BOLD);
        label(page, ADMIN ? "Admin app" :
                (PERSIST ? "Exercise 3  •  SQLite storage" : "Exercise 2  •  Event list"), 16);
        button(page, "Add event", v -> edit(null));
        if (ADMIN) {
            button(page, "Search and filter events", v -> eventFilters());
            button(page, "Cloud upload", v -> cloudSettings());
            syncStatus = label(page, "Local events. Sign in to upload to Firebase.", 14);
            syncStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        }
        eventList = column();
        page.addView(eventList);
        refresh();
    }

    private void cloudSettings() {
        LinearLayout fields = dialogContent();
        android.content.SharedPreferences preferences = getSharedPreferences("cloud", MODE_PRIVATE);
        EditText url = field(fields, "Firebase database URL", preferences.getString("url", ""));
        EditText key = field(fields, "Firebase Web API key", preferences.getString("key", ""));
        EditText email = field(fields, "Admin email", "");
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText password = field(fields, "Admin password", "");
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Upload all events")
                .setView(scroll(fields))
                .setMessage("Use one admin device for this catalogue. Upload replaces its cloud snapshot.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Sign in and upload", null).create();
        if (cloud != null) dialog.setButton(AlertDialog.BUTTON_NEUTRAL, "Retry upload",
                (d, which) -> syncCloud());
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String base = value(url).replaceAll("/+$", "");
                    String apiKey = value(key);
                    String account = value(email);
                    String secret = password.getText().toString();
                    if (!Cloud.validBase(base)) {
                        url.setError("Enter the HTTPS Realtime Database URL.");
                        return;
                    }
                    if (!apiKey.matches("[A-Za-z0-9_-]+")) {
                        key.setError("Enter the Firebase Web API key.");
                        return;
                    }
                    if (!(required(email) & required(password))) return;
                    preferences.edit().putString("url", base).putString("key", apiKey).apply();
                    Cloud connection = new Cloud(this, base);
                    cloud = connection;
                    dialog.dismiss();
                    sendCloud(connection, apiKey, account, secret);
                }));
        dialog.show();
    }

    private void syncCloud() {
        if (cloud != null) sendCloud(cloud, null, null, null);
    }

    private void sendCloud(Cloud connection, String key, String account, String password) {
        int request = ++syncRequest;
        syncStatus.setText("Uploading events and sessions…");
        Cloud.QUEUE.execute(() -> {
            String message;
            try {
                if (key != null) connection.signIn(key, account, password);
                connection.upload();
                message = "Cloud catalogue is up to date.";
            } catch (IOException e) {
                message = e.getMessage() != null && e.getMessage().startsWith("Connect to")
                        ? "Offline. Events are saved here. Retry in Cloud upload."
                        : "Upload failed. Events are saved here. Check Firebase setup or sign in again.";
            } catch (JSONException | SQLiteException e) {
                message = "Upload could not prepare the event data. Retry in Cloud upload.";
            }
            String status = message;
            runOnUiThread(() -> {
                if (!isDestroyed() && request == syncRequest) syncStatus.setText(status);
            });
        });
    }

    private void refresh() {
        eventList.removeAllViews();
        List<Event> events;
        try {
            events = PERSIST ? database.list() : temporaryEvents;
        } catch (SQLiteException e) {
            label(eventList, "Saved events could not be loaded.", 16);
            button(eventList, "Try again", v -> refresh());
            return;
        }
        if (events.isEmpty()) label(eventList, "No events yet. Select Add event to start.", 16);
        int matched = 0;
        for (Event event : events) {
            if (ADMIN && !matches(event)) continue;
            matched++;
            LinearLayout card = column();
            card.setPadding(dp(16), dp(12), dp(16), dp(12));
            card.setBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams cardLayout = new LinearLayout.LayoutParams(-1, -2);
            cardLayout.topMargin = dp(12);
            eventList.addView(card, cardLayout);
            label(card, event.name, 20).setTypeface(null, Typeface.BOLD);
            label(card, event.date + "  •  " + event.location
                    + "\nOrganiser: " + event.organiser + "\nType: " + event.type
                    + (PERSIST ? "\nStatus: " + event.status : ""), 16);
            if (ADMIN) button(card, "View details and sessions", v -> showEvent(event));
            if (PERSIST) {
                button(card, "Edit event", v -> edit(event));
                button(card, "Delete event", v -> confirmDelete(event));
            }
        }
        if (!events.isEmpty() && matched == 0) label(eventList, "No matching events.", 16);
    }

    private boolean matches(Event event) {
        return (fold(event.name).startsWith(eventQuery) || fold(event.description).contains(eventQuery))
                && (dateFilter.isEmpty() || event.date.equals(dateFilter))
                && fold(event.organiser).contains(organiserFilter);
    }

    private static String fold(String text) {
        return text.toLowerCase(Locale.ROOT);
    }

    private void eventFilters() {
        LinearLayout fields = dialogContent();
        EditText query = field(fields, "Name starts with or description contains", eventQuery);
        EditText date = field(fields, "Date (DD/MM/YYYY)", dateFilter);
        EditText organiser = field(fields, "Organiser contains", organiserFilter);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Search events")
                .setView(scroll(fields))
                .setNeutralButton("Clear", (d, which) -> {
                    eventQuery = dateFilter = organiserFilter = "";
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Search", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String dateText = value(date);
                    if (!dateText.isEmpty() && !validDate(dateText)) {
                        date.setError("Enter a real date in DD/MM/YYYY format.");
                        return;
                    }
                    eventQuery = fold(value(query));
                    dateFilter = dateText;
                    organiserFilter = fold(value(organiser));
                    dialog.dismiss();
                    refresh();
                }));
        dialog.show();
    }

    private void showEvent(Event event) {
        LinearLayout content = dialogContent();
        label(content, details(event), 16);
        EditText search = field(content, "Session name or description", "");
        LinearLayout sessions = column();
        AlertDialog detailsDialog = new AlertDialog.Builder(this)
                .setTitle(event.name).setView(scroll(content))
                .setPositiveButton("Close", null).create();
        Runnable update = () -> renderSessions(event, sessions, value(search));
        button(content, "Search sessions", v -> update.run());
        button(content, "Clear search", v -> {
            search.setText("");
            update.run();
        });
        button(content, "Add session", v -> editSession(event, null, update));
        button(content, "Export schedule", v -> exportSchedule(event));
        content.addView(sessions);
        update.run();
        detailsDialog.show();
    }

    private void exportSchedule(Event event) {
        try {
            StringBuilder schedule = new StringBuilder(event.name)
                    .append("\n").append(event.date).append("  ").append(event.location).append("\n");
            List<Session> sessions = database.sessions(event.id);
            if (sessions.isEmpty()) schedule.append("\nNo sessions scheduled.\n");
            for (Session session : sessions) {
                schedule.append("\n").append(session.time).append("  ").append(session.name)
                        .append("\nType: ").append(session.type)
                        .append(optionalLine("Speaker", session.speaker))
                        .append(optionalLine("Room", session.room))
                        .append(optionalLine("Description", session.description)).append("\n");
            }
            pendingSchedule = schedule.toString();
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain")
                    .putExtra(Intent.EXTRA_TITLE, "event-" + event.id + "-schedule.txt");
            startActivityForResult(intent, CREATE_SCHEDULE);
        } catch (SQLiteException | android.content.ActivityNotFoundException e) {
            pendingSchedule = null;
            Toast.makeText(this, "The schedule could not be exported.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != CREATE_SCHEDULE) return;
        String schedule = pendingSchedule;
        pendingSchedule = null;
        if (result != RESULT_OK || data == null || data.getData() == null || schedule == null) return;
        try (OutputStream stream = getContentResolver().openOutputStream(data.getData(), "wt")) {
            if (stream == null) throw new IOException("Destination unavailable");
            stream.write(schedule.getBytes(StandardCharsets.UTF_8));
        } catch (IOException | SecurityException e) {
            Toast.makeText(this, "The schedule could not be saved.", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Schedule saved.", Toast.LENGTH_SHORT).show();
    }

    private void renderSessions(Event event, LinearLayout content, String search) {
        content.removeAllViews();
        List<Session> sessions;
        try {
            sessions = database.sessions(event.id);
        } catch (SQLiteException e) {
            label(content, "Sessions could not be loaded.", 16);
            return;
        }
        label(content, "Total sessions: " + sessions.size(), 18);
        String query = fold(search);
        int matches = 0;
        for (Session session : sessions) {
            if (!fold(session.name).contains(query) && !fold(session.description).contains(query)) {
                continue;
            }
            matches++;
            label(content, session.time + "  " + session.name, 18).setTypeface(null, Typeface.BOLD);
            label(content, "ID: " + session.id + "\nType: " + session.type
                    + optionalLine("Speaker", session.speaker) + optionalLine("Room", session.room)
                    + optionalLine("Description", session.description), 15);
            Runnable update = () -> renderSessions(event, content, search);
            button(content, "Edit session", v -> editSession(event, session, update));
            button(content, "Delete session", v -> new AlertDialog.Builder(this)
                    .setTitle("Delete session?").setMessage(session.name)
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete", (d, which) -> {
                        try {
                            database.delete(session);
                            update.run();
                            syncCloud();
                        } catch (SQLiteException e) {
                            Toast.makeText(this, "The session could not be deleted.", Toast.LENGTH_LONG).show();
                        }
                    }).show());
        }
        if (matches == 0) label(content, "No matching sessions.", 16);
    }

    private static String optionalLine(String label, String value) {
        return value.isEmpty() ? "" : "\n" + label + ": " + value;
    }

    private void editSession(Event event, Session previous, Runnable update) {
        LinearLayout fields = dialogContent();
        EditText name = field(fields, "Session name", previous == null ? "" : previous.name);
        EditText time = field(fields, "Time (HH:MM, 24 hour)", previous == null ? "" : previous.time);
        EditText speaker = field(fields, "Speaker (optional)", previous == null ? "" : previous.speaker);
        EditText room = field(fields, "Room (optional)", previous == null ? "" : previous.room);
        Spinner type = options(fields, "Type", SESSION_TYPES,
                previous == null ? SESSION_TYPES[0] : previous.type);
        EditText description = field(fields, "Description (optional)",
                previous == null ? "" : previous.description);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(previous == null ? "Add session" : "Edit session")
                .setView(scroll(fields)).setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    if (!(required(name) & required(time))) return;
                    if (!value(time).matches("(?:[01][0-9]|2[0-3]):[0-5][0-9]")) {
                        time.setError("Enter a 24-hour time such as 09:30.");
                        return;
                    }
                    Session session = new Session(previous == null ? 0 : previous.id, event.id,
                            value(name), value(time), value(speaker), value(room),
                            type.getSelectedItem().toString(), value(description));
                    try {
                        database.save(session);
                        dialog.dismiss();
                        update.run();
                        syncCloud();
                    } catch (SQLiteException e) {
                        Toast.makeText(this, "The session could not be saved.", Toast.LENGTH_LONG).show();
                    }
                }));
        dialog.show();
    }

    private void edit(Event previous) {
        LinearLayout fields = dialogContent();
        EditText name = field(fields, "Event name", previous == null ? "" : previous.name);
        EditText date = field(fields, "Date (DD/MM/YYYY)", previous == null ? "" : previous.date);
        date.setInputType(InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE);
        EditText location = field(fields, "Location", previous == null ? "" : previous.location);
        EditText organiser = field(fields, "Organiser", previous == null ? "" : previous.organiser);
        Spinner type = options(fields, "Type", TYPES, previous == null ? TYPES[0] : previous.type);
        Spinner status = PERSIST
                ? options(fields, "Status", STATUSES, previous == null ? STATUSES[0] : previous.status)
                : null;
        EditText description = ADMIN
                ? field(fields, "Description (optional)", previous == null ? "" : previous.description) : null;
        EditText email = ADMIN
                ? field(fields, "Contact email (optional)", previous == null ? "" : previous.email) : null;
        EditText phone = ADMIN
                ? field(fields, "Contact phone (optional)", previous == null ? "" : previous.phone) : null;
        if (ADMIN) {
            description.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            phone.setInputType(InputType.TYPE_CLASS_PHONE);
        }
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(previous == null ? "Add event" : "Edit event")
                .setView(scroll(fields))
                .setNegativeButton("Cancel", null)
                .setPositiveButton(ADMIN ? "Review" : "Save", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    boolean complete = required(name) & required(date) & required(location)
                            & required(organiser);
                    if (!complete) return;
                    if (!validDate(value(date))) {
                        date.setError("Enter a real date in DD/MM/YYYY format.");
                        date.requestFocus();
                        return;
                    }
                    if (ADMIN && !validContact(email, phone)) return;
                    Event event = new Event(previous == null ? 0 : previous.id, value(name),
                            value(date), value(location), value(organiser),
                            type.getSelectedItem().toString(),
                            status == null ? "" : status.getSelectedItem().toString(),
                            ADMIN ? value(description) : "", ADMIN ? value(email) : "",
                            ADMIN ? value(phone) : "");
                    try {
                        if (ADMIN && database.hasDuplicate(event)) {
                            name.setError("An event with this name and date already exists.");
                            name.requestFocus();
                        } else if (ADMIN) {
                            new AlertDialog.Builder(this)
                                    .setTitle("Review " + event.name)
                                    .setMessage(details(event))
                                    .setNegativeButton("Back to edit", null)
                                    .setPositiveButton("Confirm and save", (review, which) ->
                                            save(event, dialog))
                                    .show();
                        } else {
                            save(event, dialog);
                        }
                    } catch (SQLiteException e) {
                        Toast.makeText(this, "The event could not be saved.", Toast.LENGTH_LONG).show();
                    }
                }));
        dialog.show();
    }

    private void save(Event event, AlertDialog editor) {
        try {
            if (PERSIST) database.save(event);
            else temporaryEvents.add(0, event);
            editor.dismiss();
            refresh();
            if (ADMIN) syncCloud();
        } catch (SQLiteException e) {
            Toast.makeText(this, "The event could not be saved.", Toast.LENGTH_LONG).show();
        }
    }

    private static String details(Event event) {
        return "Date: " + event.date + "\nLocation: " + event.location
                + "\nOrganiser: " + event.organiser + "\nType: " + event.type
                + "\nStatus: " + event.status
                + (event.description.isEmpty() ? "" : "\nDescription: " + event.description)
                + (event.email.isEmpty() ? "" : "\nEmail: " + event.email)
                + (event.phone.isEmpty() ? "" : "\nPhone: " + event.phone);
    }

    private static boolean validContact(EditText email, EditText phone) {
        String address = value(email);
        String number = value(phone);
        boolean validEmail = address.isEmpty() || Patterns.EMAIL_ADDRESS.matcher(address).matches();
        String digits = number.replaceAll("[^0-9]", "");
        boolean validPhone = number.isEmpty() || (number.matches("\\+?[0-9() .-]+")
                && digits.length() >= 7 && digits.length() <= 15);
        email.setError(validEmail ? null : "Enter a valid email address.");
        phone.setError(validPhone ? null : "Enter a phone number with 7 to 15 digits.");
        return validEmail && validPhone;
    }

    private void confirmDelete(Event event) {
        new AlertDialog.Builder(this)
                .setTitle("Delete event?")
                .setMessage(ADMIN ? event.name + " and all its sessions will be deleted." : event.name)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    try {
                        database.delete(event);
                        refresh();
                        if (ADMIN) syncCloud();
                    } catch (SQLiteException e) {
                        Toast.makeText(this, "The event could not be deleted.", Toast.LENGTH_LONG).show();
                    }
                }).show();
    }

    private static boolean validDate(String value) {
        if (!value.matches("[0-9]{2}/[0-9]{2}/[0-9]{4}")) return false;
        SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy", Locale.UK);
        format.setLenient(false);
        try {
            format.parse(value);
            return true;
        } catch (ParseException e) {
            return false;
        }
    }

    private static String value(EditText field) {
        return field.getText().toString().trim();
    }

    private static boolean required(EditText field) {
        boolean present = !value(field).isEmpty();
        field.setError(present ? null : "Required");
        return present;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (ADMIN) {
            outState.putString("query", eventQuery);
            outState.putString("dateFilter", dateFilter);
            outState.putString("organiserFilter", organiserFilter);
            outState.putString("pendingSchedule", pendingSchedule);
        }
        if (!PERSIST) {
            ArrayList<String> values = new ArrayList<>();
            for (Event event : temporaryEvents) {
                values.addAll(Arrays.asList(event.name, event.date, event.location,
                        event.organiser, event.type));
            }
            outState.putStringArrayList("events", values);
        }
    }

    private void restoreTemporaryEvents(Bundle state) {
        ArrayList<String> values = state.getStringArrayList("events");
        if (values == null) return;
        for (int i = 0; i < values.size(); i += 5) {
            temporaryEvents.add(new Event(0, values.get(i), values.get(i + 1),
                    values.get(i + 2), values.get(i + 3), values.get(i + 4), ""));
        }
    }

    @Override
    protected void onDestroy() {
        if (database != null) database.close();
        super.onDestroy();
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout dialogContent() {
        LinearLayout fields = column();
        fields.setPadding(dp(24), dp(12), dp(24), dp(12));
        return fields;
    }

    private ScrollView scroll(LinearLayout fields) {
        ScrollView scroll = new ScrollView(this);
        scroll.addView(fields);
        return scroll;
    }

    private TextView label(LinearLayout parent, String text, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setPadding(0, dp(6), 0, dp(6));
        parent.addView(view);
        return view;
    }

    private void button(LinearLayout parent, String text, View.OnClickListener action) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(action);
        parent.addView(button);
    }

    private EditText field(LinearLayout parent, String name, String value) {
        EditText field = new EditText(this);
        field.setId(View.generateViewId());
        label(parent, name, 15).setLabelFor(field.getId());
        field.setSingleLine(true);
        field.setText(value);
        parent.addView(field);
        return field;
    }

    private Spinner options(LinearLayout parent, String name, String[] choices, String selected) {
        Spinner spinner = new Spinner(this);
        spinner.setId(View.generateViewId());
        label(parent, name, 15).setLabelFor(spinner.getId());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, choices);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(Math.max(0, Arrays.asList(choices).indexOf(selected)));
        spinner.setMinimumHeight(dp(48));
        parent.addView(spinner);
        return spinner;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
