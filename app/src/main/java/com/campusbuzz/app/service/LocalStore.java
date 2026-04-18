package com.campusbuzz.app.service;

import android.content.Context;
import android.content.SharedPreferences;

import com.campusbuzz.app.model.EventModel;
import com.campusbuzz.app.model.UserModel;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

class LocalStore {
    private static final String PREFS_NAME = "campusbuzz_store";
    private static final String KEY_USERS = "users";
    private static final String KEY_EVENTS = "events";
    private static final String KEY_SESSION_UID = "session_uid";
    private static final String KEY_SEEDED = "seeded";

    private static LocalStore instance;

    private final SharedPreferences prefs;

    static synchronized LocalStore getInstance(Context context) {
        if (instance == null) {
            instance = new LocalStore(context.getApplicationContext());
        }
        return instance;
    }

    private LocalStore(Context context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ensureSeedData();
    }

    synchronized UserModel getCurrentUser() {
        String uid = prefs.getString(KEY_SESSION_UID, null);
        if (uid == null || uid.isEmpty()) {
            return null;
        }
        return getUserById(uid);
    }

    synchronized UserModel getUserById(String uid) {
        if (uid == null || uid.isEmpty()) {
            return null;
        }
        JSONArray users = getJsonArray(KEY_USERS);
        for (int index = 0; index < users.length(); index++) {
            JSONObject item = users.optJSONObject(index);
            if (item != null && uid.equals(item.optString("uid"))) {
                return userFromJson(item);
            }
        }
        return null;
    }

    synchronized boolean emailExists(String email) {
        return findUserJsonByEmail(email) != null;
    }

    synchronized UserModel createUser(String email, String password, String displayName, String role) {
        JSONArray users = getJsonArray(KEY_USERS);
        JSONObject item = new JSONObject();
        String uid = UUID.randomUUID().toString();
        long now = System.currentTimeMillis();
        try {
            item.put("uid", uid);
            item.put("email", normalizeEmail(email));
            item.put("displayName", displayName.trim());
            item.put("photoUrl", JSONObject.NULL);
            item.put("role", normalizeRole(role));
            item.put("createdAt", now);
            item.put("password", password);
        } catch (JSONException ignored) {
        }
        users.put(item);
        saveJsonArray(KEY_USERS, users);
        prefs.edit().putString(KEY_SESSION_UID, uid).apply();
        return userFromJson(item);
    }

    synchronized UserModel signIn(String email, String password) {
        JSONObject user = findUserJsonByEmail(email);
        if (user == null || !password.equals(user.optString("password"))) {
            return null;
        }
        String uid = user.optString("uid", null);
        if (uid == null || uid.isEmpty()) {
            return null;
        }
        prefs.edit().putString(KEY_SESSION_UID, uid).apply();
        return userFromJson(user);
    }

    synchronized void signOut() {
        prefs.edit().remove(KEY_SESSION_UID).apply();
    }

    synchronized EventModel createEvent(EventModel event) {
        JSONArray events = getJsonArray(KEY_EVENTS);
        String eventId = UUID.randomUUID().toString();
        EventModel saved = new EventModel(
                eventId,
                event.getTitle(),
                event.getDescription(),
                event.getPosterUrl(),
                event.getCategory(),
                event.getVenue(),
                event.getDate(),
                event.getCapacity(),
                event.getRsvpCount(),
                event.getOrganizerId(),
                event.getOrganizerName()
        );
        events.put(eventToJson(saved));
        saveJsonArray(KEY_EVENTS, events);
        return saved;
    }

    synchronized List<EventModel> getActiveEvents() {
        JSONArray events = getJsonArray(KEY_EVENTS);
        List<EventModel> result = new ArrayList<>();
        for (int index = 0; index < events.length(); index++) {
            JSONObject item = events.optJSONObject(index);
            if (item == null || !item.optBoolean("isActive", true)) {
                continue;
            }
            result.add(eventFromJson(item));
        }
        sortEventsForFeed(result);
        return result;
    }

