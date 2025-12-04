package com.example.aahaarapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.firebase.ui.firestore.FirestoreRecyclerAdapter;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    // --- FIX: Reuse the DonationAdapter you already have ---
    private DonationAdapter adapter;
    private FirebaseFirestore db;
    private ProgressBar progressBar;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        // Initialize Firebase and Views
        db = FirebaseFirestore.getInstance();
        recyclerView = findViewById(R.id.history_recycler_view);
        progressBar = findViewById(R.id.history_progress_bar);
        emptyView = findViewById(R.id.history_empty_view);

        setupRecyclerView();
    }

    private void setupRecyclerView() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in to view history.", Toast.LENGTH_SHORT).show();
            // Show the empty view with a message
            progressBar.setVisibility(View.GONE);
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
            emptyView.setText("Please log in to see your claim history.");
            return;
        }

        String currentUserId = currentUser.getUid();
        progressBar.setVisibility(View.VISIBLE); // Show loading indicator

        // --- THE CORRECT QUERY FOR CLAIM HISTORY ---
        // This query is simple, efficient, and does exactly what is needed.
        // It gets all donations where the 'receiverId' field matches the current user's ID.
        Query query = db.collection("donations")
                .whereEqualTo("receiverId", currentUserId)
                .orderBy("claimedAt", Query.Direction.DESCENDING); // Show the most recent claims first

        // This listener efficiently checks if the result is empty to show the "emptyView"
        query.addSnapshotListener((snapshots, e) -> {
            progressBar.setVisibility(View.GONE); // Hide loading bar once we get a response
            if (e != null) {
                // Handle potential errors, e.g., by logging
                return;
            }
            if (snapshots != null && snapshots.isEmpty()) {
                recyclerView.setVisibility(View.GONE);
                emptyView.setVisibility(View.VISIBLE); // Show the "No history" message
            } else {
                recyclerView.setVisibility(View.VISIBLE);
                emptyView.setVisibility(View.GONE); // Hide the message
            }
        });

        // Configure the FirestoreRecyclerOptions
        FirestoreRecyclerOptions<Donation> options = new FirestoreRecyclerOptions.Builder<Donation>()
                .setQuery(query, Donation.class)
                .build();

        // --- FIX: Use the existing DonationAdapter ---
        adapter = new DonationAdapter(options);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.setItemAnimator(null);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (adapter != null) {
            adapter.startListening();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (adapter != null) {
            adapter.stopListening();
        }
    }
}
