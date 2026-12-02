package com.example.scam_call_detector;

import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import android.content.Intent;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.example.scam_call_detector.databinding.ActivityReportPhoneNumberBinding;

import org.json.JSONObject;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

// Use Google's libphonenumber library to check if a phone number is valid
//Version: 9.0.40
//Source: https://github.com/google/libphonenumber

import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.Phonenumber;
import com.google.i18n.phonenumbers.geocoding.PhoneNumberOfflineGeocoder;


public class ReportPhoneNumber extends AppCompatActivity {

    private static final String TAG = "ReportPhoneNumber"; // for the LOGS when using database calls
    private FirebaseFirestore db; // firestore database
    BottomNavigationView bottomNav; // bottom navigation

    EditText phoneNumberEdit; // phone number text edit
    Spinner numberTypeEdit; // number type dropdown
    Spinner scamTypeEdit; // scam type dropdown
    EditText otherEdit; // other information text edit

    private final OkHttpClient client = new OkHttpClient(); // https get connection for global scam database
    private static final String API_TOKEN = "6mxdtn5wck20glbyz4j1pq3s7e9fio"; // api token for global scam database
    // if you are not able to fetch anymore for some reason, go to https://scamsearch.io/ and sign up for your own token

    // basically the main() method, put everything that actually runs in here
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivityReportPhoneNumberBinding  binding = ActivityReportPhoneNumberBinding .inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.fab.setOnClickListener(
                view -> contactAdmin());

        bottomNav = findViewById(R.id.bottomNavigationView);