    synchronized List<EventModel> getOrganizerEvents(String organizerId) {
        List<EventModel> result = new ArrayList<>();
        for (EventModel event : getActiveEvents()) {
            if (organizerId != null && organizerId.equals(event.getOrganizerId())) {
                result.add(event);
            }
        }
        Collections.sort(result, (left, right) ->
                Long.compare(right.getDate().getTime(), left.getDate().getTime()));
        return result;
    }

    synchronized void updatePosterUrl(String eventId, String url) {
        JSONArray events = getJsonArray(KEY_EVENTS);
        for (int index = 0; index < events.length(); index++) {
            JSONObject item = events.optJSONObject(index);
            if (item != null && eventId.equals(item.optString("id"))) {
                try {
                    item.put("posterUrl", url);
                } catch (JSONException ignored) {
                }
                break;
            }
        }
        saveJsonArray(KEY_EVENTS, events);
    }

    synchronized boolean rsvp(String eventId, String userId, String userName, String userEmail) {
        JSONArray events = getJsonArray(KEY_EVENTS);
        for (int index = 0; index < events.length(); index++) {
            JSONObject item = events.optJSONObject(index);
            if (item == null || !eventId.equals(item.optString("id"))) {
                continue;
            }

            JSONArray rsvps = item.optJSONArray("rsvps");
            if (rsvps == null) {
                rsvps = new JSONArray();
            }
            for (int rsvpIndex = 0; rsvpIndex < rsvps.length(); rsvpIndex++) {
                JSONObject rsvp = rsvps.optJSONObject(rsvpIndex);
                if (rsvp != null && userId.equals(rsvp.optString("userId"))) {
                    return true;
                }
            }

            int capacity = item.optInt("capacity", 0);
            int rsvpCount = item.optInt("rsvpCount", 0);
            if (capacity > 0 && rsvpCount >= capacity) {
                return false;
            }

            JSONObject rsvp = new JSONObject();
            try {
                rsvp.put("userId", userId);
                rsvp.put("userName", userName);
                rsvp.put("userEmail", userEmail);
                rsvp.put("rsvpAt", System.currentTimeMillis());
                rsvps.put(rsvp);
                item.put("rsvps", rsvps);
                item.put("rsvpCount", rsvpCount + 1);
            } catch (JSONException ignored) {
            }
            saveJsonArray(KEY_EVENTS, events);
            return true;
        }
        return false;
    }

    synchronized void cancelRsvp(String eventId, String userId) {
        JSONArray events = getJsonArray(KEY_EVENTS);
        for (int index = 0; index < events.length(); index++) {
            JSONObject item = events.optJSONObject(index);
            if (item == null || !eventId.equals(item.optString("id"))) {
                continue;
            }
            JSONArray rsvps = item.optJSONArray("rsvps");
            if (rsvps == null) {
                return;
            }

            JSONArray updatedRsvps = new JSONArray();
            int removed = 0;
            for (int rsvpIndex = 0; rsvpIndex < rsvps.length(); rsvpIndex++) {
                JSONObject rsvp = rsvps.optJSONObject(rsvpIndex);
                if (rsvp != null && userId.equals(rsvp.optString("userId"))) {
                    removed++;
                    continue;
                }
                updatedRsvps.put(rsvp);
            }

            try {
                item.put("rsvps", updatedRsvps);
                item.put("rsvpCount", Math.max(0, item.optInt("rsvpCount", 0) - removed));
            } catch (JSONException ignored) {
            }
            saveJsonArray(KEY_EVENTS, events);
            return;
        }
    }

