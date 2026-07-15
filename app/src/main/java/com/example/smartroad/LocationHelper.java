package com.example.smartroad;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Looper;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

/**
 * Wraps runtime ACCESS_FINE_LOCATION permission handling (with a rationale dialog on first
 * denial) plus either a one-shot current-location fetch or continuous updates via
 * FusedLocationProviderClient. Shared by any activity that needs the user's GPS position.
 */
public class LocationHelper {

    private static final long UPDATE_INTERVAL_MS = 5000L;

    public interface LocationCallback {
        void onLocationResult(Location location);

        void onLocationDenied();

        void onLocationFailed(Exception e);
    }

    private final AppCompatActivity activity;
    private final FusedLocationProviderClient fusedLocationClient;
    private final ActivityResultLauncher<String> permissionLauncher;
    private LocationCallback pendingCallback;
    private Runnable pendingGrantedAction;
    private com.google.android.gms.location.LocationCallback activeLocationCallback;

    public LocationHelper(AppCompatActivity activity) {
        this.activity = activity;
        this.fusedLocationClient = LocationServices.getFusedLocationProviderClient(activity);
        this.permissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted && pendingGrantedAction != null) {
                        pendingGrantedAction.run();
                    } else if (!granted && pendingCallback != null) {
                        pendingCallback.onLocationDenied();
                    }
                });
    }

    /** Fetches the current location once. */
    public void requestCurrentLocation(LocationCallback callback) {
        ensurePermissionThen(callback, () -> fetchLocation(callback));
    }

    /** Starts continuous location updates every few seconds until {@link #stopLocationUpdates()} is called. */
    public void startLocationUpdates(LocationCallback callback) {
        ensurePermissionThen(callback, () -> beginLocationUpdates(callback));
    }

    /** Stops any continuous updates started via {@link #startLocationUpdates}. Safe to call even if none are active. */
    public void stopLocationUpdates() {
        if (activeLocationCallback != null) {
            fusedLocationClient.removeLocationUpdates(activeLocationCallback);
            activeLocationCallback = null;
        }
    }

    private void ensurePermissionThen(LocationCallback callback, Runnable grantedAction) {
        this.pendingCallback = callback;
        this.pendingGrantedAction = grantedAction;
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {
            grantedAction.run();
        } else if (activity.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)) {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.location_permission_rationale_title)
                    .setMessage(R.string.location_permission_rationale_message)
                    .setPositiveButton(R.string.action_grant, (dialog, which) ->
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION))
                    .setNegativeButton(R.string.action_not_now, (dialog, which) -> {
                        dialog.dismiss();
                        callback.onLocationDenied();
                    })
                    .show();
        } else {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    @SuppressLint("MissingPermission")
    private void fetchLocation(LocationCallback callback) {
        CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.getToken())
                .addOnSuccessListener(location -> {
                    if (callback != null) {
                        callback.onLocationResult(location);
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onLocationFailed(e);
                    }
                });
    }

    @SuppressLint("MissingPermission")
    private void beginLocationUpdates(LocationCallback callback) {
        stopLocationUpdates();

        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, UPDATE_INTERVAL_MS)
                .setMinUpdateIntervalMillis(UPDATE_INTERVAL_MS)
                .build();

        activeLocationCallback = new com.google.android.gms.location.LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                Location location = locationResult.getLastLocation();
                if (location != null && callback != null) {
                    callback.onLocationResult(location);
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(locationRequest, activeLocationCallback, Looper.getMainLooper())
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onLocationFailed(e);
                    }
                });
    }
}
