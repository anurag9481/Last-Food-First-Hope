package com.example.aahaarapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// This class shows the details for ONE donation and allows claiming it.
public class DonationDetailsActivity extends AppCompatActivity {

    private static final String TAG = "DonationDetailsActivity";

    // Views
    private TextView foodName, donorName, description, phone, location;
    private Button claimButton;

    // Firebase services
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Data
    private String donationId;
    private Donation currentDonation; // Store the donation object

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_donation_details);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // --- Step 1: Get the Donation ID passed from the adapter ---
        Intent intent = getIntent();
        // **FIXED:** Use the correct key that you defined in the adapter.
        donationId = intent.getStringExtra("DONATION_ID");

        // Safety check: if the donation ID is missing, we can't do anything.
        if (donationId == null || donationId.isEmpty()) {
            Toast.makeText(this, "Error: Donation ID missing.", Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Donation ID was not passed in the intent.");
            finish();
            return;
        }

        // --- Step 2: Initialize the Views ---
        foodName = findViewById(R.id.detail_food_name);
        donorName = findViewById(R.id.detail_donor_name);
        description = findViewById(R.id.detail_description);
        phone = findViewById(R.id.detail_phone);
        location = findViewById(R.id.detail_location);
        claimButton = findViewById(R.id.claim_button);

        // --- Step 3: Load and display the donation's data ---
        loadDonationDetails();

        // --- Step 4: Set the listener for the claim button ---
        claimButton.setOnClickListener(v -> claimDonation());
    }

    private void loadDonationDetails() {
        db.collection("donations").document(donationId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Store the donation object for later use
                        currentDonation = documentSnapshot.toObject(Donation.class);
                        if (currentDonation != null) {
                            // Populate the TextViews
                            foodName.setText(currentDonation.getFoodItem());
                            donorName.setText("Donated by: " + currentDonation.getDonorName());
                            description.setText(currentDonation.getDescription());
                            phone.setText("Contact: " + currentDonation.getPhone());

                            GeoPoint geoPoint = currentDonation.getLocation();
                            if (geoPoint != null) {
                                String locText = String.format(Locale.getDefault(),
                                        "Location: Lat: %.4f, Lng: %.4f",
                                        geoPoint.getLatitude(), geoPoint.getLongitude());
                                location.setText(locText);
                            } else {
                                location.setText("Location not provided.");
                            }

                            // **IMPROVEMENT:** Disable the claim button if the donation is already claimed.
                            if ("Claimed".equalsIgnoreCase(currentDonation.getStatus())) {
                                claimButton.setText("Already Claimed");
                                claimButton.setEnabled(false);
                            }
                        }
                    } else {
                        Toast.makeText(DonationDetailsActivity.this, "Donation not found.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(DonationDetailsActivity.this, "Failed to load details.", Toast.LENGTH_SHORT).show();
                    Log.e(TAG, "Error loading donation details", e);
                });
    }

    private void claimDonation() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        // Safety check: Make sure a user is logged in
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in to claim.", Toast.LENGTH_SHORT).show();
            return;
        }

        claimButton.setEnabled(false); // Disable button to prevent multiple clicks
        Toast.makeText(this, "Claiming...", Toast.LENGTH_SHORT).show();

        // **THE MAIN FIX:** Instead of using non-existent intent data,
        // we now fetch the receiver's details directly from their user profile in Firestore.
        String receiverId = currentUser.getUid();
        db.collection("users").document(receiverId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String receiverName = documentSnapshot.getString("name");
                        String receiverPhone = documentSnapshot.getString("phone");

                        // Now that we have the receiver's details, update the donation document.
                        updateDonationDocument(receiverId, receiverName, receiverPhone);
                    } else {
                        // This happens if the receiver's details were not saved correctly.
                        Toast.makeText(this, "Error: Your user profile not found.", Toast.LENGTH_LONG).show();
                        claimButton.setEnabled(true);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error fetching your details.", Toast.LENGTH_SHORT).show();
                    claimButton.setEnabled(true);
                    Log.e(TAG, "Failed to fetch user details for claiming", e);
                });
    }

    private void updateDonationDocument(String receiverId, String receiverName, String receiverPhone) {
        // --- Prepare the data to update in the donation document ---
        Map<String, Object> update = new HashMap<>();
        update.put("status", "Claimed");
        update.put("receiverId", receiverId);
        update.put("receiverName", receiverName);
        update.put("receiverPhone", receiverPhone);
        update.put("claimedAt", FieldValue.serverTimestamp()); // Use server timestamp for accuracy

        db.collection("donations").document(donationId)
                .update(update)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(DonationDetailsActivity.this, "Donation claimed successfully!", Toast.LENGTH_LONG).show();
                    Log.d(TAG, "Donation " + donationId + " successfully updated.");
                    finish(); // Close this screen and return to the list
                })
                .addOnFailureListener(e -> {
                    // This is where a "PERMISSION_DENIED" error would show up from your rules.
                    Toast.makeText(DonationDetailsActivity.this, "Claiming failed. Check logs.", Toast.LENGTH_LONG).show();
                    Log.e(TAG, "Error updating donation document", e);
                    claimButton.setEnabled(true); // Re-enable button on failure
                });
    }
}
