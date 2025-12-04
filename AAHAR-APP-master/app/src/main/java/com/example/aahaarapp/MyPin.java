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
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.core.UserData;

import java.util.HashMap;
import java.util.Map;

public class MyPin extends AppCompatActivity implements OnMapReadyCallback, GoogleApiClient.ConnectionCallbacks, GoogleApiClient.OnConnectionFailedListener,  com.google.android.gms.location.LocationListener {

    private GoogleMap mMap;
    GoogleApiClient mGoogleApiClient;
    Location mLastLocation;
    LocationRequest mLocationRequest;
    SupportMapFragment mapFragment;
    private int REQUEST_CODE = 11;
    FirebaseFirestore fStore;
    FirebaseAuth fAuth;
    public static final String TAG = "TAG";
    private FirebaseFirestore cloudstorage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_pin);
        fAuth= FirebaseAuth.getInstance();

        mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.google_map);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mapFragment.getMapAsync(this);
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_CODE);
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

    protected synchronized void buildGoogleApiClient(){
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
        showLocation();
        LatLng latLng = new LatLng(location.getLatitude(),location.getLongitude());

        MarkerOptions markerOptions1 = new MarkerOptions().position(latLng).title("You are here").icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED));
        //mMap.moveCamera(CameraUpdateFactory.newLatLng(latLng));
        //mMap.animateCamera(CameraUpdateFactory.zoomTo(15));
        //mMap.addMarker(markerOptions1).showInfoWindow();
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng,15));
        mMap.addMarker(markerOptions1).showInfoWindow();
    }

    public void showLocation() {

        this.cloudstorage = FirebaseFirestore.getInstance();

        cloudstorage.collection("donations")
                .get()
                .addOnCompleteListener(task -> {

                    if (!task.isSuccessful()) {
                        Log.d(TAG, "Error fetching data: ", task.getException());
                        return;
                    }

                    for (QueryDocumentSnapshot document : task.getResult()) {

                        if (!document.contains("location")
                                || !document.contains("donorName")
                                || !document.contains("foodItem")
                                || !document.contains("description")
                                || !document.contains("perishable")
                                || !document.contains("phone")
                                || !document.contains("address")
                                || !document.contains("status")
                                || !document.contains("userID")) {

                            continue;
                        }

                        GeoPoint geo = document.getGeoPoint("location");
                        String donorName = document.getString("donorName");
                        String foodItem = document.getString("foodItem");
                        String description = document.getString("description");
                        String perishable = document.getString("perishable");
                        String phone = document.getString("phone");
                        String address = document.getString("address");
                        String status = document.getString("status");
                        String documentUserId = document.getString("userID");

                        String currentUid = fAuth.getCurrentUser().getUid();

                        // Show only my markers
                        if (!documentUserId.equals(currentUid)) continue;

                        LatLng latLng = new LatLng(geo.getLatitude(), geo.getLongitude());

                        float color = status.equals("Available")
                                ? BitmapDescriptorFactory.HUE_GREEN
                                : BitmapDescriptorFactory.HUE_RED;

                        Marker marker = mMap.addMarker(
                                new MarkerOptions()
                                        .position(latLng)
                                        .title(donorName + " (" + status + ")")
                                        .snippet(foodItem)
                                        .icon(BitmapDescriptorFactory.defaultMarker(color))
                        );

                        Map<String, Object> donation = new HashMap<>();
                        donation.put("donorName", donorName);
                        donation.put("foodItem", foodItem);
                        donation.put("description", description);
                        donation.put("perishable", perishable);
                        donation.put("phone", phone);
                        donation.put("address", address);
                        donation.put("status", status);

                        marker.setTag(donation);

                        Log.d(TAG, "Marker added for user: " + donorName);
                    }
                });
    }


    @Override
    public void onConnected(@Nullable Bundle bundle) {
        mLocationRequest = new LocationRequest();
        mLocationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        LocationServices.FusedLocationApi.requestLocationUpdates(mGoogleApiClient, mLocationRequest, this);

    }

    @Override
    public void onConnectionSuspended(int i) {

    }

    @Override
    public void onConnectionFailed(@NonNull ConnectionResult connectionResult) {

    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        if (requestCode == REQUEST_CODE){
            if(grantResults.length > 0 && grantResults[0]  == PackageManager.PERMISSION_GRANTED){
                mapFragment.getMapAsync(this);
            }else{
                Toast.makeText(this,"Permission Denied", Toast.LENGTH_SHORT).show();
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