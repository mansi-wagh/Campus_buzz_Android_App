package com.campusbuzz.app.model;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class UserModel {

    private String uid;
    private String email;
    private String displayName;
    private String photoUrl;
    private String role;
    private Date createdAt;

    public UserModel() {
    }

    public UserModel(String uid, String email, String displayName,
                     String photoUrl, String role, Date createdAt) {
        this.uid = uid;
        this.email = email;
        this.displayName = displayName;
        this.photoUrl = photoUrl;
        this.role = role;
        this.createdAt = createdAt;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("uid", uid);
        map.put("email", email);
        map.put("displayName", displayName);
        map.put("photoUrl", photoUrl);
        map.put("role", role);
        map.put("createdAt", createdAt);
        return map;
    }

    public String getUid() { return uid; }
    public String getEmail() { return email; }
    public String getDisplayName() { return displayName; }
    public String getPhotoUrl() { return photoUrl; }
    public String getRole() { return role; }
    public Date getCreatedAt() { return createdAt; }

    public String getFirstName() {
        if (displayName == null || displayName.isEmpty()) return "there";
        return displayName.split(" ")[0];
    }

    public boolean isOrganizer() { return "organizer".equals(role); }
    public boolean isStudent() { return "student".equals(role); }
}
