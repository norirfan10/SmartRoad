package com.example.smartroad;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class HazardDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_ID = "reportId";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hazard_details);

        TextView tvHazardType = findViewById(R.id.tvHazardType);
        TextView tvReporter = findViewById(R.id.tvReporter);
        TextView tvDescription = findViewById(R.id.tvDescription);
        TextView tvStatus = findViewById(R.id.tvStatus);
        TextView tvCoordinates = findViewById(R.id.tvCoordinates);
        TextView tvReportDate = findViewById(R.id.tvReportDate);
        TextView tvReportTime = findViewById(R.id.tvReportTime);
        ImageView ivPhoto = findViewById(R.id.ivPhoto);
        ImageButton btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> navigateToMap());

        String reportId = getIntent().getStringExtra(EXTRA_REPORT_ID);
        if (TextUtils.isEmpty(reportId)) {
            Toast.makeText(this, R.string.msg_report_not_found, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        FirebaseFirestore.getInstance().collection("hazard_reports").document(reportId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    HazardReport report = documentSnapshot.toObject(HazardReport.class);
                    if (report == null) {
                        Toast.makeText(this, R.string.msg_report_not_found, Toast.LENGTH_LONG).show();
                        finish();
                        return;
                    }

                    tvHazardType.setText(report.hazardType);
                    tvReporter.setText(getString(R.string.label_reporter, report.username));
                    tvDescription.setText(report.description);
                    tvStatus.setText(getString(R.string.label_status_value, report.status));
                    tvCoordinates.setText(getString(R.string.label_coordinates,
                            String.format(Locale.getDefault(), "%.6f, %.6f", report.latitude, report.longitude)));

                    if (report.createdAt != null) {
                        java.util.Date createdAt = report.createdAt.toDate();
                        tvReportDate.setText(getString(R.string.label_date,
                                new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(createdAt)));
                        tvReportTime.setText(getString(R.string.label_time,
                                new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(createdAt)));
                    }

                    if (!TextUtils.isEmpty(report.photoUrl)) {
                        Glide.with(this).load(report.photoUrl).into(ivPhoto);
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this,
                            getString(R.string.error_load_report_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                    finish();
                });
    }

    private void navigateToMap() {
        startActivity(new Intent(this, HazardMapActivity.class));
        finish();
    }
}
