package com.example.scam_call_detector;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.scam_call_detector.databinding.ActivityAppSettingsBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class AppSettings extends AppCompatActivity {
    BottomNavigationView bottomNav; // bottom navigation bar

    // basically the main() method, put everything that actually runs in here
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivityAppSettingsBinding binding = ActivityAppSettingsBinding .inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.fab.setOnClickListener(
                view -> contactAdmin());

        // select settings button, switch to different activities
        bottomNav = findViewById(R.id.bottomNavigationView);
        bottomNav.setSelectedItemId(R.id.action_settings);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.go_home) {
                startActivity(new Intent(this, MainActivity.class));
                return true;

            } else if (id == R.id.report_phone_number) {
                startActivity(new Intent(this, ReportPhoneNumber.class));
                return true;

            } else if (id == R.id.action_settings) {
                return true;
            } else if(item.getItemId() == R.id.information){
                startActivity(new Intent(this, InformationCards.class));
                return true;
            }

            return false;
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // go to separate settings pages
        findViewById(R.id.view_scam_numbers).setOnClickListener(
                v -> scamNumbers());
        findViewById(R.id.contact_filter).setOnClickListener(
                v -> contactFilter()
        );
        findViewById(R.id.call_log).setOnClickListener(
                v -> callLog()
        );
    }

    // go to scam numbers page
    private void scamNumbers(){
        Intent scamNumbersIntent = new Intent(this, ViewScamNumbers.class);
        startActivity(scamNumbersIntent);
    }

    // go to contact filter page
    private void contactFilter(){
        Intent contactsIntent = new Intent(this, ContactFilter.class);
        startActivity(contactsIntent);
    }

    // go to call logs
    private void callLog(){
        Intent callLogIntent = new Intent(this, CallLogActivity.class);
        startActivity(callLogIntent);
    }

    // go to contact admin
    private void contactAdmin(){
        Intent contactAdminIntent = new Intent(this, ContactAdmin.class);
        startActivity(contactAdminIntent);
    }
}