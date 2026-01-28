package com.example.exploreperlis2;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class EditProfileActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;

    private TextInputEditText etEditName, etEditRegion;
    private Button btnSaveProfile;
    private ImageView ivEditProfileImage;
    private ProgressBar uploadProgress;

    private Uri imageUri;
    private FirebaseFirestore db;
    private FirebaseStorage storage;
    private String uid;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        etEditName = findViewById(R.id.etEditName);
        etEditRegion = findViewById(R.id.etEditRegion);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        ivEditProfileImage = findViewById(R.id.ivEditProfileImage);
        uploadProgress = findViewById(R.id.uploadProgress);

        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        uid = FirebaseAuth.getInstance().getCurrentUser().getUid();

        loadExistingData();

        ivEditProfileImage.setOnClickListener(v -> openGallery());

        btnSaveProfile.setOnClickListener(v -> {
            String newName = etEditName.getText().toString().trim();
            String newRegion = etEditRegion.getText().toString().trim();

            if (newName.isEmpty()) {
                etEditName.setError("Name is required");
                return;
            }

            startUpdateProcess(newName, newRegion);
        });
    }

    private void loadExistingData() {
        db.collection("users").document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        etEditName.setText(doc.getString("name"));
                        etEditRegion.setText(doc.getString("region"));
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed to load data", Toast.LENGTH_SHORT).show());
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            imageUri = data.getData();
            ivEditProfileImage.setImageURI(imageUri);
        }
    }

    private void startUpdateProcess(String name, String region) {
        uploadProgress.setVisibility(View.VISIBLE);
        btnSaveProfile.setEnabled(false);

        if (imageUri != null) {
            StorageReference ref = storage.getReference("profile_pics/" + uid + ".jpg");
            ref.putFile(imageUri)
                    .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl()
                            .addOnSuccessListener(uri -> updateProfileData(name, region, uri.toString()))
                            .addOnFailureListener(e -> handleUpdateError("Failed to get image URL"))
                    )
                    .addOnFailureListener(e -> handleUpdateError("Image upload failed"));
        } else {
            updateProfileData(name, region, null);
        }
    }

    private void updateProfileData(String name, String region, @Nullable String imageUrl) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("region", region);
        if (imageUrl != null) updates.put("profileImage", imageUrl);

        db.collection("users").document(uid)
                .set(updates, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    uploadProgress.setVisibility(View.GONE);
                    btnSaveProfile.setEnabled(true);

                    Toast.makeText(this, "Profile Updated", Toast.LENGTH_SHORT).show();

                    Intent intent = new Intent(EditProfileActivity.this, ProfileActivity.class);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> handleUpdateError(e.getMessage()));
    }

    private void handleUpdateError(String msg) {
        uploadProgress.setVisibility(View.GONE);
        btnSaveProfile.setEnabled(true);
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
