package com.example.aahaarapp;

import android.app.Application;
import android.util.Log;

import com.google.android.gms.maps.MapsInitializer;
import com.google.android.gms.maps.OnMapsSdkInitializedCallback;

public class MyApplication extends Application implements OnMapsSdkInitializedCallback {

    @Override
    public void onCreate() {
        super.onCreate();

        // Initialize the Google Maps SDK
        // This helps prevent random crashes related to the Google Maps renderer.
        MapsInitializer.initialize(getApplicationContext(), MapsInitializer.Renderer.LATEST, this);
    }

    @Override
    public void onMapsSdkInitialized(MapsInitializer.Renderer renderer) {
        switch (renderer) {
            case LATEST:
                Log.d("MyApplication", "The LATEST version of the renderer is used.");
                break;
            case LEGACY:
                Log.d("MyApplication", "The LEGACY version of the renderer is used.");
                break;
        }
    }
}
