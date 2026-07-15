package com.example.smartroad;

import android.location.Location;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentManager;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

public class HomeActivity extends AppCompatActivity implements OnMapReadyCallback {

    private TextView tvLatLng;
    private LocationHelper locationHelper;
    private GoogleMap googleMap;
    private Location currentLocation;
    private Marker locationMarker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        String fullName = getIntent().getStringExtra("fullName");
        if (TextUtils.isEmpty(fullName)) {
            fullName = "User";
        }

        TextView tvWelcome = findViewById(R.id.tvWelcome);
        tvWelcome.setText(getString(R.string.welcome_message, fullName));

        tvLatLng = findViewById(R.id.tvLatLng);

        BottomNavHelper.wire(this);
        TopAppBarHelper.wire(this);

        locationHelper = new LocationHelper(this);

        FragmentManager fragmentManager = getSupportFragmentManager();
        SupportMapFragment mapFragment = (SupportMapFragment) fragmentManager.findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        locationHelper.startLocationUpdates(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationResult(Location location) {
                currentLocation = location;
                tvLatLng.setText(getString(R.string.lat_long_format,
                        location.getLatitude(), location.getLongitude()));
                if (googleMap != null) {
                    showCurrentLocationOnMap();
                }
            }

            @Override
            public void onLocationDenied() {
                Toast.makeText(HomeActivity.this, R.string.location_permission_denied, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onLocationFailed(Exception e) {
                Toast.makeText(HomeActivity.this,
                        "Could not get current location: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        locationHelper.stopLocationUpdates();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        locationHelper.stopLocationUpdates();
    }

    @Override
    public void onMapReady(GoogleMap map) {
        googleMap = map;
        if (currentLocation != null) {
            showCurrentLocationOnMap();
        }
    }

    private void showCurrentLocationOnMap() {
        LatLng latLng = new LatLng(currentLocation.getLatitude(), currentLocation.getLongitude());
        if (locationMarker == null) {
            locationMarker = googleMap.addMarker(new MarkerOptions().position(latLng).title(getString(R.string.your_location)));
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f));
        } else {
            locationMarker.setPosition(latLng);
        }
    }
}
