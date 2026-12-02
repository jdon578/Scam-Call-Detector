package com.example.scam_call_detector;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.role.RoleManager;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.navigation.fragment.NavHostFragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.scam_call_detector.databinding.ActivityMainBinding;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import android.os.Handler;
import android.os.Looper;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.provider.Settings;


public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 123;

    private AppBarConfiguration appBarConfiguration;
    BottomNavigationView bottomNav;

    private static final String TAG = "MainActivity";
    private FirebaseFirestore db;
    private static final int REQUEST_CALL_SCREENING_ROLE = 1;

    private TextView scamBlockStatus;
    private SharedPreferences blockedCallCount;
    private TextView blockedCallCounts;
    private Button scamBlockButton;
    private boolean isScamBlockOn;
    private SharedPreferences sharedPreferences;
    private TextView informationLink;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        scamBlockStatus = findViewById(R.id.scam_block_status);
        blockedCallCount = getSharedPreferences("blocked_call_count", MODE_PRIVATE);
        blockedCallCounts = findViewById(R.id.blocked_call_count);
        scamBlockButton = findViewById(R.id.scam_block_button);
        sharedPreferences = getSharedPreferences("scam_block_status", MODE_PRIVATE);
        isScamBlockOn = sharedPreferences.getBoolean("isScamBlockOn", false);
        informationLink = findViewById(R.id.information_link);

        updatePage();

        scamBlockButton.setOnClickListener(v -> {
            isScamBlockOn = !isScamBlockOn;
            sharedPreferences.edit().putBoolean("isScamBlockOn", isScamBlockOn).apply();
            updatePage();
        });

        informationLink.setPaintFlags(
                informationLink.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG
        );

        informationLink.setOnClickListener(v -> {
            switchToInfo();
        });

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        setSupportActionBar(binding.toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment_content_main);

        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();

            appBarConfiguration = new AppBarConfiguration.Builder(navController.getGraph()).build();
            NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        }

        binding.fab.setOnClickListener(
                view -> contactAdmin());

        bottomNav = findViewById(R.id.bottomNavigationView);
        bottomNav.setSelectedItemId(R.id.go_home);

        bottomNav.setOnItemSelectedListener(item -> {

            if (item.getItemId() == R.id.report_phone_number) {
                switchActivities();
                return true;
            }

            if (item.getItemId() == R.id.go_home) {
                return true;
            }

            if (item.getItemId() == R.id.action_settings){
                switchToSettings();
                return true;
            }

            if(item.getItemId() == R.id.information){
                switchToInfo();
                return true;
            }

            return false;
        });


        db = FirebaseFirestore.getInstance();
        requestCallScreeningRole();
        requestPermissions();
        requestOverlayPermission();
    }

    private void updatePage(){
        blockedCallCounts.setText(String.valueOf(blockedCallCount.getInt("blocked_call_count", 0)) + " scam calls blocked");
        if(isScamBlockOn){
            scamBlockStatus.setText("SCAM BLOCK IS ON");
            scamBlockButton.setText("TURN OFF");
        }
        else{
            scamBlockStatus.setText("SCAM BLOCK IS OFF");
            scamBlockButton.setText("TURN ON");
        }
    }
    private void switchActivities(){
        Intent switchActivityIntent = new Intent(this, ReportPhoneNumber.class);
        startActivity(switchActivityIntent);
    }

    private void switchToReportAuto(String phoneNumber){
        Intent reportIntent = new Intent(this, ReportPhoneNumber.class);
        reportIntent.putExtra("phoneNumber", phoneNumber);
        startActivity(reportIntent);
    }

    private void switchToInfo(){
        Intent switchActivityInfo = new Intent(this, InformationCards.class);
        startActivity(switchActivityInfo);
    }

    private void contactAdmin(){
        Intent contactAdminIntent = new Intent(this, ContactAdmin.class);
        startActivity(contactAdminIntent);
    }

    private void switchToSettings(){
        Intent settingsIntent = new Intent(this, AppSettings.class);
        startActivity(settingsIntent);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_settings) {
            /*Intent myIntent = new Intent(this, ReportPhoneNumber.class);
            startActivity(myIntent);*/
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment_content_main);
        boolean handled = false;
        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();
            handled = NavigationUI.navigateUp(navController, appBarConfiguration);
        }
        return handled || super.onSupportNavigateUp();
    }

    private void requestCallScreeningRole() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            RoleManager roleManager = (RoleManager) getSystemService(ROLE_SERVICE);

            if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {

                Intent intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING);

                startActivityForResult(intent, REQUEST_CALL_SCREENING_ROLE);
            }
        }
    }

    private void requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } //else {
            //Toast.makeText(this, "Overlay permission is already granted", Toast.LENGTH_SHORT).show();
        //}
    }


    private void requestPermissions() {
        // from GeeksforGeeks
        String[] permissions = {
                Manifest.permission.READ_CALL_LOG,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.INTERNET
        };

        List<String> permissionsToRequest = new ArrayList<>();

        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(permission);
            }
        }

        if (!permissionsToRequest.isEmpty()){
            ActivityCompat.requestPermissions(
                    this,
                    permissionsToRequest.toArray(new String[0]),
                    PERMISSION_REQUEST_CODE
            );
        } //else {
            //Toast.makeText(this, "All permissions already granted", Toast.LENGTH_SHORT).show();
        //}
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults){
        // from GeeksforGeeks
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == PERMISSION_REQUEST_CODE){
            List<String> deniedPermissions = new ArrayList<>();

            for (int i = 0; i < permissions.length; i++){
                if (grantResults[i] != PackageManager.PERMISSION_GRANTED){
                    deniedPermissions.add(permissions[i]);
                }
            }

            if (deniedPermissions.isEmpty()){
                Toast.makeText(this, "All permissions granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Permissions denied: "  + deniedPermissions, Toast.LENGTH_SHORT).show();
            }
        }
    }
}