package com.example.smartroad;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;

public class HazardReport {

    @DocumentId
    public String id;
    public String userId;
    public String username;
    public String hazardType;
    public String description;
    public String photoUrl;
    public double latitude;
    public double longitude;
    public String status;
    public String userAgent;
    public Timestamp createdAt;
}
