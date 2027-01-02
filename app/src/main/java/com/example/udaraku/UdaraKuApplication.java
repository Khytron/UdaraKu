package com.example.udaraku;

import android.app.Application;

import com.example.udaraku.core.data.ServiceLocator;
import com.example.udaraku.feature.auth.AuthPreferencesRepository;

/**
 * Application entry point for UdaraKu.
 * Initializes default stub providers in ServiceLocator and registers the Firebase Auth repository
 * so persisted student sessions are available immediately across all feature slices.
 */
public class UdaraKuApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ServiceLocator.initDefaults();
        ServiceLocator.setAuthProfileProvider(new AuthPreferencesRepository(this));
    }
}