    synchronized boolean hasRsvped(String eventId, String userId) {
        JSONArray events = getJsonArray(KEY_EVENTS);
        for (int index = 0; index < events.length(); index++) {
            JSONObject item = events.optJSONObject(index);
            if (item == null || !eventId.equals(item.optString("id"))) {
                continue;
            }
            JSONArray rsvps = item.optJSONArray("rsvps");
            if (rsvps == null) {
                return false;
            }
            for (int rsvpIndex = 0; rsvpIndex < rsvps.length(); rsvpIndex++) {
                JSONObject rsvp = rsvps.optJSONObject(rsvpIndex);
                if (rsvp != null && userId.equals(rsvp.optString("userId"))) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    synchronized List<Map<String, String>> getRsvpList(String eventId) {
        List<Map<String, String>> result = new ArrayList<>();
        JSONArray events = getJsonArray(KEY_EVENTS);
        for (int index = 0; index < events.length(); index++) {
            JSONObject item = events.optJSONObject(index);
            if (item == null || !eventId.equals(item.optString("id"))) {
                continue;
            }
            JSONArray rsvps = item.optJSONArray("rsvps");
            if (rsvps == null) {
                return result;
            }
            for (int rsvpIndex = 0; rsvpIndex < rsvps.length(); rsvpIndex++) {
                JSONObject rsvp = rsvps.optJSONObject(rsvpIndex);
                if (rsvp == null) {
                    continue;
                }
                Map<String, String> row = new HashMap<>();
                row.put("userId", rsvp.optString("userId"));
                row.put("userName", rsvp.optString("userName", "Anonymous"));
                row.put("userEmail", rsvp.optString("userEmail"));
                result.add(row);
            }
            return result;
        }
        return result;
    }

    synchronized void deleteEvent(String eventId) {
        JSONArray events = getJsonArray(KEY_EVENTS);
        for (int index = 0; index < events.length(); index++) {
            JSONObject item = events.optJSONObject(index);
            if (item != null && eventId.equals(item.optString("id"))) {
                try {
                    item.put("isActive", false);
                } catch (JSONException ignored) {
                }
                break;
            }
        }
        saveJsonArray(KEY_EVENTS, events);
    }

    private void ensureSeedData() {
        if (prefs.getBoolean(KEY_SEEDED, false)) {
            return;
        }

        JSONArray users = new JSONArray();
        users.put(seedUser("demo-student", "student@campusbuzz.app", "password123", "Aarav Student", "student"));
        users.put(seedUser("demo-organizer", "organizer@campusbuzz.app", "password123", "Naina Organizer", "organizer"));
        saveJsonArray(KEY_USERS, users);

        JSONArray events = new JSONArray();
        long now = System.currentTimeMillis();
        events.put(seedEvent("demo-1", "Hack Night 2026",
                "Build fast, pitch faster, and meet your next teammates.",
                "Tech", "Innovation Lab", now + 86400000L, 120, 18,
                "demo-organizer", "Naina Organizer"));
        events.put(seedEvent("demo-2", "Open Mic Under Lights",
                "Music, poetry, and unplugged sets from campus creators.",
                "Music", "Amphitheatre", now + 172800000L, 90, 34,
                "demo-organizer", "Naina Organizer"));
        events.put(seedEvent("demo-3", "Startup Sprint",
                "A one-day idea jam with mentors, mock pitches, and prizes.",
                "Academic", "Seminar Hall B", now + 259200000L, 60, 22,
                "demo-organizer", "Naina Organizer"));
        events.put(seedEvent("demo-4", "Street Food Social",
                "A casual food meetup with student-run stalls and games.",
                "Food", "Central Courtyard", now + 345600000L, 0, 41,
                "demo-organizer", "Naina Organizer"));
        saveJsonArray(KEY_EVENTS, events);

        prefs.edit().putBoolean(KEY_SEEDED, true).apply();
    }

    private JSONObject seedUser(String uid, String email, String password, String displayName, String role) {
        JSONObject item = new JSONObject();
        try {
            item.put("uid", uid);
            item.put("email", email);
            item.put("password", password);
            item.put("displayName", displayName);
            item.put("photoUrl", JSONObject.NULL);
            item.put("role", role);
            item.put("createdAt", System.currentTimeMillis());
        } catch (JSONException ignored) {
        }
        return item;
    }

    private JSONObject seedEvent(String id, String title, String description, String category,
                                 String venue, long dateMs, int capacity, int rsvpCount,
                                 String organizerId, String organizerName) {
        JSONObject item = new JSONObject();
        try {
            item.put("id", id);
            item.put("title", title);
            item.put("description", description);
            item.put("posterUrl", JSONObject.NULL);
            item.put("category", category);
            item.put("venue", venue);
            item.put("date", dateMs);
            item.put("capacity", capacity);
            item.put("rsvpCount", rsvpCount);
            item.put("organizerId", organizerId);
            item.put("organizerName", organizerName);
            item.put("isActive", true);
            item.put("rsvps", new JSONArray());
        } catch (JSONException ignored) {
        }
        return item;
    }

    private JSONObject findUserJsonByEmail(String email) {
        String target = normalizeEmail(email);
        JSONArray users = getJsonArray(KEY_USERS);
        for (int index = 0; index < users.length(); index++) {
            JSONObject item = users.optJSONObject(index);
            if (item != null && target.equals(normalizeEmail(item.optString("email")))) {
                return item;
            }
        }
        return null;
    }

    private JSONArray getJsonArray(String key) {
        String raw = prefs.getString(key, "[]");
        try {
            return new JSONArray(raw);
        } catch (JSONException ignored) {
            return new JSONArray();
        }
    }

    private void saveJsonArray(String key, JSONArray array) {
        prefs.edit().putString(key, array.toString()).apply();
    }

    private UserModel userFromJson(JSONObject item) {
        return new UserModel(
                item.optString("uid"),
                item.optString("email"),
                item.optString("displayName"),
                item.isNull("photoUrl") ? null : item.optString("photoUrl"),
                item.optString("role", "student"),
                new Date(item.optLong("createdAt", System.currentTimeMillis()))
        );
    }

    private EventModel eventFromJson(JSONObject item) {
        return new EventModel(
                item.optString("id"),
                item.optString("title"),
                item.optString("description"),
                item.isNull("posterUrl") ? null : item.optString("posterUrl"),
                item.optString("category", "Other"),
                item.optString("venue"),
                new Date(item.optLong("date", System.currentTimeMillis())),
                item.optInt("capacity", 0),
                item.optInt("rsvpCount", 0),
                item.optString("organizerId"),
                item.optString("organizerName")
        );
    }

    private JSONObject eventToJson(EventModel event) {
        JSONObject item = new JSONObject();
        try {
            item.put("id", event.getId());
            item.put("title", event.getTitle());
            item.put("description", event.getDescription());
            if (event.getPosterUrl() == null) {
                item.put("posterUrl", JSONObject.NULL);
            } else {
                item.put("posterUrl", event.getPosterUrl());
            }
            item.put("category", event.getCategory());
            item.put("venue", event.getVenue());
            item.put("date", event.getDate() != null ? event.getDate().getTime() : System.currentTimeMillis());
            item.put("capacity", event.getCapacity());
            item.put("rsvpCount", event.getRsvpCount());
            item.put("organizerId", event.getOrganizerId());
            item.put("organizerName", event.getOrganizerName());
            item.put("isActive", true);
            item.put("rsvps", new JSONArray());
        } catch (JSONException ignored) {
        }
        return item;
    }

    private void sortEventsForFeed(List<EventModel> events) {
        Collections.sort(events, new Comparator<EventModel>() {
            @Override
            public int compare(EventModel left, EventModel right) {
                boolean leftUpcoming = left.isUpcoming();
                boolean rightUpcoming = right.isUpcoming();
                if (leftUpcoming != rightUpcoming) {
                    return leftUpcoming ? -1 : 1;
                }
                return Long.compare(left.getDate().getTime(), right.getDate().getTime());
            }
        });
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    private String normalizeRole(String role) {
        return "organizer".equals(role) ? "organizer" : "student";
    }
}
