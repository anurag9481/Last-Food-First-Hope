package com.example.aahaarapp;

import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ServerTimestamp;
import java.util.Date;

public class Donation {

    // These should match the fields in your Firestore documents
    private String foodItem;
    private String description;
    private String userID; // Should match "userID" in Firestore
    private String donorName;
    private GeoPoint location;
    private String status;
    private String receiverId;
    private String receiverName;
    private String address;
    private String perishable;
    private String phone;
    @ServerTimestamp
    private Date timestamp;

    private Date claimedAt;
    // --- CRITICAL FIX: An empty constructor is required by Firestore ---
    public Donation() {
        // Firestore needs this to deserialize documents into Donation objects
    }

    // --- CRITICAL FIX: Add all the public getter methods ---

    public String getFoodItem() {
        return foodItem;
    }
    public String getPhone() {
        return phone;
    }

    public String getDescription() {
        return description;
    }

    public String getUserID() {
        return userID;
    }

    public String getDonorName() {
        return donorName;
    }

    public GeoPoint getLocation() {
        return location;
    }

    public String getStatus() {
        return status;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public String getPerishable(){return perishable;}

    public String getAddress() {
        return address;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public Date getClaimedAt() {
        return claimedAt;
    }

    // (Optional but good practice) Add setters if you need them
    public void setFoodItem(String foodItem) {
        this.foodItem = foodItem;
    }
    public void setPhone(String phone) {
        this.phone = phone;
    }

    // ... you can add setters for other fields as needed ...
}
