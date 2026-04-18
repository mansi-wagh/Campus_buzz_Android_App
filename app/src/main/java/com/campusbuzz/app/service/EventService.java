package com.campusbuzz.app.service;

import android.net.Uri;

import com.campusbuzz.app.CampusBuzzApp;
import com.campusbuzz.app.model.EventModel;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

public class EventService {

    public interface Registration {
        void remove();
    }

    private static final CopyOnWriteArrayList<EventListCallback> ALL_EVENT_LISTENERS =
            new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<OrganizerEventsListener> ORGANIZER_EVENT_LISTENERS =
            new CopyOnWriteArrayList<>();

    private final LocalStore store = LocalStore.getInstance(CampusBuzzApp.getAppContext());

    public Registration listenAllEvents(EventListCallback callback) {
        ALL_EVENT_LISTENERS.add(callback);
        callback.onEvents(store.getActiveEvents());
        return () -> ALL_EVENT_LISTENERS.remove(callback);
    }

    public Registration listenOrganizerEvents(String organizerId, EventListCallback callback) {
        OrganizerEventsListener listener = new OrganizerEventsListener(organizerId, callback);
        ORGANIZER_EVENT_LISTENERS.add(listener);
        callback.onEvents(store.getOrganizerEvents(organizerId));
        return () -> ORGANIZER_EVENT_LISTENERS.remove(listener);
    }

    public void createEvent(EventModel event, AuthService.Callback<String> callback) {
        EventModel saved = store.createEvent(event);
        publishChanges();
        callback.onResult(saved.getId());
    }

    public void uploadPoster(String eventId, Uri fileUri, AuthService.Callback<String> callback) {
        if (fileUri == null) {
            callback.onError("Poster not selected.");
            return;
        }
        callback.onResult(fileUri.toString());
    }

    public void updatePosterUrl(String eventId, String url, AuthService.Callback<Void> callback) {
        store.updatePosterUrl(eventId, url);
        publishChanges();
        callback.onResult(null);
    }

    public void rsvp(String eventId, String userId, String userName, String userEmail,
                     AuthService.Callback<Boolean> callback) {
        boolean success = store.rsvp(eventId, userId, userName, userEmail);
        publishChanges();
        callback.onResult(success);
    }

    public void cancelRsvp(String eventId, String userId, AuthService.Callback<Void> callback) {
        store.cancelRsvp(eventId, userId);
        publishChanges();
        callback.onResult(null);
    }

    public void hasRsvped(String eventId, String userId, AuthService.Callback<Boolean> callback) {
        callback.onResult(store.hasRsvped(eventId, userId));
    }

    public void getRsvpList(String eventId, AuthService.Callback<List<Map<String, String>>> callback) {
        callback.onResult(store.getRsvpList(eventId));
    }

    public void deleteEvent(String eventId, AuthService.Callback<Void> callback) {
        store.deleteEvent(eventId);
        publishChanges();
        callback.onResult(null);
    }

    public interface EventListCallback {
        void onEvents(List<EventModel> events);
        default void onError(String error) {}
    }

    private void publishChanges() {
        List<EventModel> allEvents = store.getActiveEvents();
        for (EventListCallback listener : ALL_EVENT_LISTENERS) {
            listener.onEvents(allEvents);
        }
        for (OrganizerEventsListener listener : ORGANIZER_EVENT_LISTENERS) {
            listener.callback.onEvents(store.getOrganizerEvents(listener.organizerId));
        }
    }

    private static class OrganizerEventsListener {
        private final String organizerId;
        private final EventListCallback callback;

        private OrganizerEventsListener(String organizerId, EventListCallback callback) {
            this.organizerId = organizerId;
            this.callback = callback;
        }
    }
}
