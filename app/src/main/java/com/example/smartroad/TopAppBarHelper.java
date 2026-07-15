package com.example.smartroad;

import android.content.Intent;
import android.view.View;
import android.widget.PopupMenu;

import androidx.appcompat.app.AppCompatActivity;

/**
 * Wires the shared top_app_bar.xml on any activity that includes it: the hazard icon takes the
 * user to the crowdsourced hazard map (markers, filter, refresh), and the overflow (3-dot) menu
 * offers About. Both are no-ops if the destination is the screen already showing.
 */
public final class TopAppBarHelper {

    private TopAppBarHelper() {
    }

    public static void wire(AppCompatActivity activity) {
        activity.findViewById(R.id.btnHazardMap).setOnClickListener(v -> {
            if (!activity.getClass().equals(HazardMapActivity.class)) {
                activity.startActivity(new Intent(activity, HazardMapActivity.class));
            }
        });

        View overflowButton = activity.findViewById(R.id.btnOverflowMenu);
        overflowButton.setOnClickListener(v -> {
            PopupMenu popupMenu = new PopupMenu(activity, overflowButton);
            popupMenu.inflate(R.menu.top_app_bar_menu);
            popupMenu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.menu_about) {
                    if (!activity.getClass().equals(AboutActivity.class)) {
                        activity.startActivity(new Intent(activity, AboutActivity.class));
                    }
                    return true;
                }
                return false;
            });
            popupMenu.show();
        });
    }
}
