package com.example.aahaarapp;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

public class DonationListActivity extends AppCompatActivity {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private DonationAdapter adapter;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Make sure this layout file contains a RecyclerView with the id 'donation_recycler_view'
        setContentView(R.layout.activity_donation_list);

        recyclerView = findViewById(R.id.donation_recycler_view);
        recyclerView.setItemAnimator(null);
        setUpRecyclerView();
    }

    private void setUpRecyclerView() {
        // This query fetches all documents from the "donations" collection.
        // You can later refine this to only show "Available" donations.
        Query query = db.collection("donations")
                .whereEqualTo("status", "Available") // Optional: Only show available donations
                .orderBy("timestamp", Query.Direction.DESCENDING);

        // Configure the adapter options
        FirestoreRecyclerOptions<Donation> options = new FirestoreRecyclerOptions.Builder<Donation>()
                .setQuery(query, Donation.class)
                .build();

        // Create the adapter
        adapter = new DonationAdapter(options);

        // Set up the RecyclerView
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override
    protected void onStart() {
        super.onStart();
        // The adapter needs to start listening for changes in the database
        if (adapter != null) {
            adapter.startListening();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // The adapter should stop listening when the activity is not visible
        if (adapter != null) {
            adapter.stopListening();
        }
    }
}
