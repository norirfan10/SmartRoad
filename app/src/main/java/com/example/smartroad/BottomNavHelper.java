package com.example.smartroad;

import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Wires the shared bottom_nav.xml (Report / Map / Profile) buttons on any activity that
 * includes it. Tapping the tab for the screen already showing is a no-op instead of pushing
 * a duplicate instance onto the back stack. "Map" leads to HomeActivity's live current-location
 * map; the crowdsourced hazard map with markers lives behind the top app bar's hazard icon
 * (see TopAppBarHelper).
 */
public final class BottomNavHelper {

    private BottomNavHelper() {
    }

    public static void wire(AppCompatActivity activity) {
        navigateOnClick(activity, R.id.btnNavReport, ReportHazardActivity.class);
        navigateOnClick(activity, R.id.btnNavMap, HomeActivity.class);
        navigateOnClick(activity, R.id.btnNavProfile, ProfileActivity.class);
    }

    private static void navigateOnClick(AppCompatActivity activity, int buttonId, Class<?> destination) {
        activity.findViewById(buttonId).setOnClickListener(v -> {
            if (!activity.getClass().equals(destination)) {
                activity.startActivity(new Intent(activity, destination));
            }
        });
    }
}
