package com.example.individualassignment_aimanhasan;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        // GitHub link — opens the repository in a browser
        TextView tvGithubLink = findViewById(R.id.tvGithubLink);
        tvGithubLink.setOnClickListener(v -> {
            String url = "https://github.com/komander-aiman/ICT602";
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            startActivity(intent);
        });

        // TNB link — opens tnb.com.my for users to verify current tariff rates
        TextView tvTnbLink = findViewById(R.id.tvTnbLink);
        tvTnbLink.setOnClickListener(v -> {
            String url = "https://www.tnb.com.my/residential/pricing-tariffs";
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            startActivity(intent);
        });
    }
}
