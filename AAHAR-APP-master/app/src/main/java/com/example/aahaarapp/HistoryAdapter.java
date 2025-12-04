package com.example.aahaarapp;import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.firebase.ui.firestore.FirestoreRecyclerAdapter;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.firebase.auth.FirebaseAuth;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class HistoryAdapter extends FirestoreRecyclerAdapter<Donation, HistoryAdapter.HistoryViewHolder> {

    private final String currentUserId;

    public HistoryAdapter(@NonNull FirestoreRecyclerOptions<Donation> options) {
        super(options);
        // Get the current user's ID once
        this.currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ?
                FirebaseAuth.getInstance().getCurrentUser().getUid() : "";
    }

    @Override
    protected void onBindViewHolder(@NonNull HistoryViewHolder holder, int position, @NonNull Donation model) {
        holder.foodName.setText(model.getFoodItem());

        String donorId = model.getUserID(); // The person who created the donation
        String receiverId = model.getReceiverId(); // The person who claimed it

        // Determine the user's role and set the text accordingly
        if (currentUserId.equals(donorId)) {
            // The current user is the DONOR
            holder.role.setText("You Donated");
            holder.role.setTextColor(Color.parseColor("#FFC107")); // Yellow for donating

            if (model.getStatus().equals("Claimed") && model.getReceiverName() != null) {
                holder.otherParty.setText("Claimed by: " + model.getReceiverName());
            } else {
                holder.otherParty.setText("Status: Still Available");
            }

        } else if (currentUserId.equals(receiverId)) {
            // The current user is the RECEIVER
            holder.role.setText("You Received");
            holder.role.setTextColor(Color.parseColor("#4CAF50")); // Green for receiving
            holder.otherParty.setText("From: " + model.getDonorName());
        }

        // Format and display the timestamp
        Date timestamp = model.getClaimedAt() != null ? model.getClaimedAt() : model.getTimestamp();
        if (timestamp != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, yyyy 'at' hh:mm a", Locale.getDefault());
            holder.timestamp.setText(sdf.format(timestamp));
        } else {
            holder.timestamp.setText("");
        }
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.history_item, parent, false);
        return new HistoryViewHolder(view);
    }

    class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView foodName, role, otherParty, timestamp;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            foodName = itemView.findViewById(R.id.history_food_name);
            role = itemView.findViewById(R.id.history_role);
            otherParty = itemView.findViewById(R.id.history_other_party);
            timestamp = itemView.findViewById(R.id.history_timestamp);
        }
    }
}
