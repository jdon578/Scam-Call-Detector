package com.example.scam_call_detector;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;


import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;


import org.json.JSONArray;
import org.json.JSONObject;


public class ScamOverlayService extends Service {

    private WindowManager windowManager;
    private View overlayView;
    private TelephonyManager telephonyManager;
    private TelephonyCallback telephonyCallback;

    private  String phoneNumber;
    private  String scamType;
    private boolean activeState = false; // to check if the call is active, if not, stop the service
    private SharedPreferences sharedPreferences; // store the block numbers locally

    /**
     * Called by the system every time a client explicitly starts the service
     * @param intent The Intent supplied to {@link android.content.Context#startService},
     * as given.  This may be null if the service is being restarted after
     * its process has gone away, and it had previously returned anything
     * except {@link #START_STICKY_COMPATIBILITY}.
     * @param flags Additional data about this start request.
     * @param startId A unique integer representing this specific request to
     * start.  Use with {@link #stopSelfResult(int)}.
     *
     * @return
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
         phoneNumber = intent.getStringExtra("phoneNumber");
         scamType = intent.getStringExtra("scamType");
        registerCallStateListener();
        return START_NOT_STICKY;
    }

    /**
     * Show the overlay on the screen when the suspicious number is called
     * @param phoneNumber
     * @param scamType
     */
    private void showOverlay(String phoneNumber, String scamType) {
        // check if the overlay permission is granted
        if (!Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }
        //remove the overlay if it exists
        removeOverlay();

        // create the overlay view
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setPadding(60, 50, 60, 40);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#F9F6FD"));
        bg.setCornerRadius(40f);
        bg.setStroke(6, Color.parseColor("#6A4C93"));
        layout.setBackground(bg);

        TextView title = new TextView(this);
        title.setText("Phone number flagged as scam");
        title.setTextSize(22);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.BLACK);

        TextView info = new TextView(this);
        info.setText( "scam type：" + scamType);
        info.setGravity(Gravity.CENTER_HORIZONTAL);
        info.setTextSize(16);
        info.setTextColor(Color.BLACK);
        info.setPadding(0, 30, 0, 30);

        Button botton = new Button(this);
        botton.setText("Block this caller");
        botton.setBackgroundColor(Color.RED);
        botton.setTextColor(Color.WHITE);
        //save the block number to the shared preferences when the button is clicked
        botton.setOnClickListener(v -> {
            saveBlockNumber(phoneNumber, scamType);
            removeOverlay();
            stopSelf();
        });

        layout.addView(title);
        layout.addView(info);
        layout.addView(botton);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                (int) (getResources().getDisplayMetrics().widthPixels * 0.9),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.CENTER;

        overlayView = layout;
        windowManager.addView(overlayView, params);
    }

    /**
     * Register the call state listener
     */
    private void registerCallStateListener() {
        telephonyManager = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);
        telephonyCallback = new CallState();
        telephonyManager.registerTelephonyCallback(ContextCompat.getMainExecutor(this), telephonyCallback);
    }

    /**
     * Call state listener
     */
    private class CallState extends TelephonyCallback implements TelephonyCallback.CallStateListener {
        @Override
        public void onCallStateChanged(int state) {
            Log.d("OverlayService", "call state = " + state);
            // when call is ringing, show the overlay
            if (state == TelephonyManager.CALL_STATE_RINGING ) {
                activeState = true;
                showNotification(phoneNumber,scamType);
                showOverlay(phoneNumber,scamType);
            }
            // when call is answered, show the overlay
            else if( state == TelephonyManager.CALL_STATE_OFFHOOK ){
                activeState = true;
                if(overlayView == null){
                    showOverlay(phoneNumber,scamType);
                }
            }
            // when call has ended, stop the service
            else if (state == TelephonyManager.CALL_STATE_IDLE && activeState) {
                activeState = false;
                stopSelf();
            }
        }
    }

    /**
     * Remove the overlay view
     */
    private void removeOverlay() {
        if (windowManager != null && overlayView != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Exception e) {
                Log.e("OverlayService", "Failed to remove overlay view");
            }
            overlayView = null;
        }
    }

    /**
     * Called by the system to notify a Service that it is no longer used and is being removed.
     */
    @Override
    public void onDestroy() {
        removeOverlay();
        if (telephonyManager != null && telephonyCallback != null) {
            telephonyManager.unregisterTelephonyCallback(telephonyCallback);
        }
        super.onDestroy();
    }


    @Override
    public IBinder onBind(Intent intent) { return null; }

    /**
     * Show the notification when the suspicious number is called
     * @param phoneNumber
     * @param scamType
     */
    public void showNotification(String phoneNumber, String scamType){
        NotificationManager manager = getSystemService (NotificationManager.class);
        if(manager == null){
            return;
        }

        String channelId = "scamAlert";

        // create the notification channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Scam Call Alerts", NotificationManager.IMPORTANCE_HIGH);
            manager.createNotificationChannel(channel);
        }
        //to check if the notification permission is granted
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
        {
            Log.w("IncomeCall", "Notification permission not granted");
            return;
        }
        // create the notification
        Notification notification = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_report_foreground)
                .setContentTitle("Phone number flagged as scam")
                .setContentText("Scam type: " + scamType)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setAutoCancel(true)
                .build();

        NotificationManagerCompat.from(this).notify(phoneNumber.hashCode(), notification);
    }

    /**
     * Get the block numbers from the shared preferences
     * @param key
     * @return
     */
    private JSONArray getBlockNumbers(String key){
        String json = sharedPreferences.getString(key, null);
        if(json != null) {
            try{
                JSONArray blockNumbers = new JSONArray(json);
                return blockNumbers;
            }catch (Exception e){
                e.printStackTrace();
            }
        }
        return new JSONArray();
    }

    /**
     * Save the block number to the shared preferences
     * @param number
     * @param type
     */
    private void saveBlockNumber(String number, String type){
        sharedPreferences = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        String key = "blocked_numbers";
        JSONArray blockNumbers = getBlockNumbers("blocked_numbers");
        try{
            JSONObject blockNumber = new JSONObject();

            number = number.replaceAll("[^0-9]","");
            blockNumber.put("phoneNumber",number);
            blockNumber.put("scamType", type);

            blockNumbers.put(blockNumber);

            sharedPreferences.edit().putString(key, blockNumbers.toString()).apply();
        }catch (Exception e){
            e.printStackTrace();
        }

    }
}