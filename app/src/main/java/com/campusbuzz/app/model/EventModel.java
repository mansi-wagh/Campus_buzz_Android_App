package com.campusbuzz.app.model;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class EventModel {

    private String id;
    private String title;
    private String description;
    private String posterUrl;
    private String category;
    private String venue;
    private Date date;
    private int capacity;
    private int rsvpCount;
    private String organizerId;
    private String organizerName;

    public EventModel() {
    }

    public EventModel(String id, String title, String description, String posterUrl,
                      String category, String venue, Date date,
                      int capacity, int rsvpCount,
                      String organizerId, String organizerName) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.posterUrl = posterUrl;
        this.category = category;
        this.venue = venue;
        this.date = date;
        this.capacity = capacity;
        this.rsvpCount = rsvpCount;
        this.organizerId = organizerId;
        this.organizerName = organizerName;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("title", title);
        map.put("description", description);
        map.put("posterUrl", posterUrl);
        map.put("category", category);
        map.put("venue", venue);
        map.put("date", date);
        map.put("capacity", capacity);
        map.put("rsvpCount", rsvpCount);
        map.put("organizerId", organizerId);
        map.put("organizerName", organizerName);
        return map;
    }

    public boolean isUpcoming() {
        return date != null && date.after(new Date());
    }

    public boolean isFull() {
        return capacity > 0 && rsvpCount >= capacity;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPosterUrl() { return posterUrl; }
    public String getCategory() { return category; }
    public String getVenue() { return venue; }
    public Date getDate() { return date; }
    public int getCapacity() { return capacity; }
    public int getRsvpCount() { return rsvpCount; }
    public String getOrganizerId() { return organizerId; }
    public String getOrganizerName() { return organizerName; }

    public void setId(String id) { this.id = id; }
    public void setPosterUrl(String url) { this.posterUrl = url; }
}
