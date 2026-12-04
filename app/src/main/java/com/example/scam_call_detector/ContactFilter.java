package com.example.scam_call_detector;

import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


import org.json.JSONArray;
import org.json.JSONObject;


import java.util.HashMap;
import java.util.Map;



public class ContactFilter extends AppCompatActivity {

    private SharedPreferences sharedPreferences; // store the data locally

    /**
     * Called when the activity is first created.
     * @param savedInstanceState If the activity is being re-initialized after
     *     previously being shut down then this Bundle contains the data it most
     *     recently supplied in {@link #onSaveInstanceState}.  <b><i>Note: Otherwise it is null.</i></b>
     *
     */
    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        sharedPreferences = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        setContentView(R.layout.activity_contact_filter);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        ImageButton filterButton = findViewById(R.id.filter_button);
        TextView main_title = findViewById(R.id.main_title);
        filterButton.setOnClickListener(view -> {
            // show the popup menu
            PopupMenu popup = new PopupMenu(this, filterButton);
            popup.getMenu().add("Blocked Numbers");
            popup.getMenu().add("Contact");
            popup.getMenu().add("Contact Blocked Numbers");
            popup.getMenu().add("Star Numbers");

            popup.setOnMenuItemClickListener(item -> {
                if(item.getTitle().equals("Blocked Numbers")){
                    // switch to blocked numbers page
                    main_title.setText("Blocked Numbers");
                    showBlockNumbers();
                    return true;
                }
                if(item.getTitle().equals("Contact")){
                    // switch to Contact page
                    main_title.setText("Contact");
                    populateList();
                    return true;
                }
                if(item.getTitle().equals("Contact Blocked Numbers")){
                    // switch to Contact Blocked Numbers page
                    main_title.setText("Contact Blocked Numbers");
                    showBlockContactNumbers();
                    return true;
                }
                if(item.getTitle().equals("Star Numbers")){
                    // switch to Star Numbers page
                    main_title.setText("Star Numbers");
                    showStarNumbers();
                    return true;
                }
                return false;
            });

            popup.show();
        });

