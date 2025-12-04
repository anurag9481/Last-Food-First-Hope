package com.example.aahaarapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.api.GoogleApiClient;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class Donate extends AppCompatActivity implements
        OnMapReadyCallback,
        GoogleApiClient.ConnectionCallbacks,
        GoogleApiClient.OnConnectionFailedListener,
        com.google.android.gms.location.LocationListener {

    EditText donorName, foodItem, phone, description, address;
    Button submit;
    RadioGroup rgPerishable;

    Spinner spinnerExpiry;

    FirebaseAuth fAuth;
    FirebaseFirestore fStore;

    private GoogleMap mMap;
    GoogleApiClient mGoogleApiClient;
    Location mLastLocation;
    LocationRequest mLocationRequest;

    String userID;
    GeoPoint donationLocation = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_donate);

        spinnerExpiry = findViewById(R.id.spinnerExpiry);

        // Load spinner values
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.expiry_times,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerExpiry.setAdapter(adapter);

        donorName = findViewById(R.id.donorname);
        foodItem = findViewById(R.id.fooditem);
        phone = findViewById(R.id.phone);
        description = findViewById(R.id.description);
        address = findViewById(R.id.address);
        submit = findViewById(R.id.submit);
        rgPerishable = findViewById(R.id.rgPerishable);

        fAuth = FirebaseAuth.getInstance();
        fStore = FirebaseFirestore.getInstance();

        if (fAuth.getCurrentUser() != null) {
            userID = fAuth.getCurrentUser().getUid();
        } else {
            Toast.makeText(this, "You must be logged in.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Load Map
        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.google_map);
        mapFragment.getMapAsync(this);

        // -----------------------------
        //      SUBMIT BUTTON
        // -----------------------------
        submit.setOnClickListener(v -> {

            if (donationLocation == null) {
                Toast.makeText(this, "Getting location... please wait.", Toast.LENGTH_SHORT).show();
                return;
            }

            String name = donorName.getText().toString().trim();
            String item = foodItem.getText().toString().trim();
            String phoneNum = phone.getText().toString().trim();
            String desc = description.getText().toString().trim();
            String add = address.getText().toString().trim();

            String per = "";
            int selectedId = rgPerishable.getCheckedRadioButtonId();
            if (selectedId == R.id.rbYes) per = "Perishable";
            else if (selectedId == R.id.rbNo) per = "Non-Perishable";
            else {
                Toast.makeText(this, "Please select food type.", Toast.LENGTH_SHORT).show();
                return;
            }

            // Get selected expiry time
            String selectedTime = spinnerExpiry.getSelectedItem().toString();
            long expiryTimeMillis = convertToMillis(selectedTime);
            long expiryTimestamp = System.currentTimeMillis() + expiryTimeMillis;

            submit.setEnabled(false);

            Map<String, Object> donation = new HashMap<>();
            donation.put("userID", userID);
            donation.put("donorName", name);
            donation.put("foodItem", item);
            donation.put("phone", phoneNum);
            donation.put("description", desc);
            donation.put("address", add);
            donation.put("perishable", per);
            donation.put("location", donationLocation);
            donation.put("status", "Available");
            donation.put("timestamp", new Date());

            // Save expiry timestamp
            donation.put("expiryTime", expiryTimestamp);

            fStore.collection("donations")
                    .add(donation)
                    .addOnSuccessListener(doc -> {
                        Toast.makeText(this, "Donation submitted!", Toast.LENGTH_LONG).show();

                        // Reset all fields after submit
                        donorName.setText("");
                        foodItem.setText("");
                        phone.setText("");
                        description.setText("");
                        address.setText("");
                        rgPerishable.clearCheck();
                        spinnerExpiry.setSelection(0);

                        submit.setEnabled(true);
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        submit.setEnabled(true);
                    });
        });

    }

    // ---------------------------------------------
    //          LOCATION + MAP FUNCTIONS
    // ---------------------------------------------

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        buildGoogleApiClient();

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        mMap.setMyLocationEnabled(true);
    }

    protected synchronized void buildGoogleApiClient() {
        mGoogleApiClient = new GoogleApiClient.Builder(this)
                .addConnectionCallbacks(this)
                .addOnConnectionFailedListener(this)
                .addApi(LocationServices.API)
                .build();

        mGoogleApiClient.connect();
    }

    @Override
    public void onConnected(@Nullable Bundle bundle) {
        mLocationRequest = new LocationRequest();
        mLocationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        LocationServices.FusedLocationApi.requestLocationUpdates(
                mGoogleApiClient, mLocationRequest, this);
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {

        mLastLocation = location;

        donationLocation = new GeoPoint(
                location.getLatitude(),
                location.getLongitude()
        );

        LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());

        mMap.clear();
        mMap.addMarker(new MarkerOptions().position(latLng).title("You are here"));
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16));
    }

    private long convertToMillis(String time) {
        switch (time) {
            case "3 minutes":
                return 3 * 60 * 1000;

            case "30 minutes":
                return 30 * 60 * 1000;

            case "1 hour":
                return 1 * 60 * 60 * 1000;

            case "2 hours":
                return 2 * 60 * 60 * 1000;

            case "6 hours":
                return 6 * 60 * 60 * 1000;

            case "12 hours":
                return 12 * 60 * 60 * 1000;

            case "24 hours":
                return 24 * 60 * 60 * 1000;

            default:
                return 60 * 60 * 1000;
        }
    }

    @Override
    public void onConnectionSuspended(int i) {}

    @Override
    public void onConnectionFailed(@NonNull ConnectionResult connectionResult) {}
}
