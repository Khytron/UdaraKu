package com.example.udaraku.core.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

/**
 * Navigation contract implemented by MainActivity.
 * Allows feature fragments to switch tabs or push sub-screens without tightly coupling
 * to other feature packages or editing MainActivity.
 */
public interface FeatureNavigator {
    void openDashboard();

    void openFeed();

    void openReportForm();

    void openAlerts();

    void openAiChat();

    void openAuthProfile();

    void pushSubFragment(@NonNull Fragment fragment, @NonNull String backStackTag, @NonNull String toolbarTitle);
}
