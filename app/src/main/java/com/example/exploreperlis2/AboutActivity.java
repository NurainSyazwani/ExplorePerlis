package com.example.exploreperlis2;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        TextView aboutText = findViewById(R.id.tvAbout);
        aboutText.setText(
                "Explore Perlis is designed to help tourists discover " +
                        "interesting places, tourist attractions, and local hotspots around Perlis. "
        );

        TextView devText = findViewById(R.id.tvDevelopers);
        devText.setText(
                "1. Nurain Syazwani Binti Kamaruddin (2023858916)\n" +
                        "2. Huda Najwa Binti Abdul Tholid (2023449396)\n" +
                        "3. Siti Nur Hidayah Binti Rozaidi (2023213032)\n" +
                        "4. Amirah Binti Mohd Rushdi (2023298166)"
        );

        Button visitGitHubButton = findViewById(R.id.visitGitHubButton);
        visitGitHubButton.setOnClickListener(v -> {
            String githubUrl = "https://github.com/YourUsername/ExplorePerlis";
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(githubUrl));
            startActivity(browserIntent);
        });

        Button backToHomeButton = findViewById(R.id.backToHomeButton);
        backToHomeButton.setOnClickListener(v -> {
            finish();
        });
    }
}