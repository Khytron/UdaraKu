package com.example.udaraku;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.udaraku.core.ui.FeatureNavigator;
import com.example.udaraku.databinding.ActivityMainBinding;
import com.example.udaraku.feature.ai.AiChatFragment;
import com.example.udaraku.feature.alerts.AlertsFragment;
import com.example.udaraku.feature.auth.AuthProfileFragment;
import com.example.udaraku.feature.dashboard.DashboardFragment;
import com.example.udaraku.feature.feed.HazardFeedFragment;
import com.example.udaraku.feature.report.ReportHazardFragment;

/**
 * Shared navigation shell hosting the 5 primary BottomNavigationView tabs plus the
 * top-bar Health Profile / Auth entry point.
 */
public class MainActivity extends AppCompatActivity implements FeatureNavigator {

    private static final String TAG_AUTH_PROFILE = "auth_profile";

    private ActivityMainBinding binding;
    private String currentRootTitle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applySystemBarInsets();
        setupToolbar();
        setupBottomNavigation();

        if (savedInstanceState == null) {
            binding.bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
        }
    }

    private void applySystemBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.appBar.setPadding(0, systemBars.top, 0, 0);
            binding.bottomNavigation.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });
    }

    private void setupToolbar() {
        binding.topAppBar.setOnMenuItemClickListener(this::onToolbarMenuItemClicked);
        binding.topAppBar.setNavigationOnClickListener(v -> {
            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStack();
            }
        });
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateToolbarBackArrow);
    }

    private void updateToolbarBackArrow() {
        boolean hasBackStack = getSupportFragmentManager().getBackStackEntryCount() > 0;
        if (hasBackStack) {
            binding.topAppBar.setNavigationIcon(R.drawable.ic_arrow_back);
        } else {
            binding.topAppBar.setNavigationIcon(null);
            if (currentRootTitle != null) {
                binding.topAppBar.setTitle(currentRootTitle);
            }
        }
    }

    private boolean onToolbarMenuItemClicked(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_profile) {
            openAuthProfile();
            return true;
        }
        return false;
    }

    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                replaceRootFragment(new DashboardFragment(), getString(R.string.dashboard_title));
                return true;
            } else if (itemId == R.id.nav_feed) {
                replaceRootFragment(new HazardFeedFragment(), getString(R.string.feed_title));
                return true;
            } else if (itemId == R.id.nav_report) {
                replaceRootFragment(new ReportHazardFragment(), getString(R.string.report_title));
                return true;
            } else if (itemId == R.id.nav_alerts) {
                replaceRootFragment(new AlertsFragment(), getString(R.string.alerts_title));
                return true;
            } else if (itemId == R.id.nav_ai_chat) {
                replaceRootFragment(new AiChatFragment(), getString(R.string.ai_title));
                return true;
            }
            return false;
        });
    }

    private void replaceRootFragment(@NonNull Fragment fragment, @NonNull String title) {
        currentRootTitle = title;
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        binding.topAppBar.setTitle(title);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    @Override
    public void openDashboard() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_dashboard);
    }

    @Override
    public void openFeed() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_feed);
    }

    @Override
    public void openReportForm() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_report);
    }

    @Override
    public void openAlerts() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_alerts);
    }

    @Override
    public void openAiChat() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_ai_chat);
    }

    @Override
    public void openAuthProfile() {
        FragmentManager fm = getSupportFragmentManager();
        int count = fm.getBackStackEntryCount();
        if (count > 0 && TAG_AUTH_PROFILE.equals(fm.getBackStackEntryAt(count - 1).getName())) {
            return;
        }
        pushSubFragment(new AuthProfileFragment(), TAG_AUTH_PROFILE, getString(R.string.auth_title));
    }

    @Override
    public void pushSubFragment(@NonNull Fragment fragment, @NonNull String backStackTag,
                                @NonNull String toolbarTitle) {
        binding.topAppBar.setTitle(toolbarTitle);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(backStackTag)
                .commit();
    }
}
