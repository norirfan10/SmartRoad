package com.example.smartroad;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class HazardMapActivity extends AppCompatActivity implements OnMapReadyCallback, GoogleMap.OnInfoWindowClickListener {

    private GoogleMap googleMap;
    private FirebaseFirestore firestore;
    private LocationHelper locationHelper;

    private final List<HazardReport> allReports = new ArrayList<>();
    private final Map<Marker, HazardReport> markerReportMap = new HashMap<>();

    private final Set<String> selectedHazardTypes = new HashSet<>();
    private final Set<String> selectedStatuses = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hazard_map);

        firestore = FirebaseFirestore.getInstance();
        locationHelper = new LocationHelper(this);

        selectedHazardTypes.addAll(Arrays.asList(
                getString(R.string.hazard_pothole),
                getString(R.string.hazard_flood),
                getString(R.string.hazard_accident),
                getString(R.string.hazard_fallen_tree),
                getString(R.string.hazard_traffic_light)));
        selectedStatuses.addAll(Arrays.asList(
                getString(R.string.status_new),
                getString(R.string.status_under_investigation),
                getString(R.string.status_resolved)));

        BottomNavHelper.wire(this);
        TopAppBarHelper.wire(this);

        findViewById(R.id.btnFilter).setOnClickListener(v -> showFilterDialog());
        findViewById(R.id.btnRefresh).setOnClickListener(v -> loadHazardReports());

        FragmentManager fragmentManager = getSupportFragmentManager();
        SupportMapFragment mapFragment = (SupportMapFragment) fragmentManager.findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap map) {
        googleMap = map;
        googleMap.setOnInfoWindowClickListener(this);
        centerOnCurrentLocation();
        loadHazardReports();
    }

    private void centerOnCurrentLocation() {
        locationHelper.requestCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationResult(Location location) {
                if (googleMap != null) {
                    LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, 15f));
                }
            }

            @Override
            public void onLocationDenied() {
                Toast.makeText(HazardMapActivity.this, R.string.location_permission_denied, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onLocationFailed(Exception e) {
                Toast.makeText(HazardMapActivity.this,
                        "Could not get current location: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadHazardReports() {
        firestore.collection("hazard_reports").get()
                .addOnSuccessListener(querySnapshot -> {
                    allReports.clear();
                    for (QueryDocumentSnapshot document : querySnapshot) {
                        HazardReport report = document.toObject(HazardReport.class);
                        allReports.add(report);
                    }
                    redrawMarkers();
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load hazard reports: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void redrawMarkers() {
        if (googleMap == null) {
            return;
        }
        googleMap.clear();
        markerReportMap.clear();

        LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();
        boolean hasAny = false;

        for (HazardReport report : allReports) {
            if (!selectedHazardTypes.contains(report.hazardType) || !selectedStatuses.contains(report.status)) {
                continue;
            }

            LatLng position = new LatLng(report.latitude, report.longitude);
            MarkerOptions options = new MarkerOptions()
                    .position(position)
                    .title(getString(R.string.marker_title_format, report.hazardType, report.status))
                    .snippet(truncate(report.description))
                    .icon(iconForHazardType(report.hazardType))
                    .alpha(getString(R.string.status_resolved).equals(report.status) ? 0.45f : 1f);

            Marker marker = googleMap.addMarker(options);
            if (marker != null) {
                markerReportMap.put(marker, report);
            }
            boundsBuilder.include(position);
            hasAny = true;
        }

        if (hasAny) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 100));
        }
    }

    private String truncate(String description) {
        if (description == null) {
            return "";
        }
        return description.length() > 60 ? description.substring(0, 60) + "…" : description;
    }

    private BitmapDescriptor iconForHazardType(String hazardType) {
        float hue;
        if (hazardType == null) {
            hue = BitmapDescriptorFactory.HUE_VIOLET;
        } else {
            switch (hazardType) {
                case "Pothole":
                    hue = BitmapDescriptorFactory.HUE_ORANGE;
                    break;
                case "Flood":
                    hue = BitmapDescriptorFactory.HUE_AZURE;
                    break;
                case "Accident":
                    hue = BitmapDescriptorFactory.HUE_RED;
                    break;
                case "Fallen Tree":
                    hue = BitmapDescriptorFactory.HUE_GREEN;
                    break;
                case "Traffic Light":
                    hue = BitmapDescriptorFactory.HUE_VIOLET;
                    break;
                default:
                    hue = BitmapDescriptorFactory.HUE_VIOLET;
            }
        }
        return BitmapDescriptorFactory.defaultMarker(hue);
    }

    @Override
    public void onInfoWindowClick(Marker marker) {
        HazardReport report = markerReportMap.get(marker);
        if (report == null) {
            return;
        }
        Intent intent = new Intent(this, HazardDetailsActivity.class);
        intent.putExtra(HazardDetailsActivity.EXTRA_REPORT_ID, report.id);
        startActivity(intent);
    }

    private void showFilterDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_filter, null);

        CheckBox cbPothole = dialogView.findViewById(R.id.cbPothole);
        CheckBox cbFlood = dialogView.findViewById(R.id.cbFlood);
        CheckBox cbAccident = dialogView.findViewById(R.id.cbAccident);
        CheckBox cbFallenTree = dialogView.findViewById(R.id.cbFallenTree);
        CheckBox cbTrafficLight = dialogView.findViewById(R.id.cbTrafficLight);
        CheckBox cbStatusNew = dialogView.findViewById(R.id.cbStatusNew);
        CheckBox cbStatusInvestigation = dialogView.findViewById(R.id.cbStatusInvestigation);
        CheckBox cbStatusResolved = dialogView.findViewById(R.id.cbStatusResolved);

        cbPothole.setChecked(selectedHazardTypes.contains(getString(R.string.hazard_pothole)));
        cbFlood.setChecked(selectedHazardTypes.contains(getString(R.string.hazard_flood)));
        cbAccident.setChecked(selectedHazardTypes.contains(getString(R.string.hazard_accident)));
        cbFallenTree.setChecked(selectedHazardTypes.contains(getString(R.string.hazard_fallen_tree)));
        cbTrafficLight.setChecked(selectedHazardTypes.contains(getString(R.string.hazard_traffic_light)));
        cbStatusNew.setChecked(selectedStatuses.contains(getString(R.string.status_new)));
        cbStatusInvestigation.setChecked(selectedStatuses.contains(getString(R.string.status_under_investigation)));
        cbStatusResolved.setChecked(selectedStatuses.contains(getString(R.string.status_resolved)));

        new AlertDialog.Builder(this)
                .setTitle(R.string.action_filter)
                .setView(dialogView)
                .setPositiveButton(R.string.action_apply, (dialog, which) -> {
                    selectedHazardTypes.clear();
                    if (cbPothole.isChecked()) {
                        selectedHazardTypes.add(getString(R.string.hazard_pothole));
                    }
                    if (cbFlood.isChecked()) {
                        selectedHazardTypes.add(getString(R.string.hazard_flood));
                    }
                    if (cbAccident.isChecked()) {
                        selectedHazardTypes.add(getString(R.string.hazard_accident));
                    }
                    if (cbFallenTree.isChecked()) {
                        selectedHazardTypes.add(getString(R.string.hazard_fallen_tree));
                    }
                    if (cbTrafficLight.isChecked()) {
                        selectedHazardTypes.add(getString(R.string.hazard_traffic_light));
                    }

                    selectedStatuses.clear();
                    if (cbStatusNew.isChecked()) {
                        selectedStatuses.add(getString(R.string.status_new));
                    }
                    if (cbStatusInvestigation.isChecked()) {
                        selectedStatuses.add(getString(R.string.status_under_investigation));
                    }
                    if (cbStatusResolved.isChecked()) {
                        selectedStatuses.add(getString(R.string.status_resolved));
                    }

                    redrawMarkers();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
