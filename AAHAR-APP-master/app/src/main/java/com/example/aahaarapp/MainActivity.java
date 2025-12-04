package com.example.aahaarapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.firebase.auth.FirebaseAuth;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    CardView cardDonate, cardReceive, cardFoodmap, cardMyPin, cardHistory, cardAboutus, cardContact, cardLogout;
    Spinner languageSpinner;
    boolean isUserAction = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Load saved language before UI loads
        loadLanguage();

        setContentView(R.layout.activity_main);

        // -----------------------------
        // LANGUAGE SPINNER SETUP
        // -----------------------------
        languageSpinner = findViewById(R.id.spinnerLanguage);

        // Spinner language list
        String[] languages = {
                "English",
                "हिन्दी",
                "ಕನ್ನಡ",
                "தமிழ்",
                "తెలుగు",
                "मराठी",
                "বাংলা"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_dropdown_item, languages
        );
        languageSpinner.setAdapter(adapter);

        // Set spinner selection based on saved language
        String lang = getSharedPreferences("Settings", MODE_PRIVATE)
                .getString("My_Lang", "en");

        switch (lang) {
            case "en": languageSpinner.setSelection(0); break;
            case "hi": languageSpinner.setSelection(1); break;
            case "kn": languageSpinner.setSelection(2); break;
            case "ta": languageSpinner.setSelection(3); break;
            case "te": languageSpinner.setSelection(4); break;
            case "mr": languageSpinner.setSelection(5); break;
            case "bn": languageSpinner.setSelection(6); break;
        }

        // Detect real user touch
        languageSpinner.setOnTouchListener((v, event) -> {
            isUserAction = true;
            return false;
        });

        languageSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {

                if (!isUserAction) return;
                isUserAction = false;

                switch (position) {
                    case 0: setLanguage("en"); break;
                    case 1: setLanguage("hi"); break;
                    case 2: setLanguage("kn"); break;
                    case 3: setLanguage("ta"); break;
                    case 4: setLanguage("te"); break;
                    case 5: setLanguage("mr"); break;
                    case 6: setLanguage("bn"); break;
                }
            }
            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        // -----------------------------
        // CARD CLICK LISTENERS
        // -----------------------------
        cardDonate = findViewById(R.id.cardDonate);
        cardReceive = findViewById(R.id.cardReceive);
        cardFoodmap = findViewById(R.id.cardFoodmap);
        cardMyPin = findViewById(R.id.cardMyPin);
        cardAboutus = findViewById(R.id.cardAboutus);
        cardContact = findViewById(R.id.cardContact);
        cardLogout = findViewById(R.id.cardLogout);
        cardHistory = findViewById(R.id.cardHistory);

        cardDonate.setOnClickListener(v -> startActivity(new Intent(getApplicationContext(), Donate.class)));

        cardReceive.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), ReceiverDetailsActivity.class))
        );

        cardFoodmap.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), FoodMap.class))
        );

        cardHistory.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), HistoryActivity.class))
        );

        cardMyPin.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), MyPin.class))
        );

        cardAboutus.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), About.class))
        );

        cardContact.setOnClickListener(v ->
                startActivity(new Intent(getApplicationContext(), Contact.class))
        );

        cardLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(getApplicationContext(), landingpage.class));
            finish();
        });
    }

    // -------------------------
    // LANGUAGE FUNCTIONS
    // -------------------------

    private void setLanguage(String langCode) {
        Locale locale = new Locale(langCode);
        Locale.setDefault(locale);

        Configuration config = new Configuration();
        config.setLocale(locale);

        getBaseContext().getResources().updateConfiguration(
                config,
                getBaseContext().getResources().getDisplayMetrics()
        );

        // Save language
        SharedPreferences.Editor editor = getSharedPreferences("Settings", MODE_PRIVATE).edit();
        editor.putString("My_Lang", langCode);
        editor.apply();

        recreate(); // refresh UI
    }

    private void loadLanguage() {
        SharedPreferences prefs = getSharedPreferences("Settings", MODE_PRIVATE);
        String language = prefs.getString("My_Lang", "en");

        Locale locale = new Locale(language);
        Locale.setDefault(locale);

        Configuration config = new Configuration();
        config.setLocale(locale);

        getBaseContext().getResources().updateConfiguration(
                config,
                getBaseContext().getResources().getDisplayMetrics()
        );
    }
}
