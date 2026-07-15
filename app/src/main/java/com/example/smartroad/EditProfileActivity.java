package com.example.smartroad;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private TextInputEditText etFullName;
    private TextInputEditText etUsername;
    private MaterialButton btnSaveProfile;
    private ProgressBar progressBarProfile;

    private TextInputEditText etCurrentPassword;
    private TextInputEditText etNewPassword;
    private TextInputEditText etConfirmNewPassword;
    private MaterialButton btnChangePassword;
    private ProgressBar progressBarPassword;

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        ImageButton btnBack = findViewById(R.id.btnBack);
        etFullName = findViewById(R.id.etFullName);
        etUsername = findViewById(R.id.etUsername);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        progressBarProfile = findViewById(R.id.progressBarProfile);

        etCurrentPassword = findViewById(R.id.etCurrentPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmNewPassword = findViewById(R.id.etConfirmNewPassword);
        btnChangePassword = findViewById(R.id.btnChangePassword);
        progressBarPassword = findViewById(R.id.progressBarPassword);

        btnBack.setOnClickListener(v -> finish());
        btnSaveProfile.setOnClickListener(v -> saveProfile());
        btnChangePassword.setOnClickListener(v -> changePassword());

        loadProfile();
    }

    private void loadProfile() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            return;
        }

        firestore.collection("users").document(currentUser.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    etFullName.setText(documentSnapshot.getString("fullName"));
                    etUsername.setText(documentSnapshot.getString("username"));
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Could not load profile: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void saveProfile() {
        String fullName = etFullName.getText().toString().trim();
        String username = etUsername.getText().toString().trim();

        if (TextUtils.isEmpty(fullName)) {
            etFullName.setError("Full name is required");
            etFullName.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(username)) {
            etUsername.setError("Username is required");
            etUsername.requestFocus();
            return;
        }

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            return;
        }

        setProfileLoading(true);
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("username", username);

        firestore.collection("users").document(currentUser.getUid()).update(updates)
                .addOnSuccessListener(unused -> {
                    setProfileLoading(false);
                    Toast.makeText(this, R.string.msg_profile_updated, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    setProfileLoading(false);
                    Toast.makeText(this,
                            "Could not update profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void changePassword() {
        String currentPassword = etCurrentPassword.getText().toString().trim();
        String newPassword = etNewPassword.getText().toString().trim();
        String confirmNewPassword = etConfirmNewPassword.getText().toString().trim();

        if (TextUtils.isEmpty(currentPassword)) {
            etCurrentPassword.setError("Current password is required");
            etCurrentPassword.requestFocus();
            return;
        }
        if (newPassword.length() < 6) {
            etNewPassword.setError("Password must be at least 6 characters");
            etNewPassword.requestFocus();
            return;
        }
        if (!newPassword.equals(confirmNewPassword)) {
            etConfirmNewPassword.setError("Passwords do not match");
            etConfirmNewPassword.requestFocus();
            return;
        }

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null || TextUtils.isEmpty(currentUser.getEmail())) {
            Toast.makeText(this, "Something went wrong. Please try again.", Toast.LENGTH_LONG).show();
            return;
        }

        setPasswordLoading(true);
        AuthCredential credential = EmailAuthProvider.getCredential(currentUser.getEmail(), currentPassword);
        currentUser.reauthenticate(credential)
                .addOnSuccessListener(unused -> currentUser.updatePassword(newPassword)
                        .addOnSuccessListener(unused2 -> {
                            setPasswordLoading(false);
                            etCurrentPassword.setText("");
                            etNewPassword.setText("");
                            etConfirmNewPassword.setText("");
                            Toast.makeText(this, R.string.msg_password_updated, Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            setPasswordLoading(false);
                            Toast.makeText(this,
                                    "Could not update password. Please try again.", Toast.LENGTH_LONG).show();
                        }))
                .addOnFailureListener(e -> {
                    setPasswordLoading(false);
                    if (e instanceof FirebaseAuthInvalidCredentialsException) {
                        etCurrentPassword.setError("Current password is incorrect");
                        etCurrentPassword.requestFocus();
                    } else {
                        Toast.makeText(this,
                                "Something went wrong. Please try again.", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setProfileLoading(boolean loading) {
        progressBarProfile.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSaveProfile.setEnabled(!loading);
    }

    private void setPasswordLoading(boolean loading) {
        progressBarPassword.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnChangePassword.setEnabled(!loading);
    }
}
