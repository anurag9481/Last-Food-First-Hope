package com.example.aahaarapp;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.api.GoogleApiClient;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.HashMap;
import java.util.Map;

public class FoodMap extends AppCompatActivity implements
        OnMapReadyCallback,
        GoogleApiClient.ConnectionCallbacks,
        GoogleApiClient.OnConnectionFailedListener,
        com.google.android.gms.location.LocationListener {

    private GoogleMap mMap;
    GoogleApiClient mGoogleApiClient;
    Location mLastLocation;
    LocationRequest mLocationRequest;
    SupportMapFragment mapFragment;

    private FirebaseFirestore fStore;
    private static final int REQUEST_CODE = 11;
    public static final String TAG = "FoodMapLog";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_food_map);

        fStore = FirebaseFirestore.getInstance();

        mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.google_map);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            mapFragment.getMapAsync(this);

        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQUEST_CODE);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        buildGoogleApiClient();
        mMap.setMyLocationEnabled(true);

        // Marker click listener
        mMap.setOnMarkerClickListener(marker -> {
            if (marker.getTag() != null) {
                Map<String, Object> donation = (Map<String, Object>) marker.getTag();
                showDonationDialog(donation);
            }
            return true;
        });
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
    public void onLocationChanged(@NonNull Location location) {
        mLastLocation = location;

        LatLng myLatLng = new LatLng(location.getLatitude(), location.getLongitude());

        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(myLatLng, 15));

        mMap.addMarker(new MarkerOptions()
                .position(myLatLng)
                .title("You are here")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
        );

        loadDonationMarkers();
    }

    // ------------------------------
    // LOAD MARKERS WITH EXPIRY CHECK
    // ------------------------------
    private void loadDonationMarkers() {

        fStore.collection("donations")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {

                    mMap.clear(); // Clear old markers

                    long currentTime = System.currentTimeMillis();

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {

                        if (!doc.contains("location")) continue;

                        // -----------------------
                        // EXPIRY CHECK + AUTO DELETE
                        // -----------------------
                        if (doc.contains("expiryTime")) {
                            long expiry = doc.getLong("expiryTime");

                            if (currentTime > expiry) {
                                // Delete expired donation from Firestore
                                fStore.collection("donations")
                                        .document(doc.getId())
                                        .delete();

                                continue; // Do not show on map
                            }
                        }

                        // -----------------------
                        // Add marker if NOT expired
                        // -----------------------
                        GeoPoint geo = doc.getGeoPoint("location");
                        LatLng latLng = new LatLng(geo.getLatitude(), geo.getLongitude());

                        String status = doc.getString("status");
                        float color = status != null && status.equals("Available") ?
                                BitmapDescriptorFactory.HUE_GREEN :
                                BitmapDescriptorFactory.HUE_RED;

                        Marker marker = mMap.addMarker(
                                new MarkerOptions()
                                        .position(latLng)
                                        .title(doc.getString("donorName") + " (" + status + ")")
                                        .icon(BitmapDescriptorFactory.defaultMarker(color))
                        );

                        // Tag complete data
                        Map<String, Object> donation = new HashMap<>();
                        donation.put("donorName", doc.getString("donorName"));
                        donation.put("foodItem", doc.getString("foodItem"));
                        donation.put("description", doc.getString("description"));
                        donation.put("perishable", doc.getString("perishable"));
                        donation.put("phone", doc.getString("phone"));
                        donation.put("address", doc.getString("address"));
                        donation.put("status", doc.getString("status"));
                        donation.put("expiryTime", doc.getLong("expiryTime"));

                        marker.setTag(donation);
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Error loading data", e));
    }

    @Override
    public void onConnected(@Nullable Bundle bundle) {
        mLocationRequest = new LocationRequest();
        mLocationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        LocationServices.FusedLocationApi.requestLocationUpdates(
                mGoogleApiClient, mLocationRequest, this);
    }

    @Override
    public void onConnectionSuspended(int i) {}
    @Override
    public void onConnectionFailed(@NonNull ConnectionResult connectionResult) {}

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                mapFragment.getMapAsync(this);

            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ----------- DIALOG -------------
    private void showDonationDialog(Map<String, Object> donation) {

        View view = getLayoutInflater().inflate(R.layout.dialog_donation_detail, null);

        ((TextView) view.findViewById(R.id.tvDonorName)).setText(donation.get("donorName") + "");
        ((TextView) view.findViewById(R.id.tvFoodItem)).setText(donation.get("foodItem") + "");
        ((TextView) view.findViewById(R.id.tvDescription)).setText(donation.get("description") + "");
        ((TextView) view.findViewById(R.id.tvPerishable)).setText(donation.get("perishable") + "");
        ((TextView) view.findViewById(R.id.tvPhone)).setText(donation.get("phone") + "");
        ((TextView) view.findViewById(R.id.tvAddress)).setText(donation.get("address") + "");
        ((TextView) view.findViewById(R.id.tvStatus)).setText(donation.get("status") + "");

        androidx.appcompat.app.AlertDialog.Builder builder =
                new androidx.appcompat.app.AlertDialog.Builder(this);

        builder.setView(view)
                .setPositiveButton("OK", null)
                .show();
    }
}