        populateList();
        findViewById(R.id.back_arrow).setOnClickListener(v -> finish());
    }

    /**
     * Populate the contact list
     */
    @SuppressLint("Range")
    private void populateList(){
       Map<String, Boolean> blockNumbers = new HashMap<>();

       LinearLayout container = findViewById(R.id.contact_container);
       container.removeAllViews();

       JSONArray blockedContactNumbersArray = getBlockNumbers("blocked_contact_numbers");
       for(int i = 0; i < blockedContactNumbersArray.length(); i++){
           try{
               JSONObject blockNumber = blockedContactNumbersArray.getJSONObject(i);
               String number = blockNumber.getString("phoneNumber");
               blockNumbers.put(number, true);
           }catch (Exception e){
               e.printStackTrace();
           }
       }

       // get the contact list
        ContentResolver cr = getContentResolver();
        Cursor cur = cr.query(ContactsContract.Contacts.CONTENT_URI, null, null,
                null, ContactsContract.Contacts.DISPLAY_NAME + " COLLATE NOCASE ASC");
        if (cur.getCount() > 0) {
            String number = null;
            String name = null;
            while (cur.moveToNext()) {
                @SuppressLint("Range") String id = cur.getString(cur.getColumnIndex(ContactsContract.Contacts._ID));

                // check if the contact has phone numbers
                if (Integer.parseInt(cur.getString(
                        cur.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER))) > 0) {
                    Cursor nCur = cr.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            null,
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID +" = ?",
                            new String[]{id}, null);

                    boolean isBlocked = false; // check if the number is blocked, if so, skip it
                    // retrieve other numbers for the same contact
                    while (nCur.moveToNext()) {
                        number = nCur.getString(nCur.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)).replaceAll("[^0-9]","");
                        name = nCur.getString(nCur.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                        if(blockNumbers.containsKey(number)){
                            isBlocked = true;
                            break;
                        }
                    }

                    nCur.close();

                    if(isBlocked) // if the number is blocked, skip it
                        continue;

                    // create a card view to display the number and name
                    com.google.android.material.card.MaterialCardView card =
                            new com.google.android.material.card.MaterialCardView(
                                    ContactFilter.this);
                    LinearLayout layout =
                            new LinearLayout(ContactFilter.this);

                    layout.setOrientation(LinearLayout.VERTICAL);
                    layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
                    layout.setPadding(20, 20, 20, 20);

                    TextView phoneText = new TextView(ContactFilter.this);
                    phoneText.setText(number);
                    phoneText.setTextSize(18);

                    TextView phoneName = new TextView(ContactFilter.this);
                    phoneName.setText(name);
                    phoneName.setTextSize(18);

                    Button blockButton = new Button(ContactFilter.this);
                    blockButton.setText("Block Number");

                    ImageButton starbutton = new ImageButton(ContactFilter.this);
                    starbutton.setImageResource(R.drawable.outline_kid_star_24);
                    starbutton.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                    starbutton.setPadding(15,0,0,0);
                    final boolean[] isStarred = {false}; // check if the number is starred, if so, set the star button to filled


                    String blocknumber =number;
                    String blockname = name;

                    String starNumber =number;
                    String starName = name;

                    // check if the number is starred
                    JSONArray starNumbers = getStarNumbers("star_numbers");
                    for(int i = 0; i < starNumbers.length(); i++){
                        try{
                            JSONObject star = starNumbers.getJSONObject(i);
                            if(star.getString("phoneNumber").equals(starNumber)){
                                isStarred[0] = true;
                                break;
                            }
                        }catch (Exception e){
                            e.printStackTrace();
                        }
                    }

                    if(isStarred[0]){
                        starbutton.setImageResource(R.drawable.filled_kid_star_24);
                    }else{
                        starbutton.setImageResource(R.drawable.outline_kid_star_24);
                    }

                    blockButton.setOnClickListener(view -> {
                        saveBlockNumber("blocked_contact_numbers", blocknumber, blockname);
                        Toast.makeText(ContactFilter.this, "Number blocked", Toast.LENGTH_SHORT).show();
                        populateList();
                    });

                    starbutton.setOnClickListener(view -> {
                        if(isStarred[0]){
                            // delete the star number
                            deleteStarNumber("star_numbers", starNumber);
                            starbutton.setImageResource(R.drawable.outline_kid_star_24);
                            isStarred[0] = false;
                        }else{
                            // save the star number
                            saveStarNumber("star_numbers", starNumber, starName);
                            starbutton.setImageResource(R.drawable.filled_kid_star_24);
                            isStarred[0] = true;
                        }

                    });

                    LinearLayout nameLayout = new LinearLayout(ContactFilter.this);
                    nameLayout.setOrientation(LinearLayout.HORIZONTAL);
                    nameLayout.setGravity(android.view.Gravity.CENTER_VERTICAL);

                    nameLayout.addView(phoneName);
                    nameLayout.addView(starbutton);

                    layout.addView(nameLayout);
                    layout.addView(phoneText);
//                    layout.addView(phoneName);
                    layout.addView(blockButton);

                    card.addView(layout);

                    LinearLayout.LayoutParams cardParams =
                            new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT);

                    cardParams.setMargins(0, 0, 0, 25);
                    card.setLayoutParams(cardParams);
                    container.addView(card);
                }
            }
        }

    }

    /**
     * Show the blocked numbers
     */
    private void showBlockNumbers(){
        LinearLayout container = findViewById(R.id.contact_container);
        container.removeAllViews();

        // get the blocked numbers from shared preferences
        JSONArray blockedNumbersArray = getBlockNumbers("blocked_numbers");

        if(blockedNumbersArray.length() == 0)
        {
            TextView text = new TextView(ContactFilter.this);
            text.setText("No blocked numbers");
            text.setTextSize(18);
            container.addView(text);
            return;
        }

        for(int i = 0; i < blockedNumbersArray.length(); i++)
        {
            try{
                // get the number and scam type from the json object
                JSONObject document = blockedNumbersArray.getJSONObject(i);
                String number = document.getString("phoneNumber");
                String scamType = document.getString("scamType");

                // create a card view to display the number and scam type
                com.google.android.material.card.MaterialCardView card =
                        new com.google.android.material.card.MaterialCardView(
                                ContactFilter.this);
                LinearLayout layout =
                        new LinearLayout(ContactFilter.this);

                layout.setOrientation(LinearLayout.VERTICAL);
                layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
                layout.setPadding(20, 20, 20, 20);

                TextView phoneText = new TextView(ContactFilter.this);
                phoneText.setText(number);
                phoneText.setTextSize(18);

                TextView phoneName = new TextView(ContactFilter.this);
                phoneName.setText(scamType);
                phoneName.setTextSize(18);

                // create a button to unblock the number
                Button unblockButton = new Button(ContactFilter.this);
                unblockButton.setText("Unblock");

                unblockButton.setOnClickListener(view -> {
                   deleteBlockNumber("blocked_numbers", number);
                   Toast.makeText(ContactFilter.this, "Number unblocked", Toast.LENGTH_SHORT).show();
                   showBlockNumbers();
                });

                layout.addView(phoneText);
                layout.addView(phoneName);
                layout.addView(unblockButton);

                card.addView(layout);

                LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);

                cardParams.setMargins(0, 0, 0, 25);
                card.setLayoutParams(cardParams);
                container.addView(card);
            }
            catch (Exception e){
                e.printStackTrace();
            }
        }

        }

    /**
     * Show the contact blocked numbers
     */
    private void showBlockContactNumbers(){
        LinearLayout container = findViewById(R.id.contact_container);
        container.removeAllViews();

        // get the blocked numbers from shared preferences
        JSONArray blockedContactNumbersArray = getBlockNumbers("blocked_contact_numbers");
        if(blockedContactNumbersArray.length() == 0){
            TextView text = new TextView(ContactFilter.this);
            text.setText("No blocked numbers");
            text.setTextSize(18);
            container.addView(text);
            return;
        }
        for(int i = 0; i < blockedContactNumbersArray.length(); i++)
        {
            try {
                // get the number and name from the json object
                JSONObject document = blockedContactNumbersArray.getJSONObject(i);
                String number = document.getString("phoneNumber");
                String name = document.getString("name");
                // create a card view to display the number and name
                com.google.android.material.card.MaterialCardView card =
                        new com.google.android.material.card.MaterialCardView(
                                ContactFilter.this);
                LinearLayout layout =
                        new LinearLayout(ContactFilter.this);
                layout.setOrientation(LinearLayout.VERTICAL);
                layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
                layout.setPadding(20, 20, 20, 20);

                TextView phoneText = new TextView(ContactFilter.this);
                phoneText.setText(number);
                phoneText.setTextSize(18);

                TextView phoneName = new TextView(ContactFilter.this);
                phoneName.setText(name);
                phoneName.setTextSize(18);

                // create a button to unblock the number
                Button unblockButton = new Button(ContactFilter.this);
                unblockButton.setText("Unblock");
                unblockButton.setOnClickListener(view -> {
                    deleteBlockNumber("blocked_contact_numbers", number);
                    Toast.makeText(ContactFilter.this, "Number unblocked", Toast.LENGTH_SHORT).show();
                    showBlockContactNumbers();
                });

                layout.addView(phoneText);
                layout.addView(phoneName);
                layout.addView(unblockButton);

                card.addView(layout);

                LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);

                cardParams.setMargins(0, 0, 0, 25);
                card.setLayoutParams(cardParams);
                container.addView(card);
            }catch (Exception e){
                e.printStackTrace();
            }
        }

    }

    /**
     * Show the star numbers
     */
    private void showStarNumbers(){
        LinearLayout container = findViewById(R.id.contact_container);
        container.removeAllViews();

        // get the star numbers from shared preferences
        JSONArray StarNumbersArray = getStarNumbers("star_numbers");
        if(StarNumbersArray.length() == 0){
            TextView text = new TextView(ContactFilter.this);
            text.setText("No star numbers");
            text.setTextSize(18);
            container.addView(text);
            return;
        }
        for(int i = 0; i < StarNumbersArray.length(); i++)
        {
            try {
                // get the number and name from the json object
                JSONObject document = StarNumbersArray.getJSONObject(i);
                String number = document.getString("phoneNumber");
                String name = document.getString("name");
                // create a card view to display the number and name
                com.google.android.material.card.MaterialCardView card =
                        new com.google.android.material.card.MaterialCardView(
                                ContactFilter.this);
                LinearLayout layout =
                        new LinearLayout(ContactFilter.this);
                layout.setOrientation(LinearLayout.VERTICAL);
                layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
                layout.setPadding(20, 20, 20, 20);

                TextView phoneText = new TextView(ContactFilter.this);
                phoneText.setText(number);
                phoneText.setTextSize(18);

                TextView phoneName = new TextView(ContactFilter.this);
                phoneName.setText(name);
                phoneName.setTextSize(18);

                layout.addView(phoneText);
                layout.addView(phoneName);

                card.addView(layout);

                LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                LinearLayout.LayoutParams.WRAP_CONTENT);

                cardParams.setMargins(0, 0, 0, 25);
                card.setLayoutParams(cardParams);
                container.addView(card);
            }catch (Exception e){
                e.printStackTrace();
            }
        }

    }

    /**
     * Get the block numbers from shared preferences, key is blocked_numbers or blocked_contact_numbers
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
     * Save the block number to shared preferences
     * @param key
     * @param number
     * @param type
     */
    private void saveBlockNumber(String key, String number, String type){
        number = number.replaceAll("[^0-9]","");

        JSONArray blockNumbers = getBlockNumbers(key);

        JSONObject blockNumber = new JSONObject();
        try{
            blockNumber.put("phoneNumber",number);
            if(key.equals("blocked_numbers")){
                blockNumber.put("scamType", type);
            }else{
                blockNumber.put("name", type);
            }

            blockNumbers.put(blockNumber);
            sharedPreferences.edit().putString(key, blockNumbers.toString()).apply();
        }catch (Exception e){
            e.printStackTrace();
        }

    }

    /**
     * Delete the block number from shared preferences
     * @param key
     * @param number
     */
    private void deleteBlockNumber(String key, String number){
        JSONArray blockNumbers = getBlockNumbers(key);
        JSONArray NewBlockNumbers = new JSONArray();
        for(int i = 0; i < blockNumbers.length(); i++){
            try{
                JSONObject blockNumber = blockNumbers.getJSONObject(i);
                if(!blockNumber.getString("phoneNumber").equals(number)){
                    NewBlockNumbers.put(blockNumber);
                }
            }catch (Exception e){
                e.printStackTrace();
            }
        }
        sharedPreferences.edit().putString(key, NewBlockNumbers.toString()).apply();
    }

    /**
     * Get the star numbers from shared preferences
     * @param key
     * @return
     */
    private JSONArray getStarNumbers(String key){
        String json = sharedPreferences.getString(key, null);
        if(json != null) {
            try{
                JSONArray starNumbers = new JSONArray(json);
                return starNumbers;
            }catch (Exception e){
                e.printStackTrace();
            }
        }
        return new JSONArray();
    }

    /**
     * Save the star number to shared preferences
     * @param key
     * @param number
     * @param name
     */
    private void saveStarNumber(String key, String number, String name){
        number = number.replaceAll("[^0-9]","");

        JSONArray starNumbers = getStarNumbers(key);

        JSONObject starNumber = new JSONObject();
        try{

            starNumber.put("phoneNumber",number);
            starNumber.put("name", name);

            starNumbers.put(starNumber);
            sharedPreferences.edit().putString(key, starNumbers.toString()).apply();
        }catch (Exception e){
            e.printStackTrace();
        }

    }

    /**
     * Delete the star number from shared preferences
     * @param key
     * @param number
     */
    private void deleteStarNumber(String key, String number){
        JSONArray StarNumbers = getStarNumbers(key);
        JSONArray NewStarNumbers = new JSONArray();
        for(int i = 0; i < StarNumbers.length(); i++){
            try{
                JSONObject StarNumber = StarNumbers.getJSONObject(i);
                if(!StarNumber.getString("phoneNumber").equals(number)){
                    NewStarNumbers.put(StarNumber);
                }
            }catch (Exception e){
                e.printStackTrace();
            }
        }
        sharedPreferences.edit().putString(key, NewStarNumbers.toString()).apply();
    }


}