        // bottom nav, allows switching to other pages
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.go_home) {
                startActivity(new Intent(this, MainActivity.class));
                return true;

            } else if (id == R.id.report_phone_number) {
                return true;

            } else if (id == R.id.action_settings) {
                startActivity(new Intent(this, AppSettings.class));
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

        bottomNav.setSelectedItemId(R.id.report_phone_number); // report has a darker background since it's selected
        db = FirebaseFirestore.getInstance(); // getting the firestore database from firebase

        // if the report button in call logs is clicked, auto-fill phone number
        String phoneNumber = getIntent().getStringExtra("phoneNumber");
        phoneNumberEdit = findViewById(R.id.phone_number);
        phoneNumberEdit.setText(phoneNumber, TextView.BufferType.EDITABLE);


        // submitting information
        findViewById(R.id.submit_phone).setOnClickListener(
                new View.OnClickListener(){

                    @Override
                    public void onClick(View v) {
                        // get phone number
                        phoneNumberEdit = findViewById(R.id.phone_number);
                        String phoneNumber = phoneNumberEdit.getText().toString();

                        // verify phone number is valid according to US standards (10 numbers, etc)
                        PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();
                        Phonenumber.PhoneNumber phoneNumberObj = null;
                        try {
                            phoneNumberObj = phoneUtil.parse(phoneNumber, "US");
                            boolean isValid = phoneUtil.isValidNumber(phoneNumberObj);
                            if(!isValid){
                                Toast.makeText(getApplicationContext(), "Invalid phone number", Toast.LENGTH_SHORT).show();
                                return;
                            }
                        } catch (NumberParseException e) {
                            e.printStackTrace();
                            return;
                        }

                        // get phone number type
                        numberTypeEdit = findViewById(R.id.number_type);
                        String numberType = numberTypeEdit.getSelectedItem().toString();
                        // get scam type
                        scamTypeEdit = findViewById(R.id.scam_type);
                        String scamType = scamTypeEdit.getSelectedItem().toString();
                        // get location from phone number area code
                        String location = getLocation(phoneNumber);
                        // get other information
                        otherEdit = findViewById(R.id.other_information);
                        String other = otherEdit.getText().toString();
                        // put into array for submission
                        String[] info = {phoneNumber, scamType, location, other, numberType, ""};

                        // if text input is empty, give error
                        if(phoneNumber.isEmpty() || other.isEmpty()){
                            Toast.makeText(getApplicationContext(), "Please enter the data", Toast.LENGTH_SHORT).show();
                        } else {
                            // http get request from scam database to verify phone number is previously reported as scam
                            String url = "https://scamsearch.io/api/search";
                            String type = "phone";
                            String encodedQuery = "";
                            // checking android version, add phone number
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                encodedQuery = URLEncoder.encode(phoneNumber, StandardCharsets.UTF_8);
                            }
                            // format url to include url, phone number, type, and api token
                            String fullUrl = String.format("%s?search=%s&type=%s&api_token=%s", url, encodedQuery, type, API_TOKEN);
                            Request request = new Request.Builder().url(fullUrl).build(); // full http request

                            // asynchronus request
                            client.newCall(request).enqueue(new Callback() {
                                @Override
                                // if request doesn't go through
                                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                                    e.printStackTrace();
                                    runOnUiThread(() ->
                                            Toast.makeText(ReportPhoneNumber.this, "Request failed", Toast.LENGTH_SHORT).show()
                                    );
                                }

                                // if request goes through
                                @Override
                                public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                                    // if successful and body is not null, put into info array for submission
                                    if (response.isSuccessful() && response.body() != null) {
                                        final String responseData = response.body().string();
                                        info[5] = responseData;
                                        boolean isFound = false;

                                        try{
                                            JSONObject jsonObject = new JSONObject(responseData);
                                            isFound = jsonObject.optBoolean("status",false);
                                        } catch (Exception e){
                                            isFound = false;
                                        }

                                        runOnUiThread(() ->
                                                Toast.makeText(ReportPhoneNumber.this, "Request received", Toast.LENGTH_SHORT).show()
                                        );
                                        submitReport(info, isFound);
                                    }
                                }
                            });
                        }
                    }
                });
    }

    // submit report to firestore database
    public void submitReport(String[] info, boolean isFound ){
        Map<String, Object> phone_numbers = new HashMap<>();
        phone_numbers.put("phoneNumber", info[0]);
        phone_numbers.put("location", info[2]);
        phone_numbers.put("numberType", info[4]);
        phone_numbers.put("scamType", info[1]);
        phone_numbers.put("other", info[3]);
        phone_numbers.put("status", "pending");
        phone_numbers.put("globalStatus", info[5]); // change with global database verification

        DocumentReference pendingRef = db.collection("phone_numbers").document();

        // send information to firestore database
        pendingRef.set(phone_numbers)
                .addOnCompleteListener(this, new OnCompleteListener<Void>() {
                    @Override
                    public void onComplete(@NonNull Task<Void> task) {
                        Log.d(TAG, "write:onComplete");
                        if(!task.isSuccessful()){
                            Log.w(TAG, "write:onComplete:failed", task.getException());
                            Snackbar.make(findViewById(R.id.submit_phone), "Unsuccessful " + task.getException(), Snackbar.LENGTH_SHORT).show();
                        }
                        else {
                            String id = pendingRef.getId();
                            Log.d(TAG, "id: " + id);
                            if(isFound){
                                verifiedReport(id);
                            }

                            new AlertDialog.Builder(ReportPhoneNumber.this)
                                    .setTitle("Report Confirmation")
                                    .setMessage("\nYou have successfully submitted the report.")
                                    .setPositiveButton("Confirm",null)
                                    .show();
                        }
                    }
                });
    }

    /**
     * set the status of the report to verified and move it to the verified_numbers collection
     * @param id
     */
    public void verifiedReport(String id)
    {
        DocumentReference pendingRef = db.collection("phone_numbers").document(id);
        DocumentReference verifiedRef = db.collection("verified_numbers").document(id);

        pendingRef.get().addOnCompleteListener(this, new OnCompleteListener<DocumentSnapshot>() {
            @Override
            public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                Log.d(TAG, "write:onComplete");

                if (!task.isSuccessful()) {
                    Log.w(TAG, "write:onComplete:failed", task.getException());
                    Snackbar.make(findViewById(R.id.submit_phone),
                            "Unsuccessful " + task.getException(),
                            Snackbar.LENGTH_SHORT).show();
                    return;
                }

                DocumentSnapshot document = task.getResult();
                if (document == null || !document.exists()) {
                    Log.d(TAG, "No such document");
                    return;
                }
                Log.d(TAG, "Document exists");

                Map<String, Object> data = document.getData();
                if (data == null) {
                    return;
                }

                data.put("status", "verified");
                verifiedRef.set(data).addOnCompleteListener(ReportPhoneNumber.this,
                        new OnCompleteListener<Void>() {
                            @Override
                            public void onComplete(@NonNull Task<Void> task) {
                                Log.d(TAG, "verified_numbers:onComplete");

                                if (!task.isSuccessful()) {
                                    Log.w(TAG, "verified_numbers:failed", task.getException());
                                    Snackbar.make(findViewById(R.id.submit_phone),
                                            "Unsuccessful " + task.getException(),
                                            Snackbar.LENGTH_SHORT).show();
                                    return;
                                }

                                pendingRef.update("status", "verified")
                                        .addOnCompleteListener(ReportPhoneNumber.this,
                                                new OnCompleteListener<Void>() {
                                                    @Override
                                                    public void onComplete(@NonNull Task<Void> task) {
                                                        Log.d(TAG, "phone_numbers update:onComplete");

                                                        if (!task.isSuccessful()) {
                                                            Log.w(TAG, "phone_numbers update:failed",
                                                                    task.getException());
                                                            Snackbar.make(findViewById(R.id.submit_phone),
                                                                    "Unsuccessful " + task.getException(),
                                                                    Snackbar.LENGTH_SHORT).show();
                                                            return;
                                                        }

                                                        Log.d(TAG, "Verification successful");
                                                    }
                                                });
                            }
                        });
            }
        });
    }

    // get location using google api
    public String getLocation(String phoneNumber) {
        String splitNumber = phoneNumber.substring(0, 3);
        // potentially need more - research non-county area codes
        if(splitNumber.equals("844")){
            return "Toll-Free";
        } else if(splitNumber.equals("800")){
            return "Business";
        }
        PhoneNumberUtil phoneUtil = PhoneNumberUtil.getInstance();
        PhoneNumberOfflineGeocoder geocoder = PhoneNumberOfflineGeocoder.getInstance();
        Phonenumber.PhoneNumber number = null;
        try {
            number = phoneUtil.parse(phoneNumber, "US");
        } catch (NumberParseException e) {
            throw new RuntimeException(e);
        }
        return geocoder.getDescriptionForNumber(number, Locale.ENGLISH);
    }

    // contact admin button
    private void contactAdmin(){
        Intent contactAdminIntent = new Intent(this, ContactAdmin.class);
        startActivity(contactAdminIntent);
    }

    // show toast method (in case it's needed)
    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

}