package com.example.smartroad;

import android.content.ActivityNotFoundException;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ReportHazardActivity extends AppCompatActivity {

    private RadioGroup rgHazardType;
    private EditText etDescription;
    private MaterialButton btnChooseImage;
    private ImageView ivPreview;
    private ProgressBar uploadProgressBar;
    private TextView tvUploadStatus;
    private TextView tvGpsCoords;
    private MaterialButton btnSubmit;
    private ProgressBar submitProgressBar;

    private LocationHelper locationHelper;
    private ActivityResultLauncher<String> pickImageLauncher;
    private ActivityResultLauncher<Uri> takePictureLauncher;

    private Location currentLocation;
    private Uri pendingCameraUri;
    private String uploadedPhotoUrl;
    private boolean isUploadingPhoto;
    private String username;

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_hazard);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        rgHazardType = findViewById(R.id.rgHazardType);
        etDescription = findViewById(R.id.etDescription);
        btnChooseImage = findViewById(R.id.btnChooseImage);
        ivPreview = findViewById(R.id.ivPreview);
        uploadProgressBar = findViewById(R.id.uploadProgressBar);
        tvUploadStatus = findViewById(R.id.tvUploadStatus);
        tvGpsCoords = findViewById(R.id.tvGpsCoords);
        btnSubmit = findViewById(R.id.btnSubmit);
        submitProgressBar = findViewById(R.id.submitProgressBar);

        Date now = new Date();
        TextView tvReportDate = findViewById(R.id.tvReportDate);
        TextView tvReportTime = findViewById(R.id.tvReportTime);
        tvReportDate.setText(getString(R.string.label_date,
                new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(now)));
        tvReportTime.setText(getString(R.string.label_time,
                new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)));

        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                handleImageSelected(uri);
            }
        });

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (success && pendingCameraUri != null) {
                handleImageSelected(pendingCameraUri);
            } else {
                Toast.makeText(this, R.string.msg_photo_capture_cancelled, Toast.LENGTH_SHORT).show();
            }
        });

        btnChooseImage.setOnClickListener(v -> showImageSourceDialog());
        btnSubmit.setOnClickListener(v -> attemptSubmit());

        BottomNavHelper.wire(this);
        TopAppBarHelper.wire(this);

        locationHelper = new LocationHelper(this);
        locationHelper.requestCurrentLocation(new LocationHelper.LocationCallback() {
            @Override
            public void onLocationResult(Location location) {
                currentLocation = location;
                tvGpsCoords.setText(getString(R.string.lat_long_format,
                        location.getLatitude(), location.getLongitude()));
            }

            @Override
            public void onLocationDenied() {
                Toast.makeText(ReportHazardActivity.this,
                        R.string.location_permission_denied, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onLocationFailed(Exception e) {
                Toast.makeText(ReportHazardActivity.this,
                        "Could not get current location: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        loadUsername();
    }

    private void showImageSourceDialog() {
        String[] options = {
                getString(R.string.action_take_photo),
                getString(R.string.action_choose_gallery)
        };
        new AlertDialog.Builder(this)
                .setTitle(R.string.action_choose_image)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        launchCamera();
                    } else {
                        pickImageLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void launchCamera() {
        pendingCameraUri = createTempImageUri();
        try {
            takePictureLauncher.launch(pendingCameraUri);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.error_camera_unavailable, Toast.LENGTH_LONG).show();
        }
    }

    private Uri createTempImageUri() {
        File imagesDir = new File(getCacheDir(), "camera_images");
        if (!imagesDir.exists()) {
            imagesDir.mkdirs();
        }
        File imageFile = new File(imagesDir, "hazard_" + System.currentTimeMillis() + ".jpg");
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", imageFile);
    }

    private void handleImageSelected(Uri uri) {
        uploadedPhotoUrl = null;
        ivPreview.setImageURI(uri);
        ivPreview.setVisibility(View.VISIBLE);
        uploadImage(uri);
    }

    private void loadUsername() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        firestore.collection("users").document(currentUser.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    String fetchedUsername = documentSnapshot.getString("username");
                    username = TextUtils.isEmpty(fetchedUsername) ? "Unknown" : fetchedUsername;
                });
    }

    private void uploadImage(Uri uri) {
        isUploadingPhoto = true;
        uploadProgressBar.setVisibility(View.VISIBLE);
        tvUploadStatus.setText(R.string.msg_uploading_photo);
        btnSubmit.setEnabled(false);

        MediaManager.get().upload(uri)
                .unsigned(BuildConfig.CLOUDINARY_UPLOAD_PRESET)
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        isUploadingPhoto = false;
                        Object secureUrl = resultData.get("secure_url");
                        uploadedPhotoUrl = secureUrl != null ? secureUrl.toString() : null;
                        uploadProgressBar.setVisibility(View.GONE);
                        tvUploadStatus.setText(R.string.msg_photo_uploaded);
                        btnSubmit.setEnabled(true);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        isUploadingPhoto = false;
                        uploadedPhotoUrl = null;
                        uploadProgressBar.setVisibility(View.GONE);
                        tvUploadStatus.setText(R.string.msg_photo_upload_failed);
                        btnSubmit.setEnabled(true);
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                    }
                })
                .dispatch();
    }

    private void attemptSubmit() {
        int checkedId = rgHazardType.getCheckedRadioButtonId();
        if (checkedId == -1) {
            Toast.makeText(this, R.string.error_select_hazard_type, Toast.LENGTH_LONG).show();
            return;
        }

        String description = etDescription.getText().toString().trim();
        if (TextUtils.isEmpty(description)) {
            Toast.makeText(this, R.string.error_description_required, Toast.LENGTH_LONG).show();
            return;
        }

        if (isUploadingPhoto) {
            Toast.makeText(this, R.string.msg_uploading_photo, Toast.LENGTH_LONG).show();
            return;
        }

        if (TextUtils.isEmpty(uploadedPhotoUrl)) {
            Toast.makeText(this, R.string.error_photo_required, Toast.LENGTH_LONG).show();
            return;
        }

        if (currentLocation == null) {
            Toast.makeText(this, R.string.error_location_unavailable, Toast.LENGTH_LONG).show();
            return;
        }

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "You must be logged in to submit a report", Toast.LENGTH_LONG).show();
            return;
        }

        RadioButton selectedRadio = findViewById(checkedId);
        String hazardType = selectedRadio.getText().toString();

        submitReport(currentUser.getUid(), hazardType, description);
    }

    private void submitReport(String uid, String hazardType, String description) {
        setSubmitting(true);

        Map<String, Object> report = new HashMap<>();
        report.put("userId", uid);
        report.put("username", TextUtils.isEmpty(username) ? "Unknown" : username);
        report.put("hazardType", hazardType);
        report.put("description", description);
        report.put("photoUrl", uploadedPhotoUrl);
        report.put("latitude", currentLocation.getLatitude());
        report.put("longitude", currentLocation.getLongitude());
        report.put("status", "New");
        report.put("userAgent", "Android " + Build.VERSION.RELEASE);
        report.put("createdAt", Timestamp.now());

        firestore.collection("hazard_reports").add(report)
                .addOnSuccessListener(documentReference -> {
                    setSubmitting(false);
                    Toast.makeText(this, R.string.msg_report_submitted, Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    setSubmitting(false);
                    Toast.makeText(this,
                            getString(R.string.error_submit_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                });
    }

    private void setSubmitting(boolean submitting) {
        submitProgressBar.setVisibility(submitting ? View.VISIBLE : View.GONE);
        btnSubmit.setEnabled(!submitting);
    }
}
