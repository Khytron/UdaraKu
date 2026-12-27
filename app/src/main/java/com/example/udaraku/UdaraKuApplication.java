package com.example.udaraku;

import android.app.Application;

import com.example.udaraku.core.data.ServiceLocator;

/**
 * Application entry point for UdaraKu.
 * Initializes default stub providers in ServiceLocator and sets up app-wide singletons.
 */
public class UdaraKuApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ServiceLocator.initDefaults();
    }
}
