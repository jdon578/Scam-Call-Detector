package com.example.scam_call_detector;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;

import com.example.scam_call_detector.databinding.ActivityCallLogBinding;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.card.MaterialCardView;
import com.google.api.Distribution;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import android.os.Handler;
import android.os.Looper;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.util.Log;
import android.view.Gravity;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class CallLogActivity extends AppCompatActivity {

    private static final String TAG = "CallLogActivity"; // for LOGS
    private FirebaseFirestore db; // firestore database

    private SwipeRefreshLayout swipeRefreshLayout; // to refresh the call logs

    int[] scrollVal;

    boolean isLoading = false;

    // basically the main() method, put everything that actually runs in here
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivityCallLogBinding binding = ActivityCallLogBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // refresh call logs
        swipeRefreshLayout = findViewById(R.id.swipe_refresh);

        swipeRefreshLayout.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                refreshScreen();
            }
        });

        db = FirebaseFirestore.getInstance(); // firestore database

        scrollVal = new int[]{getCallLogs(0)};
        NestedScrollView nestedScrollView = findViewById(R.id.callScroll);
        nestedScrollView.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener)
                (v, scrollX, scrollY, oldScrollX, oldScrollY) -> {
            View lastChild = v.getChildAt(v.getChildCount() - 1);
            int bottomDiff = lastChild.getBottom() - (v.getHeight() + scrollY);
            if(bottomDiff <= 0 && !isLoading){
                isLoading = true;
                scrollVal[0] = getCallLogs(scrollVal[0]);
            }
        });

        findViewById(R.id.back_arrow).setOnClickListener(v -> finish()); // go back to settings
    }

    // refresh call logs in case there are calls while using the app
    private void refreshScreen() {
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable(){
            @Override
            public void run() {
                getCallLogs(0);
                scrollVal[0] = 0;
                Toast.makeText(CallLogActivity.this, "Refreshed", Toast.LENGTH_LONG).show();
                swipeRefreshLayout.setRefreshing(false);
            }
        }, 3000);
    }

    // goes to report phone number activity and auto filles with phone number
    private void switchToReportAuto(String phoneNumber){
        Intent reportIntent = new Intent(this, ReportPhoneNumber.class);
        reportIntent.putExtra("phoneNumber", phoneNumber);
        startActivity(reportIntent);
    }

    // get all call logs
    private int getCallLogs(int initial){
        Uri callUri = CallLog.Calls.CONTENT_URI;

        String[] callLogs = {
                CallLog.Calls.NUMBER,
                CallLog.Calls.TYPE,
                CallLog.Calls.DATE,
                CallLog.Calls.DURATION
        };

        String sortOrder = CallLog.Calls.DATE + " DESC";

        ContentResolver contentResolver = getContentResolver();

        LinearLayout container = findViewById(R.id.call_log_container);
        if(initial == 0){
            container.removeAllViews();
        }

        int index = 0; // index of where the cursor is in call logs

        // getting the call logs and going through
        try (Cursor cursor = contentResolver.query(callUri, callLogs, null, null, sortOrder)){
            if (cursor == null){
                Log.e(TAG, "Cursor is null");
                return 0;
            }
            int numberID = cursor.getColumnIndex(CallLog.Calls.NUMBER);
            int typeID = cursor.getColumnIndex(CallLog.Calls.TYPE);
            int dateID = cursor.getColumnIndex(CallLog.Calls.DATE);
            int durationID = cursor.getColumnIndex(CallLog.Calls.DURATION);

            if(cursor.moveToPosition(initial)) {

                // only get 10 call logs at a time
                while (cursor.moveToNext() && (index < 10)) {
                    Log.e(TAG, "Index: " + index);
                    Log.e(TAG, "CursorIndex: " + cursor.getPosition());
                    String phoneNumber = cursor.getString(numberID);
                    String callType = cursor.getString(typeID);
                    String callDate = cursor.getString(dateID);
                    String callDuration = cursor.getString(durationID);

                    // all this to convert to a normal day time format
                    Date callDayTime = new Date(Long.parseLong(callDate));
                    LocalDateTime dateTime = callDayTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
                    DateTimeFormatter callDayTimeFormatted = DateTimeFormatter.ofPattern("MM-dd-yyyy hh:mm a");
                    String finalCallDate = dateTime.format(callDayTimeFormatted);

                    // convert call duration from purely seconds to hour:min:sec instead
                    int durINT = Integer.parseInt(callDuration);
                    int hour = 0;
                    int min = 0;
                    int sec = 0;
                    if (durINT > 3600) {
                        hour = durINT / 3600;
                        durINT = durINT - (3600 * hour);
                    }
                    if (durINT > 60) {
                        min = durINT / 60;
                        durINT = durINT - (60 * min);
                    }
                    sec = durINT;

                    // if call was accepted, rejected, etc
                    String dir = "UNKNOWN"; // if call is auto-blocked (usually)
                    int dircode = Integer.parseInt(callType);
                    switch (dircode) {
                        case CallLog.Calls.OUTGOING_TYPE:
                            dir = "OUTGOING";
                            break;
                        case CallLog.Calls.INCOMING_TYPE:
                            dir = "INCOMING";
                            break;
                        case CallLog.Calls.MISSED_TYPE:
                            dir = "MISSED";
                            break;
                        case CallLog.Calls.REJECTED_TYPE:
                            dir = "REJECTED";
                            break;
                    }

                    // add each individual call log info to a card, then to layout
                    MaterialCardView card =
                            new MaterialCardView(
                                    CallLogActivity.this);
                    LinearLayout layout =
                            new LinearLayout(CallLogActivity.this);

                    layout.setOrientation(LinearLayout.VERTICAL);
                    layout.setGravity(Gravity.CENTER_VERTICAL);
                    layout.setPadding(20, 20, 20, 20);

                    // set phone number info
                    TextView phoneText = new TextView(CallLogActivity.this);
                    phoneText.setText(phoneNumber);
                    phoneText.setTextSize(18);

                    // set type info
                    TextView typeText = new TextView(CallLogActivity.this);
                    typeText.setText("Type: " + dir);
                    typeText.setTextSize(18);

                    // set date info
                    TextView dateText = new TextView(CallLogActivity.this);
                    dateText.setText("Date: " + finalCallDate);
                    dateText.setTextSize(18);

                    // set call duration info
                    TextView durationText = new TextView(CallLogActivity.this);
                    @SuppressLint("DefaultLocale") String formatDuration = String.format("%02d:%02d:%02d", hour, min, sec);
                    durationText.setText("Duration: " + formatDuration);
                    durationText.setTextSize(18);

                    layout.addView(phoneText);
                    // if number is in contacts, add name to card
                    TextView nameText = new TextView(CallLogActivity.this);
                    String name = getContact(phoneNumber);
                    if (name != null) {
                        nameText.setText(name);
                        nameText.setTextSize(18);
                        layout.addView(nameText);
                    }
                    layout.addView(typeText);
                    layout.addView(dateText);
                    layout.addView(durationText);

                    // if number is in the firestore database, add scam info and report button
                    db.collection("verified_numbers")
                            .whereEqualTo("phoneNumber", phoneNumber)
                            .get()
                            .addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    if (!task.getResult().isEmpty()) {
                                        DocumentSnapshot document = task.getResult().getDocuments().get(0);
                                        String scamType;
                                        scamType = document.getString("scamType");

                                        TextView scamText = new TextView(CallLogActivity.this);
                                        Button goToReport = new Button(CallLogActivity.this);
                                        if (scamType != null) {
                                            scamText.setText("Scam Type: " + scamType);
                                            scamText.setTextSize(18);
                                            goToReport.setText("Report");
                                            goToReport.setTextSize(16);
                                            goToReport.setOnClickListener(v -> switchToReportAuto(phoneNumber));
                                            layout.addView(scamText);
                                            layout.addView(goToReport);
                                        }

                                        Log.d("IncomeCall", "Scam number found");
                                        Log.d("IncomeCall", "Scam type: " + scamType);

                                    } else {
                                        Log.d("IncomeCall", "Number not found:");
                                    }
                                } else {
                                    Log.d("IncomeCall", "Error getting documents: ", task.getException());
                                }
                            });

                    card.addView(layout);

                    LinearLayout.LayoutParams cardParams =
                            new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT);

                    cardParams.setMargins(0, 0, 0, 25);
                    card.setLayoutParams(cardParams);
                    container.addView(card, index+initial);

                    index++;
                }
            }
        } catch (Exception e){
            Log.e(TAG, "Error getting call logs", e);
        }
        isLoading = false;
        return index+initial;
    }

    // get contact info
    @SuppressLint("Range")
    public String getContact(String phoneNumber) {
        Log.e(TAG, "Initial Phone Number: " + phoneNumber);
        phoneNumber = phoneNumber.replaceAll("[^0-9]", "");
        // MAKE SURE PHONE NUMBERS ARE STANDARDIZED - NO 1 AT BEGINNING SO EVERYTHING CAN BE CHECKED CORRECTLY
        // OR CHECK BACKWARDS, SO THAT 1 DOESNT HAVE TO BE CHECKED
        if(phoneNumber.length() == 10){
            phoneNumber = "1" + phoneNumber;
        }
        Log.e(TAG, "New Phone Number: " + phoneNumber);
        String number = "";
        String name = "";
        ContentResolver cr = getContentResolver();
        Cursor cur = cr.query(ContactsContract.Contacts.CONTENT_URI, null, null,
                null, null);
        if (cur.getCount() > 0) {
            while (cur.moveToNext()) {
                @SuppressLint("Range") String id = cur.getString(cur.getColumnIndex(ContactsContract.Contacts._ID));

                if (Integer.parseInt(cur.getString(
                        cur.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER))) > 0) {
                    Cursor nCur = cr.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            null,
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                            new String[]{id}, null);

                    // retrieve other numbers for the same contact
                    while (nCur.moveToNext()) {
                        number = nCur.getString(nCur.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)).replaceAll("[^0-9]", "");
                        name = nCur.getString(nCur.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                        Log.e(TAG, "Checking Phone Number: " + number);
                        if(number.length() == 10){
                            number = "1" + number;
                            Log.e(TAG, "Number Length = 10: " + number);
                            if(number.equals(phoneNumber)){
                                Log.e(TAG, "Phone Number Found: " + number);
                                nCur.close();
                                return name;
                            }
                        }
                        if(number.equals(phoneNumber)){
                            Log.e(TAG, "Phone Number Found: " + number);
                            nCur.close();
                            return name;
                        }
                    }
                    nCur.close();
                }
            }
        }
        return null;
    }
}