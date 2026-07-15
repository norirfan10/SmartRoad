package com.example.smartroad;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class ProfileActivity extends AppCompatActivity {

    private TextView tvAvatarInitials;
    private TextView tvFullName;
    private TextView tvUsername;
    private TextView tvTotalReports;
    private TextView tvResolvedReports;

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        tvAvatarInitials = findViewById(R.id.tvAvatarInitials);
        tvFullName = findViewById(R.id.tvFullName);
        tvUsername = findViewById(R.id.tvUsername);
        tvTotalReports = findViewById(R.id.tvTotalReports);
        tvResolvedReports = findViewById(R.id.tvResolvedReports);
        MaterialButton btnEditProfile = findViewById(R.id.btnEditProfile);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);

        btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(ProfileActivity.this, EditProfileActivity.class)));
        btnLogout.setOnClickListener(v -> logout());

        BottomNavHelper.wire(this);
        TopAppBarHelper.wire(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        String uid = currentUser.getUid();

        firestore.collection("users").document(uid).get()
                .addOnSuccessListener(documentSnapshot -> {
                    String fullName = documentSnapshot.getString("fullName");
                    String username = documentSnapshot.getString("username");

                    tvFullName.setText(fullName != null ? fullName : "User");
                    tvUsername.setText(username != null ? "@" + username : "");
                    tvAvatarInitials.setText(initialsFor(fullName));
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load profile: " + e.getMessage(), Toast.LENGTH_LONG).show());

        loadReportCounts(uid);
    }

    private String initialsFor(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "?";
        }
        String[] parts = fullName.trim().split("\\s+");
        String initials = String.valueOf(parts[0].charAt(0));
        if (parts.length > 1) {
            initials += parts[parts.length - 1].charAt(0);
        }
        return initials.toUpperCase();
    }

    private void loadReportCounts(String uid) {
        CollectionReference hazardReports = firestore.collection("hazard_reports");

        hazardReports.whereEqualTo("userId", uid)
                .count().get(AggregateSource.SERVER)
                .addOnSuccessListener(snapshot -> tvTotalReports.setText(
                        String.valueOf(snapshot.getCount())))
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load report count: " + e.getMessage(), Toast.LENGTH_LONG).show());

        hazardReports.whereEqualTo("userId", uid)
                .whereEqualTo("status", getString(R.string.status_resolved))
                .count().get(AggregateSource.SERVER)
                .addOnSuccessListener(snapshot -> tvResolvedReports.setText(
                        String.valueOf(snapshot.getCount())))
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load resolved count: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void logout() {
        firebaseAuth.signOut();
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
