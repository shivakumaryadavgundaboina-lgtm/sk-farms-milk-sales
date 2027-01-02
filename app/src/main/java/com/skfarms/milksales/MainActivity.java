
package com.skfarms.milksales;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import android.graphics.Typeface;
import android.content.SharedPreferences;
import android.content.Intent;
import android.net.Uri;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.DocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends Activity {

    EditText customer, phone, litres;
    EditText ownerEmail, ownerPassword;
    Spinner milkType;
    TextView total, selectedDateText, onlineSummary;
    LinearLayout onlineOrderList, manualOrderList;

    FirebaseAuth auth;
    FirebaseFirestore db;
    ListenerRegistration orderListener;

    Calendar selectedDate = Calendar.getInstance();
    ArrayList<String> manualOrders = new ArrayList<>();

    SharedPreferences preferences;

    int cowPrice = 70;
    int buffaloPrice = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        preferences = getSharedPreferences("SK_FARMS", MODE_PRIVATE);

        buildScreen();
        loadManualOrders();
        renderManualOrders();

        if (auth.getCurrentUser() != null) {
            listenForOnlineOrders();
        }
    }

    TextView makeText(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setPadding(8, 10, 8, 10);
        return t;
    }

    EditText makeInput(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setPadding(12, 10, 12, 10);
        return e;
    }

    Button makeButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        return b;
    }

    void buildScreen() {

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(16, 16, 16, 20);

        scroll.addView(root);
        setContentView(scroll);

        TextView heading = makeText("SK FARMS MILK SALES", 25);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(android.view.Gravity.CENTER);
        root.addView(heading);

        TextView prices = makeText(
                "Cow Milk: ₹70 / litre\nBuffalo Milk: ₹100 / litre", 17);
        prices.setGravity(android.view.Gravity.CENTER);
        root.addView(prices);

        root.addView(makeText("CUSTOMER ORDER ENTRY", 20));

        customer = makeInput("Customer name");
        root.addView(customer);

        phone = makeInput("Mobile number");
        phone.setInputType(3);
        root.addView(phone);

        milkType = new Spinner(this);
        String[] types = {"Cow Milk", "Buffalo Milk"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                types
        );

        milkType.setAdapter(adapter);
        root.addView(milkType);

        litres = makeInput("Quantity in litres");
        litres.setInputType(8194);
        root.addView(litres);

        total = makeText("Total: ₹0", 20);
        total.setTypeface(null, Typeface.BOLD);
        root.addView(total);

        Button calculate = makeButton("Calculate Total");
        root.addView(calculate);
        calculate.setOnClickListener(v -> updateTotal());

        milkType.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent, View view,
                            int position, long id) {
                        updateTotal();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });

        Button manualSave = makeButton("SAVE MANUAL ORDER");
        root.addView(manualSave);
        manualSave.setOnClickListener(v -> saveManualOrder());

        root.addView(makeText("MANUAL ORDERS", 20));

        manualOrderList = new LinearLayout(this);
        manualOrderList.setOrientation(LinearLayout.VERTICAL);
        root.addView(manualOrderList);

        root.addView(makeText("OWNER LOGIN", 20));

        ownerEmail = makeInput("Owner email");
        ownerEmail.setInputType(33);
        root.addView(ownerEmail);

        ownerPassword = makeInput("Owner password");
        ownerPassword.setInputType(129);
        root.addView(ownerPassword);

        Button login = makeButton("OWNER LOGIN");
        root.addView(login);
        login.setOnClickListener(v -> signInOwner());

        Button logout = makeButton("LOGOUT");
        root.addView(logout);
        logout.setOnClickListener(v -> signOutOwner());

        root.addView(makeText("ONLINE CUSTOMER ORDERS", 20));

        Button dateButton = makeButton("SELECT DELIVERY DATE");
        root.addView(dateButton);
        dateButton.setOnClickListener(v -> chooseDate());

        selectedDateText = makeText("", 16);
        root.addView(selectedDateText);
        updateDateText();

        onlineSummary = makeText("Please login to view online orders.", 16);
        root.addView(onlineSummary);

        onlineOrderList = new LinearLayout(this);
        onlineOrderList.setOrientation(LinearLayout.VERTICAL);
        root.addView(onlineOrderList);
    }

    void updateTotal() {
        if (total == null || litres == null || milkType == null) {
            return;
        }

        String quantityText = litres.getText().toString().trim();

        if (quantityText.isEmpty()) {
            total.setText("Total: ₹0");
            return;
        }

        try {
            double quantity = Double.parseDouble(quantityText);

            if (quantity < 0) {
                total.setText("Invalid quantity");
                return;
            }

            int price = milkType.getSelectedItemPosition() == 0
                    ? cowPrice : buffaloPrice;

            total.setText("Total: ₹" + (quantity * price));

        } catch (Exception e) {
            total.setText("Enter valid quantity");
        }
    }

    String getDateString() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()
        ).format(selectedDate.getTime());
    }

    void updateDateText() {
        if (selectedDateText != null) {
            selectedDateText.setText(
                    "Delivery date: " + getDateString()
            );
        }
    }

    void chooseDate() {
        new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    selectedDate.set(year, month, day);
                    updateDateText();

                    if (auth.getCurrentUser() != null) {
                        listenForOnlineOrders();
                    }
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    void saveManualOrder() {

        String name = customer.getText().toString().trim();
        String mobile = phone.getText().toString().trim();
        String quantityText = litres.getText().toString().trim();

        if (name.isEmpty() || mobile.isEmpty() || quantityText.isEmpty()) {
            Toast.makeText(this,
                    "Please enter all customer details",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double quantity = Double.parseDouble(quantityText);

            if (quantity <= 0) {
                Toast.makeText(this, "Enter valid quantity",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String type = milkType.getSelectedItem().toString();

            int price = type.equals("Cow Milk")
                    ? cowPrice : buffaloPrice;

            double amount = quantity * price;

            String order = name + " | " + mobile
                    + " | " + type
                    + " | " + quantity + " L"
                    + " | ₹" + amount;

            manualOrders.add(order);

            preferences.edit()
                    .putString("manual_orders",
                            android.text.TextUtils.join("\n", manualOrders))
                    .apply();

            renderManualOrders();
            clearCustomerFields();

            Toast.makeText(this,
                    "Manual order saved",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Invalid quantity",
                    Toast.LENGTH_SHORT).show();
        }
    }

    void clearCustomerFields() {
        customer.setText("");
        phone.setText("");
        litres.setText("");
        total.setText("Total: ₹0");
    }

    void loadManualOrders() {
        String saved = preferences.getString("manual_orders", "");

        if (!saved.isEmpty()) {
            String[] items = saved.split("\n");
            for (String item : items) {
                manualOrders.add(item);
            }
        }
    }

    void renderManualOrders() {
        if (manualOrderList == null) return;

        manualOrderList.removeAllViews();

        for (String order : manualOrders) {
            TextView item = makeText(order, 14);
            manualOrderList.addView(item);
        }
    }

    void signInOwner() {

        String email = ownerEmail.getText().toString().trim();
        String password = ownerPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this,
                    "Enter owner email and password",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    Toast.makeText(this,
                            "Owner login successful",
                            Toast.LENGTH_SHORT).show();

                    listenForOnlineOrders();
                })
                .addOnFailureListener(error ->
                        Toast.makeText(this,
                                "Login failed: " + error.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    void signOutOwner() {

        if (auth.getCurrentUser() != null) {
            auth.signOut();
        }

        if (orderListener != null) {
            orderListener.remove();
            orderListener = null;
        }

        onlineOrderList.removeAllViews();
        onlineSummary.setText("Please login to view online orders.");

        Toast.makeText(this, "Logged out",
                Toast.LENGTH_SHORT).show();
    }

    void listenForOnlineOrders() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this,
                    "Please login as owner first",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (orderListener != null) {
            orderListener.remove();
        }

        onlineSummary.setText("Loading online orders...");

        orderListener = db.collection("orders")
                .whereEqualTo("deliveryDate", getDateString())
                .addSnapshotListener((snapshot, error) -> {

                    if (error != null) {
                        onlineSummary.setText(
                                "Unable to load orders: " + error.getMessage()
                        );
                        return;
                    }

                    if (snapshot == null) return;

                    onlineOrderList.removeAllViews();

                    int count = snapshot.size();
                    double cowCount = 0;
                    double buffaloCount = 0;

                    for (DocumentSnapshot doc : snapshot.getDocuments()) {

                        String name = doc.getString("customerName");
                        String mobile = doc.getString("phone");
                        String type = doc.getString("milkType");
                        String status = doc.getString("status");
                        String address = doc.getString("deliveryAddress");

                        if (name == null) name = "Customer";
                        if (mobile == null) mobile = "";
                        if (type == null) type = "";
                        if (status == null) status = "Pending";
                        if (address == null || address.trim().isEmpty()) {
                            address = "Address not provided";
                        }

                        Object quantityValue = doc.get("quantity");
                        Object amountValue = doc.get("total");
                        Object latitudeValue = doc.get("locationLatitude");
                        Object longitudeValue = doc.get("locationLongitude");

                        double quantity = quantityValue instanceof Number
                                ? ((Number) quantityValue).doubleValue() : 0;

                        double amount = amountValue instanceof Number
                                ? ((Number) amountValue).doubleValue() : 0;

                        Double latitude = latitudeValue instanceof Number
                                ? ((Number) latitudeValue).doubleValue() : null;

                        Double longitude = longitudeValue instanceof Number
                                ? ((Number) longitudeValue).doubleValue() : null;

                        if (type.equals("Cow") || type.equals("Cow Milk")) {
                            cowCount += quantity;
                        } else if (type.equals("Buffalo")
                                || type.equals("Buffalo Milk")) {
                            buffaloCount += quantity;
                        }

                        addOnlineOrder(
                                doc.getId(),
                                name,
                                mobile,
                                type,
                                quantity,
                                amount,
                                status,
                                address,
                                latitude,
                                longitude
                        );
                    }

                    onlineSummary.setText(
                            "Delivery date: " + getDateString()
                                    + "\nTotal orders: " + count
                                    + "\nCow milk: " + cowCount + " L"
                                    + "\nBuffalo milk: " + buffaloCount + " L"
                    );
                });
    }

    void addOnlineOrder(
            String id,
            String name,
            String mobile,
            String type,
            double quantity,
            double amount,
            String status,
            String address,
            Double latitude,
            Double longitude
    ) {

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(10, 10, 10, 10);

        TextView details = makeText(
                "Customer: " + name
                        + "\nPhone: " + mobile
                        + "\nMilk: " + type
                        + "\nQuantity: " + quantity + " L"
                        + "\nAmount: ₹" + amount
                        + "\nDelivery Address: " + address
                        + "\nStatus: " + status,
                15
        );

        card.addView(details);

        if (latitude != null && longitude != null) {

            TextView gps = makeText(
                    "GPS: " + latitude + ", " + longitude,
                    14
            );
            card.addView(gps);

            Button mapButton = makeButton("OPEN LOCATION IN GOOGLE MAPS");
            card.addView(mapButton);

            double lat = latitude;
            double lon = longitude;

            mapButton.setOnClickListener(v -> {
                String mapUrl = "https://www.google.com/maps/search/?api=1&query="
                        + lat + "," + lon;

                Intent intent = new Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(mapUrl)
                );

                try {
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this,
                            "Unable to open map",
                            Toast.LENGTH_SHORT).show();
                }
            });

        } else {
            card.addView(makeText("GPS location not shared.", 14));
        }

        if (!status.equalsIgnoreCase("Delivered")) {

            Button delivered = makeButton("MARK AS DELIVERED");
            card.addView(delivered);

            delivered.setOnClickListener(v ->
                    db.collection("orders")
                            .document(id)
                            .update("status", "Delivered")
                            .addOnSuccessListener(a ->
                                    Toast.makeText(this,
                                            "Order marked delivered",
                                            Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e ->
                                    Toast.makeText(this,
                                            "Update failed: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show())
            );
        }

        onlineOrderList.addView(card);

        View line = new View(this);
        line.setBackgroundColor(0xFFCCCCCC);
        line.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 2));
        onlineOrderList.addView(line);
    }

    @Override
    protected void onDestroy() {
        if (orderListener != null) {
            orderListener.remove();
        }
        super.onDestroy();
    }
}
