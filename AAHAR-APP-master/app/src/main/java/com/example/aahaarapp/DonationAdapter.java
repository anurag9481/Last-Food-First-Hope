package com.example.aahaarapp;

import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.firebase.ui.firestore.FirestoreRecyclerAdapter;
import com.firebase.ui.firestore.FirestoreRecyclerOptions;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DonationAdapter extends FirestoreRecyclerAdapter<Donation, DonationAdapter.DonationViewHolder> {

    /**
     * Create a new RecyclerView adapter that listens to a Firestore Query. See
     * {@link FirestoreRecyclerOptions} for configuration options.
     *
     * @param options The options for the adapter.
     */
    public DonationAdapter(@NonNull FirestoreRecyclerOptions<Donation> options) {
        super(options);
    }

    // --- START OF CORRECTION ---
    @Override
    protected void onBindViewHolder(@NonNull DonationViewHolder holder, int position, @NonNull Donation model) {
        // This new version is "null-safe" and prevents crashes by checking each field.

        // Set Food Name (checking if it exists)
        if (model.getFoodItem() != null) {
            holder.foodName.setText(model.getFoodItem());
        } else {
            holder.foodName.setText("N/A"); // Use a default value if the field is missing
        }

        // Set Donor Name
        if (model.getDonorName() != null) {
            holder.donorName.setText("Donated by: " + model.getDonorName());
        } else {
            holder.donorName.setText("Donated by: Unknown");
        }

        // Set Description
        if (model.getDescription() != null) {
            holder.description.setText(model.getDescription());
        } else {
            holder.description.setText(""); // Use an empty string if description is missing
        }

        if(model.getAddress() != null){
            holder.address.setText("Address: "+ model.getAddress());
        }else{
            holder.address.setText("Address: NULL");
        }

        if(model.getPerishable() != null){
            holder.perishable.setText("Is Perishable: "+ model.getPerishable());
        }else{
            holder.perishable.setText("Is Perishable: NULL");
        }

        // Format the timestamp (this part was already null-safe)
        Date timestamp = model.getTimestamp();
        if (timestamp != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, yyyy", Locale.getDefault());
            holder.timestamp.setText("Posted: " + sdf.format(timestamp));
        } else {
            holder.timestamp.setText("No date");
        }
    }
    // --- END OF CORRECTION ---

    @NonNull
    @Override
    public DonationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Create a new instance of the ViewHolder, inflating the layout from list_item_donation.xml
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_item_donation, parent, false);
        return new DonationViewHolder(view);
    }

    /**
     * The ViewHolder class holds the references to the views for each item in the list.
     * It now implements OnClickListener to handle taps.
     */
    class DonationViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        // Declare the TextViews from list_item_donation.xml
        TextView foodName;
        TextView donorName;
        TextView description;
        TextView timestamp;
        TextView address;
        TextView perishable;

        public DonationViewHolder(@NonNull View itemView) {
            super(itemView);

            // Find each TextView by its ID
            foodName = itemView.findViewById(R.id.list_food_name);
            donorName = itemView.findViewById(R.id.list_donor_name);
            description = itemView.findViewById(R.id.list_description);
            timestamp = itemView.findViewById(R.id.list_timestamp);
            address = itemView.findViewById(R.id.list_donor_address);
            perishable = itemView.findViewById(R.id.list_donor_per);

            // Set the OnClickListener on the entire item view
            itemView.setOnClickListener(this);
        }


        // added by s
//        @Override
//        public void onClick(View v) {
//            int position = getAbsoluteAdapterPosition();
//
//            // 1. Check valid position
//            if (position == RecyclerView.NO_POSITION) {
//                return;
//            }
//
//            // 2. Check if snapshots available
//            if (position >= getSnapshots().size()) {
//                Log.e("DonationAdapter", "Clicked but snapshots not ready!");
//                return;
//            }
//
//            DocumentSnapshot snapshot = getSnapshots().getSnapshot(position);
//            String donationId = snapshot.getId();
//
//            Log.d("DonationAdapter", "Clicked item ID: " + donationId);
//
//            Intent intent = new Intent(v.getContext(), DonationDetailsActivity.class);
//            intent.putExtra("DONATION_ID", donationId);
//            v.getContext().startActivity(intent);
//        }







        @Override
        public void onClick(View v) {
            int position = getAbsoluteAdapterPosition();
            // Make sure the position is valid
            if (position != RecyclerView.NO_POSITION) {
                // Get the unique ID of the document that was clicked
                DocumentSnapshot snapshot = getSnapshots().getSnapshot(position);
                String donationId = snapshot.getId();

                Log.d("DonationAdapter", "Clicked item ID: " + donationId);

                // Create an Intent to start the next activity
                // Make sure you have an activity named 'DonationDetailsActivity'
                Intent intent = new Intent(v.getContext(), DonationDetailsActivity.class);

                // Pass the unique donation ID to the next activity
                intent.putExtra("DONATION_ID", donationId);

                // Start the activity
                v.getContext().startActivity(intent);
            }
        }
    }
}
