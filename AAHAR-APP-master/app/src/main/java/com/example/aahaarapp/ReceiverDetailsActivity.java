package com.example.aahaarapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;

import java.util.HashMap;
import java.util.Map;

public class ReceiverDetailsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "ReceiverDetailsActivity";
    private static final int LOCATION_REQUEST_CODE = 101;

    // UI Elements
    private EditText receiverName, receiverPhone, receiverAddress;
    private Button submitButton;
    private ProgressBar progressBar;
    private GoogleMap mMap;

    // Services
    private FusedLocationProviderClient fusedLocationProviderClient;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    // Data
    private GeoPoint currentLocation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receiver_details);

        // Initialize Firebase services
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // Initialize UI components
        receiverName = findViewById(R.id.receiver_name);
        receiverPhone = findViewById(R.id.receiver_phone);
        receiverAddress = findViewById(R.id.receiver_address);
        submitButton = findViewById(R.id.submit_details_button);
        progressBar = findViewById(R.id.progressBar);

        // Assuming you have a ProgressBar in your layout

        // Initialize Location client
        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this);

        // Initialize the map fragment
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Log.e(TAG, "Map Fragment is null. Cannot initialize map.");
            Toast.makeText(this, "Error: Map could not be loaded.", Toast.LENGTH_LONG).show();
        }

        // Set the click listener for the submit button
        submitButton.setOnClickListener(v -> saveReceiverDetails());
    }

    private void saveReceiverDetails() {
        String name = receiverName.getText().toString().trim();
        String phone = receiverPhone.getText().toString().trim();
        String address = receiverAddress.getText().toString().trim();

        // --- Input Validation ---
        if (name.isEmpty() || phone.isEmpty() || address.isEmpty()) {
            Toast.makeText(this, "Please fill in all details.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (currentLocation == null) {
            Toast.makeText(this, "Could not get current location. Please wait or enable GPS.", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Error: You are not logged in.", Toast.LENGTH_LONG).show();
            Log.e(TAG, "User is not authenticated. Cannot save details.");
            // Optional: Redirect to login screen
            // startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        // Show progress and disable button to prevent multiple clicks
        progressBar.setVisibility(View.VISIBLE);
        submitButton.setEnabled(false);

        // --- Prepare data for Firestore ---
        Map<String, Object> userDetails = new HashMap<>();
        userDetails.put("name", name);
        userDetails.put("phone", phone);
        userDetails.put("address", address);
        userDetails.put("location", currentLocation);
        userDetails.put("userType", "receiver"); // Important for identifying user role

        // --- Save data to Firestore ---
        String userId = currentUser.getUid();
        db.collection("users").document(userId)
                .set(userDetails) // Use set() to create or overwrite the user's profile
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Receiver details successfully saved to Firestore for user: " + userId);
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(ReceiverDetailsActivity.this, "Details Saved!", Toast.LENGTH_SHORT).show();

                    // Proceed to the donation list activity
                    Intent intent = new Intent(ReceiverDetailsActivity.this, DonationListActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK); // Clear back stack
                    startActivity(intent);
                    finish(); // Close this activity
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error saving receiver details to Firestore", e);
                    progressBar.setVisibility(View.GONE);
                    submitButton.setEnabled(true); // Re-enable button on failure
                    Toast.makeText(ReceiverDetailsActivity.this, "Error: Could not save details. " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        fetchLastLocation();
    }

    private void fetchLastLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_REQUEST_CODE);
            return;
        }
        mMap.setMyLocationEnabled(true);
        Task<Location> task = fusedLocationProviderClient.getLastLocation();
        task.addOnSuccessListener(location -> {
            if (location != null) {
                currentLocation = new GeoPoint(location.getLatitude(), location.getLongitude());
                LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.clear();
                mMap.addMarker(new MarkerOptions().position(latLng).title("Your Current Location"));
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15));
                Log.d(TAG, "Location successfully fetched: " + latLng.toString());
            } else {
                Toast.makeText(this, "Unable to get your location. Please ensure GPS is enabled.", Toast.LENGTH_LONG).show();
                Log.w(TAG, "FusedLocationProviderClient returned a null location.");
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, fetch location
                fetchLastLocation();
            } else {
                // Permission denied
                Toast.makeText(this, "Location permission is required to register.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
