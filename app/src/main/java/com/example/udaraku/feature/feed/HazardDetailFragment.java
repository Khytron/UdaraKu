package com.example.udaraku.feature.feed;

import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.udaraku.R;
import com.example.udaraku.core.constants.AppConstants;
import com.example.udaraku.core.model.HazardCategory;
import com.example.udaraku.core.model.HazardReport;
import com.example.udaraku.core.model.HazardSeverity;
import com.example.udaraku.core.model.UmZone;
import com.example.udaraku.databinding.FragmentHazardDetailBinding;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.snackbar.Snackbar;

/**
 * Full detail screen for a crowdsourced campus hazard report with interactive community verification.
 */
public class HazardDetailFragment extends Fragment {

    private static final String ARG_REPORT_ID = "report_id";

    private FragmentHazardDetailBinding binding;
    private HazardFeedRepository repository;
    private String reportId;

    static HazardDetailFragment newInstance(@NonNull String reportId) {
        HazardDetailFragment fragment = new HazardDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_REPORT_ID, reportId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHazardDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = new HazardFeedRepository(requireContext());
        reportId = getArguments() != null ? getArguments().getString(ARG_REPORT_ID) : null;

        binding.feedDetailAutoClearHint.setText(getString(
                R.string.feed_detail_auto_clear_hint, AppConstants.AUTO_CLEAR_THRESHOLD));

        binding.feedDetailBtnConfirm.setOnClickListener(v -> {
            if (reportId == null) return;
            boolean wasConfirmed = repository.hasUserConfirmed(reportId);
            HazardReport updated = repository.toggleConfirm(reportId);
            if (updated != null) {
                renderReport(updated);
                Snackbar.make(binding.getRoot(),
                        wasConfirmed ? R.string.feed_msg_unconfirmed : R.string.feed_msg_confirmed,
                        Snackbar.LENGTH_SHORT).show();
            }
        });

        binding.feedDetailBtnCleared.setOnClickListener(v -> {
            if (reportId == null) return;
            boolean wasCleared = repository.hasUserMarkedCleared(reportId);
            HazardReport updated = repository.toggleMarkCleared(reportId);
            if (updated != null) {
                renderReport(updated);
                String msg;
                if (wasCleared) {
                    msg = getString(R.string.feed_msg_uncleared);
                } else if (updated.isCleared()) {
                    msg = getString(R.string.feed_msg_auto_cleared);
                } else {
                    msg = getString(R.string.feed_msg_marked_cleared,
                            updated.getClearedCount(), AppConstants.AUTO_CLEAR_THRESHOLD);
                }
                Snackbar.make(binding.getRoot(), msg, Snackbar.LENGTH_SHORT).show();
            }
        });

        HazardReport report = reportId == null ? null : repository.findById(reportId);
        if (report == null) {
            binding.feedDetailCard.setVisibility(View.GONE);
            binding.feedDetailNotFound.setVisibility(View.VISIBLE);
        } else {
            renderReport(report);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void renderReport(@NonNull HazardReport report) {
        binding.feedDetailCard.setVisibility(View.VISIBLE);
        binding.feedDetailNotFound.setVisibility(View.GONE);

        UmZone zone = UmZone.fromId(report.getZoneId());
        HazardCategory category = HazardCategory.fromId(report.getCategoryId());
        HazardSeverity severity = HazardSeverity.fromId(report.getSeverityId());

        binding.feedDetailZone.setText(zone.getDisplayName());
        binding.feedDetailCategory.setText(category.getDisplayName());
        binding.feedDetailSeverity.setText(severity.getDisplayName());
        binding.feedDetailSeverity.setTextColor(
                ContextCompat.getColor(requireContext(), severity.getColorRes()));
        binding.feedDetailNote.setText(report.getNote());
        binding.feedDetailIndoorTip.setText(zone.getIndoorAlternative());

        CharSequence relative = DateUtils.getRelativeTimeSpanString(
                report.getUpdatedAtMillis(),
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS
        );
        binding.feedDetailTime.setText(relative);

        GradientDrawable pill = new GradientDrawable();
        pill.setCornerRadius(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 12f, getResources().getDisplayMetrics()));
        if (report.isCleared()) {
            pill.setColor(MaterialColors.getColor(
                    binding.feedDetailStatus,
                    com.google.android.material.R.attr.colorSurfaceVariant));
            binding.feedDetailStatus.setText(R.string.feed_badge_cleared);
            binding.feedDetailStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.udara_on_surface_muted));
        } else {
            pill.setColor(ContextCompat.getColor(requireContext(), R.color.aqi_usg_bg));
            binding.feedDetailStatus.setText(R.string.feed_badge_active);
            binding.feedDetailStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.aqi_usg));
        }
        binding.feedDetailStatus.setBackground(pill);

        Bitmap photo = HazardFeedRepository.decodeThumbnail(report.getPhotoBase64());
        if (photo != null) {
            binding.feedDetailPhoto.setVisibility(View.VISIBLE);
            binding.feedDetailPhoto.setImageBitmap(photo);
        } else {
            binding.feedDetailPhoto.setVisibility(View.GONE);
            binding.feedDetailPhoto.setImageDrawable(null);
        }

        boolean confirmed = repository.hasUserConfirmed(report.getId());
        boolean clearedVoted = repository.hasUserMarkedCleared(report.getId());

        binding.feedDetailBtnConfirm.setText(getString(
                confirmed ? R.string.feed_btn_confirmed : R.string.feed_btn_confirm,
                report.getConfirmCount()));
        binding.feedDetailBtnConfirm.setBackgroundColor(confirmed
                ? MaterialColors.getColor(binding.feedDetailBtnConfirm,
                com.google.android.material.R.attr.colorPrimaryContainer)
                : 0);

        binding.feedDetailBtnCleared.setText(
                getString(R.string.feed_btn_mark_cleared, report.getClearedCount()));
        binding.feedDetailBtnCleared.setBackgroundColor(clearedVoted
                ? ContextCompat.getColor(requireContext(), R.color.aqi_good_bg)
                : 0);
    }
}
