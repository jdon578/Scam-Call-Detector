package com.example.scam_call_detector;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;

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

import com.example.scam_call_detector.databinding.ActivityMainBinding;
import com.google.firebase.firestore.FirebaseFirestore;

import android.view.MenuItem;

import java.util.ArrayList;
import java.util.List;

import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import android.provider.Settings;


public class MainActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 123; // code to request permissions

    private AppBarConfiguration appBarConfiguration; // nav ui
    BottomNavigationView bottomNav; // bottom navigation

    private static final String TAG = "MainActivity"; // for LOGS
    private FirebaseFirestore db; // firestore database, not currently used but here if needed
    private static final int REQUEST_CALL_SCREENING_ROLE = 1; // request code

    private TextView scamBlockStatus; // scam block status text
    private SharedPreferences blockedCallCount; // blocked call count preference
    private TextView blockedCallCounts; // blocked call count text
    private Button scamBlockButton; // scam block button
    private boolean isScamBlockOn; // check if scam block is on through shared preference
    private SharedPreferences sharedPreferences; // shared preferences across app
    private TextView informationLink; // link to information activity

    // basically the main() method, put everything that actually runs in here
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // find homepage parts
        scamBlockStatus = findViewById(R.id.scam_block_status);
        blockedCallCount = getSharedPreferences("blocked_call_count", MODE_PRIVATE);
        blockedCallCounts = findViewById(R.id.blocked_call_count);
        scamBlockButton = findViewById(R.id.scam_block_button);
        sharedPreferences = getSharedPreferences("scam_block_status", MODE_PRIVATE);
        isScamBlockOn = sharedPreferences.getBoolean("isScamBlockOn", false);
        informationLink = findViewById(R.id.information_link);

        updatePage(); // update with scam block status change

        scamBlockButton.setOnClickListener(v -> {
            isScamBlockOn = !isScamBlockOn;
            sharedPreferences.edit().putBoolean("isScamBlockOn", isScamBlockOn).apply();
            updatePage();
        });

        informationLink.setPaintFlags(
                informationLink.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG
        );

        // switch to information activity when clicked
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

        // fragments from initial app creation, will need to remove
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment_content_main);

        if (navHostFragment != null) {
            NavController navController = navHostFragment.getNavController();

            appBarConfiguration = new AppBarConfiguration.Builder(navController.getGraph()).build();
            NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        }

        // contact admin button (the mail icon)
        binding.fab.setOnClickListener(
                view -> contactAdmin());

        // select home button, switch to different activities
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


        // set database
        db = FirebaseFirestore.getInstance();

        // request permissions
        requestCallScreeningRole();
        requestPermissions();
        requestOverlayPermission();
    }

    // update the scam block information when app is opened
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

    // switch to report phone number activity
    private void switchActivities(){
        Intent switchActivityIntent = new Intent(this, ReportPhoneNumber.class);
        startActivity(switchActivityIntent);
    }

    // switch to information activity
    private void switchToInfo(){
        Intent switchActivityInfo = new Intent(this, InformationCards.class);
        startActivity(switchActivityInfo);
    }

    // switch to contact admin activity
    private void contactAdmin(){
        Intent contactAdminIntent = new Intent(this, ContactAdmin.class);
        startActivity(contactAdminIntent);
    }

    // switch to settings activity
    private void switchToSettings(){
        Intent settingsIntent = new Intent(this, AppSettings.class);
        startActivity(settingsIntent);
    }

    // add menu to top, but there's nothing there so this could possibly be deleted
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

    // fragment stuff from initial app creation, can probably be deleted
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

    // request call screening permission to allow incoming phone numbers to be read
    private void requestCallScreeningRole() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

            RoleManager roleManager = (RoleManager) getSystemService(ROLE_SERVICE);

            if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {

                Intent intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING);

                startActivityForResult(intent, REQUEST_CALL_SCREENING_ROLE);
            }
        }
    }

    // request permission to have the "block number" overlay
    private void requestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        } //else {
            //Toast.makeText(this, "Overlay permission is already granted", Toast.LENGTH_SHORT).show();
        //}
    }

    // request rest of permissions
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
        //} // shows up every time app is opened, can include for debugging purposes (if needed)
    }

    // check if all permissions have been requested, only after initial permission request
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