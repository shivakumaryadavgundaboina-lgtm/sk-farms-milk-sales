
package com.skfarms.milksales;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;

public class MainActivity extends Activity {

    EditText customer, phone, litres;
    EditText ownerEmail, ownerPassword;
    Spinner milkType, deliveryType;

    TextView total, orders, onlineSummary, dateLabel;
    LinearLayout onlineOrderList;

    double rate = 100.0;

    JSONArray savedOrders;

    FirebaseAuth auth;
    FirebaseFirestore db;
    ListenerRegistration orderListener;

    Calendar selectedDate = Calendar.getInstance();

    SharedPreferences preferences;

    int dp(float value) {
        return (int) (value *
            getResources().getDisplayMetrics().density);
    }

    String dateString() {
        return new SimpleDateFormat(
            "yyyy-MM-dd", Locale.getDefault()
        ).format(selectedDate.getTime());
    }

    String displayDate() {
        return new SimpleDateFormat(
            "dd-MM-yyyy", Locale.getDefault()
        ).format(selectedDate.getTime());
    }

    TextView label(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(0xFF222222);
        return t;
    }

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        preferences = getSharedPreferences(
            "SK_FARMS_ORDERS", MODE_PRIVATE
        );

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        loadOrders();

        buildScreen();
        renderOrders();

        if (auth.getCurrentUser() != null) {
            listenForOnlineOrders();
        }
    }

    void buildScreen() {

        ScrollView scroll = new ScrollView(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(20), dp(18), dp(25));
        page.setBackgroundColor(0xFFF6F8F3);

        scroll.addView(page);

        TextView title = label("SK FARMS", 29);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(0xFF236B3B);
        page.addView(title);

        TextView subtitle = label(
            "SRI KRISHNA DAIRY FARMS", 15
        );
        subtitle.setGravity(Gravity.CENTER);
        page.addView(subtitle);

        TextView prices = label(
            "BUFFALO MILK ₹100/L\nCOW MILK ₹70/L", 17
        );
        prices.setGravity(Gravity.CENTER);
        prices.setTypeface(null, Typeface.BOLD);
        prices.setPadding(0, dp(15), 0, dp(20));
        page.addView(prices);

        page.addView(label("Customer name", 16));

        customer = input(
            "Enter customer name", false
        );
        page.addView(customer);

        page.addView(label("Phone number", 16));

        phone = input(
            "Enter phone number", true
        );
        phone.setInputType(InputType.TYPE_CLASS_PHONE);
        page.addView(phone);

        page.addView(label("Milk type", 16));

        milkType = new Spinner(this);

        ArrayAdapter<String> milkAdapter =
            new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[] {
                    "Buffalo milk - ₹100/L",
                    "Cow milk - ₹70/L"
                }
            );

        milkType.setAdapter(milkAdapter);

        milkType.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener() {

                @Override
                public void onNothingSelected(
                    android.widget.AdapterView<?> parent
                ) {}

                @Override
                public void onItemSelected(
                    android.widget.AdapterView<?> parent,
                    View view, int position, long id
                ) {
                    rate = position == 0 ? 100.0 : 70.0;
                    updateTotal();
                }
            }
        );

        page.addView(milkType);

        page.addView(label("Quantity in litres", 16));

        litres = input("Enter quantity", true);

        litres.setInputType(
            InputType.TYPE_CLASS_NUMBER |
            InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        page.addView(litres);

        litres.addTextChangedListener(
            new android.text.TextWatcher() {

                @Override
                public void beforeTextChanged(
                    CharSequence s, int start,
                    int count, int after
                ) {}

                @Override
                public void onTextChanged(
                    CharSequence s, int start,
                    int before, int count
                ) {
                    updateTotal();
                }

                @Override
                public void afterTextChanged(
                    android.text.Editable e
                ) {}
            }
        );

        page.addView(label("Delivery type", 16));

        deliveryType = new Spinner(this);

        ArrayAdapter<String> deliveryAdapter =
            new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[] {
                    "Daily delivery",
                    "Specific date"
                }
            );

        deliveryType.setAdapter(deliveryAdapter);

        page.addView(deliveryType);

        Button chooseDeliveryDate = new Button(this);
        chooseDeliveryDate.setText("SELECT DELIVERY DATE");
        page.addView(chooseDeliveryDate);

        dateLabel = label(
            "Selected date: " + displayDate(), 15
        );
        page.addView(dateLabel);

        chooseDeliveryDate.setOnClickListener(v -> {
            DatePickerDialog picker =
                new DatePickerDialog(
                    this,
                    (view, year, month, day) -> {
                        selectedDate.set(
                            year, month, day, 0, 0, 0
                        );
                        dateLabel.setText(
                            "Selected date: " + displayDate()
                        );
                    },
                    selectedDate.get(Calendar.YEAR),
                    selectedDate.get(Calendar.MONTH),
                    selectedDate.get(Calendar.DAY_OF_MONTH)
                );

            picker.getDatePicker().setMinDate(
                System.currentTimeMillis() - 1000
            );

            picker.show();
        });

        total = label("TOTAL: ₹0.00", 22);
        total.setTypeface(null, Typeface.BOLD);
        total.setTextColor(0xFF236B3B);
        total.setPadding(0, dp(15), 0, dp(15));
        page.addView(total);

        Button save = new Button(this);
        save.setText("SAVE MILK ORDER");
        page.addView(save);
        save.setOnClickListener(v -> saveOrder());

        TextView contact = label(
            "Contact: +91 8125328916", 15
        );
        contact.setGravity(Gravity.CENTER);
        contact.setPadding(0, dp(15), 0, dp(20));
        page.addView(contact);

        TextView localHeading = label(
            "MANUAL / SAVED ORDERS", 20
        );
        localHeading.setTypeface(null, Typeface.BOLD);
        page.addView(localHeading);

        orders = label("", 14);
        page.addView(orders);

        Button clear = new Button(this);
        clear.setText("CLEAR ALL LOCAL ORDERS");
        page.addView(clear);

        clear.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Clear local orders")
                .setMessage(
                    "Delete all orders saved on this phone?"
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    savedOrders = new JSONArray();
                    persist();
                    renderOrders();
                })
                .show();
        });

        TextView ownerHeading = label(
            "OWNER LOGIN - ONLINE ORDERS", 20
        );
        ownerHeading.setTypeface(null, Typeface.BOLD);
        ownerHeading.setPadding(0, dp(25), 0, dp(12));
        page.addView(ownerHeading);

        ownerEmail = input(
            "Owner email address", false
        );

        ownerEmail.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        page.addView(ownerEmail);

        ownerPassword = input(
            "Owner password", false
        );

        ownerPassword.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        page.addView(ownerPassword);

        Button login = new Button(this);
        login.setText("OWNER SIGN IN");
        page.addView(login);
        login.setOnClickListener(v -> loginOwner());

        Button logout = new Button(this);
        logout.setText("OWNER SIGN OUT");
        page.addView(logout);
        logout.setOnClickListener(v -> signOutOwner());

        TextView onlineHeading = label(
            "ONLINE CUSTOMER ORDERS", 20
        );
        onlineHeading.setTypeface(null, Typeface.BOLD);
        onlineHeading.setPadding(0, dp(22), 0, dp(10));
        page.addView(onlineHeading);

        Button refresh = new Button(this);
        refresh.setText("REFRESH ONLINE ORDERS");
        page.addView(refresh);

        refresh.setOnClickListener(v -> {
            if (auth.getCurrentUser() != null) {
                listenForOnlineOrders();
            } else {
                message("Please sign in as owner first");
            }
        });

        onlineSummary = label(
            "Please sign in to view online orders.", 16
        );
        onlineSummary.setTypeface(null, Typeface.BOLD);
        onlineSummary.setPadding(0, dp(12), 0, dp(12));
        page.addView(onlineSummary);

        onlineOrderList = new LinearLayout(this);
        onlineOrderList.setOrientation(
            LinearLayout.VERTICAL
        );

        page.addView(onlineOrderList);

        setContentView(scroll);
    }

    EditText input(String hint, boolean numeric) {

        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setTextSize(16);
        e.setPadding(dp(10), dp(6), dp(10), dp(6));

        if (numeric) {
            e.setInputType(InputType.TYPE_CLASS_PHONE);
        }

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                -1, dp(52)
            );

        params.bottomMargin = dp(8);
        e.setLayoutParams(params);

        return e;
    }

    void message(String text) {
        Toast.makeText(
            this, text, Toast.LENGTH_LONG
        ).show();
    }

    void updateTotal() {

        double quantity = 0;

        try {
            quantity = Double.parseDouble(
                litres.getText().toString()
            );
        } catch (Exception ignored) {}

        total.setText(
            String.format(
                Locale.getDefault(),
                "TOTAL: ₹%.2f",
                quantity * rate
            )
        );
    }

    void loadOrders() {

        try {
            String data = preferences.getString(
                "orders", "[]"
            );

            savedOrders = new JSONArray(data);

        } catch (Exception e) {
            savedOrders = new JSONArray();
        }
    }

    void persist() {
        preferences.edit()
            .putString("orders", savedOrders.toString())
            .apply();
    }

    void saveOrder() {

        String name = customer.getText()
            .toString().trim();

        String phoneNumber = phone.getText()
            .toString().trim();

        String quantityText = litres.getText()
            .toString().trim();

        if (name.isEmpty() || quantityText.isEmpty()) {
            message("Enter customer name and quantity");
            return;
        }

        double quantity;

        try {
            quantity = Double.parseDouble(quantityText);
        } catch (Exception e) {
            message("Enter a valid quantity");
            return;
        }

        if (quantity <= 0 || quantity > 100) {
            message(
                "Quantity must be between 0 and 100 litres"
            );
            return;
        }

        String milk = milkType.getSelectedItemPosition() == 0
            ? "Buffalo" : "Cow";

        double amount = quantity * rate;

        String delivery = deliveryType
            .getSelectedItemPosition() == 0
            ? "Daily" : "Specific Date";

        String deliveryDate = delivery.equals("Daily")
            ? "" : dateString();

        String currentDate = new SimpleDateFormat(
            "dd-MM-yyyy HH:mm", Locale.getDefault()
        ).format(new Date());

        try {

            JSONObject local = new JSONObject();

            local.put("name", name);
            local.put("phone", phoneNumber);
            local.put("milk", milk);
            local.put("qty", quantity);
            local.put("rate", rate);
            local.put("amount", amount);
            local.put("deliveryType", delivery);
            local.put("deliveryDate", deliveryDate);
            local.put("date", currentDate);

            savedOrders.put(local);
            persist();
            renderOrders();

            Map<String, Object> cloudOrder =
                new HashMap<>();

            cloudOrder.put("customerName", name);
            cloudOrder.put("phone", phoneNumber);
            cloudOrder.put("milkType", milk);
            cloudOrder.put("quantity", quantity);
            cloudOrder.put("rate", rate);
            cloudOrder.put("total", amount);
            cloudOrder.put("deliveryType", delivery);
            cloudOrder.put("deliveryDate", deliveryDate);
            cloudOrder.put(
                "createdAt",
                FieldValue.serverTimestamp()
            );
            cloudOrder.put("status", "Pending");

            db.collection("orders")
                .add(cloudOrder)
                .addOnSuccessListener(document -> {
                    message(
                        "Order saved and sent to Firebase!"
                    );
                    if (auth.getCurrentUser() != null) {
                        listenForOnlineOrders();
                    }
                })
                .addOnFailureListener(error -> {
                    message(
                        "Saved locally. Firebase error: " +
                        error.getMessage()
                    );
                });

            customer.setText("");
            phone.setText("");
            litres.setText("");

        } catch (Exception e) {
            message("Unable to save order: " + e.getMessage());
        }
    }

    void renderOrders() {

        if (orders == null) return;

        StringBuilder output = new StringBuilder();

        output.append(
            "Total local orders: "
        ).append(savedOrders.length()).append("\n\n");

        for (int i = savedOrders.length() - 1;
             i >= 0; i--) {

            try {
                JSONObject item = savedOrders.getJSONObject(i);

                output.append("Order ")
                    .append(i + 1).append("\n");

                output.append("Customer: ")
                    .append(item.optString("name"))
                    .append("\n");

                output.append("Phone: ")
                    .append(item.optString("phone"))
                    .append("\n");

                output.append("Milk: ")
                    .append(item.optString("milk"))
                    .append("\n");

                output.append("Quantity: ")
                    .append(item.optDouble("qty"))
                    .append(" L\n");

                output.append("Amount: ₹")
                    .append(item.optDouble("amount"))
                    .append("\n");

                output.append("Date: ")
                    .append(item.optString("date"))
                    .append("\n\n");

            } catch (Exception ignored) {}
        }

        orders.setText(output.toString());
    }

    void loginOwner() {

        String email = ownerEmail.getText()
            .toString().trim();

        String password = ownerPassword.getText()
            .toString();

        if (email.isEmpty() || password.isEmpty()) {
            message("Enter owner email and password");
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener(result -> {

                message("Owner login successful");

                ownerPassword.setText("");

                listenForOnlineOrders();
            })
            .addOnFailureListener(error -> {
                message(
                    "Login failed: " + error.getMessage()
                );
            });
    }

    void signOutOwner() {

        auth.signOut();

        if (orderListener != null) {
            orderListener.remove();
            orderListener = null;
        }

        if (onlineSummary != null) {
            onlineSummary.setText(
                "Please sign in to view online orders."
            );
        }

        if (onlineOrderList != null) {
            onlineOrderList.removeAllViews();
        }

        message("Owner signed out");
    }

    double numberValue(
        DocumentSnapshot doc, String field
    ) {
        Object value = doc.get(field);

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        return 0;
    }

    boolean isForSelectedDate(DocumentSnapshot doc) {

        String type = doc.getString("deliveryType");

        if (type == null || type.equals("Daily")) {
            return true;
        }

        if (type.equals("Specific Date")) {
            String date = doc.getString("deliveryDate");
            return dateString().equals(date);
        }

        return false;
    }

    void listenForOnlineOrders() {

        if (auth.getCurrentUser() == null) {
            message("Owner login required");
            return;
        }

        if (orderListener != null) {
            orderListener.remove();
        }

        onlineSummary.setText("Loading online orders...");
        onlineOrderList.removeAllViews();

        orderListener = db.collection("orders")
            .addSnapshotListener((snapshot, error) -> {

                if (error != null) {
                    onlineSummary.setText(
                        "Order loading failed: " +
                        error.getMessage()
                    );
                    return;
                }

                if (snapshot == null) return;

                onlineOrderList.removeAllViews();

                double cow = 0;
                double buffalo = 0;
                double sales = 0;
                int count = 0;

                for (DocumentSnapshot doc :
                     snapshot.getDocuments()) {

                    if (!isForSelectedDate(doc)) {
                        continue;
         ext.isEmpty()) {
            Toast.makeText(
                this, "Enter customer name and quantity",
                Toast.LENGTH_SHORT
            ).show();
            return;
        }

        double qty;

        try {
            qty = Double.parseDouble(qtyText);
        } catch (Exception e) {
            qty = 0;
        }

        if (qty <= 0 || qty > 100) {
            Toast.makeText(
                this,
                "Enter quantity between 0 and 100 litres",
                Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String milk = milkType.getSelectedItemPosition() == 0
            ? "Buffalo" : "Cow";

        double amount = qty * rate;

        try {

            JSONObject o = new JSONObject();

            o.put("name", name);
            o.put("phone", phoneNumber);
            o.put("milk", milk);
            o.put("qty", qty);
            o.put("rate", rate);
            o.put("amount", amount);

            o.put(
                "date",
                new SimpleDateFormat(
                    "dd-MM-yyyy HH:mm",
                    Locale.getDefault()
                ).format(new Date())
            );

            savedOrders.put(o);
            persist();
            renderOrders();

            Map<String, Object> cloudOrder = new HashMap<>();

            cloudOrder.put("customerName", name);
            cloudOrder.put("phone", phoneNumber);
            cloudOrder.put("milkType", milk);
            cloudOrder.put("quantity", qty);
            cloudOrder.put("total", amount);
            cloudOrder.put("deliveryType", "Daily");
            cloudOrder.put("createdAt", FieldValue.serverTimestamp());
            cloudOrder.put("status", "Pending");

            db.collection("orders")
                .add(cloudOrder)
                .addOnSuccessListener(document -> {
                    Toast.makeText(
                        this,
                        "Order saved and synced to Firebase",
                        Toast.LENGTH_LONG
                    ).show();
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(
                        this,
                        "Saved on phone, but Firebase sync failed: "
                            + error.getMessage(),
                        Toast.LENGTH_LONG
                    ).show();
                });

            customer.setText("");
            phone.setText("");
            litres.setText("");

        } catch (Exception e) {

            Toast.makeText(
                this, "Could not save order",
                Toast.LENGTH_SHORT
            ).show();
        }
    }

    void loginOwner() {

        String email = ownerEmail.getText().toString().trim();
        String password = ownerPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(
                this, "Enter owner email and password",
                Toast.LENGTH_SHORT
            ).show();
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener(result -> {
                Toast.makeText(
                    this, "Owner login successful",
                    Toast.LENGTH_SHORT
                ).show();

                ownerPassword.setText("");
                listenForOnlineOrders();
            })
            .addOnFailureListener(error -> {
                Toast.makeText(
                    this,
                    "Login failed: " + error.getMessage(),
                    Toast.LENGTH_LONG
                ).show();
            });
    }

    void signOutOwner() {

        auth.signOut();

        if (orderListener != null) {
            orderListener.remove();
            orderListener = null;
        }

        onlineSummary.setText(
            "Please sign in to view online orders."
        );
        onlineOrderList.removeAllViews();

        Toast.makeText(
            this, "Owner signed out",
            Toast.LENGTH_SHORT
        ).show();
    }

    double numberValue(DocumentSnapshot doc, String field) {
        Object value = doc.get(field);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        return 0;
    }

    boolean isForSelectedDate(DocumentSnapshot doc) {

        String type = doc.getString("deliveryType");

        // Old orders without deliveryType are treated as Daily.
        if (type == null || type.equals("Daily")) {
            return true;
        }

        if (type.equals("Specific Date")) {
            String deliveryDate = doc.getString("deliveryDate");
            return dateString().equals(deliveryDate);
        }

        return false;
    }

    void listenForOnlineOrders() {

        if (auth.getCurrentUser() == null) return;

        if (orderListener != null) {
            orderListener.remove();
        }

        onlineSummary.setText("Loading orders...");
        onlineOrderList.removeAllViews();

        orderListener = db.collection("orders")
            .addSnapshotListener((snapshot, error) -> {

                if (error != null) {
                    onlineSummary.setText(
                        "Could not load orders: " + error.getMessage()
                    );
                    return;
                }

                if (snapshot == null) return;

                onlineOrderList.removeAllViews();

                double cowLitres = 0;
                double buffaloLitres = 0;
                double sales = 0;
                int count = 0;

                for (DocumentSnapshot doc : snapshot.getDocuments()) {

                    if (!isForSelectedDate(doc)) continue;

                    count++;

                    String name = doc.getString("customerName");
                    String phoneNumber = doc.getString("phone");
                    String milk = doc.getString("milkType");
                    String status = doc.getString("status");
                    String type = doc.getString("deliveryType");
                    String deliveryDate = doc.getString("deliveryDate");

                    if (name == null) name = "";
                    if (phoneNumber == null) phoneNumber = "";
                    if (milk == null) milk = "";
                    if (status == null) status = "Pending";
                    if (type == null) type = "Daily";

                    double qty = numberValue(doc, "quantity");
                    double amount = numberValue(doc, "total");

                    if (milk.equals("Cow")) {
                        cowLitres += qty;
                    } else if (milk.equals("Buffalo")) {
                        buffaloLitres += qty;
                    }

                    sales += amount;

                    LinearLayout card = new LinearLayout(this);
                    card.setOrientation(LinearLayout.VERTICAL);
                    card.setPadding(dp(12), dp(10), dp(12), dp(10));
                    card.setBackgroundColor(0xFFE7EFE4);

                    LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(-1, -2);
                    cardParams.bottomMargin = dp(12);
                    card.setLayoutParams(cardParams);

                    String deliveryText = type.equals("Specific Date")
                        ? "Specific Date: " + deliveryDate
                        : "Daily delivery";

                    TextView details = label(
                        "Customer: " + name +
                        "\nPhone: " + phoneNumber +
                        "\nMilk: " + milk +
                        "\nQuantity: " + qty + " L" +
                        "\nTotal: ₹" + amount +
                        "\nDelivery: " + deliveryText +
                        "\nStatus: " + status,
                        15
                    );

                    card.addView(details);

                    if (!status.equalsIgnoreCase("Delivered")) {

                        Button delivered = new Button(this);
                        delivered.setText("MARK AS DELIVERED");
                        card.addView(delivered);

                        String orderId = doc.getId();

                        delivered.setOnClickListener(v -> {
                            delivered.setEnabled(false);

                            db.collection("orders")
                                .document(orderId)
                                .update("status", "Delivered")
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(
                                        this,
                                        "Order marked as delivered",
                                        Toast.LENGTH_SHORT
                                    ).show();
                                })
                                .addOnFailureListener(e -> {
                                    delivered.setEnabled(true);
                                    Toast.makeText(
                                        this,
                                        "Update failed: " + e.getMessage(),
                                        Toast.LENGTH_LONG
                                    ).show();
                                });
                        });

                    } else {

                        TextView done = label(
                            "✓ DELIVERED", 15
                        );
                        done.setTypeface(null, Typeface.BOLD);
                        done.setTextColor(0xFF236B3B);
                        card.addView(done);
                    }

                    onlineOrderList.addView(card);
                }

                onlineSummary.setText(
                    "DELIVERY DATE: " + displayDate() +
                    "\n\nOrders: " + count +
                    "\nCow milk required: " +
          put("milkType", milk);
            cloudOrder.put("quantity", qty);
            cloudOrder.put("total", amount);
            cloudOrder.put("createdAt", FieldValue.serverTimestamp());
            cloudOrder.put("status", "Pending");

            db.collection("orders")
                .add(cloudOrder)
                .addOnSuccessListener(document -> {
                    Toast.makeText(
                        this,
                        "Order saved and synced to Firebase",
                        Toast.LENGTH_LONG
                    ).show();
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(
                        this,
                        "Saved on phone, but Firebase sync failed: "
                            + error.getMessage(),
                        Toast.LENGTH_LONG
                    ).show();
                });

            customer.setText("");
            phone.setText("");
            litres.setText("");

        } catch (Exception e) {

            Toast.makeText(
                this,
                "Could not save order",
                Toast.LENGTH_SHORT
            ).show();
        }
    }

    void loginOwner() {

        String email = ownerEmail.getText().toString().trim();
        String password = ownerPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(
                this,
                "Enter owner email and password",
                Toast.LENGTH_SHORT
            ).show();
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener(result -> {
                Toast.makeText(
                    this,
                    "Owner login successful",
                    Toast.LENGTH_SHORT
                ).show();

                ownerPassword.setText("");
                listenForOnlineOrders();
            })
            .addOnFailureListener(error -> {
                Toast.makeText(
                    this,
                    "Login failed: " + error.getMessage(),
                    Toast.LENGTH_LONG
                ).show();
            });
    }

    void signOutOwner() {

        auth.signOut();

        if (orderListener != null) {
            orderListener.remove();
            orderListener = null;
        }

        onlineOrders.setText(
            "Please sign in to view online orders."
        );

        Toast.makeText(
            this,
            "Owner signed out",
            Toast.LENGTH_SHORT
        ).show();
    }

    void listenForOnlineOrders() {

        if (auth.getCurrentUser() == null) {
            return;
        }

        if (orderListener != null) {
            orderListener.remove();
        }

        onlineOrders.setText("Loading online orders...");

        orderListener = db.collection("orders")
            .addSnapshotListener((snapshot, error) -> {

                if (error != null) {
                    onlineOrders.setText(
                        "Could not load orders: " +
                        error.getMessage()
                    );
                    return;
                }

                if (snapshot == null || snapshot.isEmpty()) {
                    onlineOrders.setText(
                        "No online orders received yet."
                    );
                    return;
                }

                StringBuilder b = new StringBuilder();

                for (com.google.firebase.firestore.DocumentSnapshot doc
                        : snapshot.getDocuments()) {

                    b.append("Customer: ")
                        .append(doc.getString("customerName"))
                        .append("\n");

                    b.append("Phone: ")
                        .append(doc.getString("phone"))
                        .append("\n");

                    b.append("Milk: ")
                        .append(doc.getString("milkType"))
                        .append("\n");

                    b.append("Quantity: ")
                        .append(doc.get("quantity"))
                        .append(" L\n");

                    b.append("Total: ₹")
                        .append(doc.get("total"))
                        .append("\n");

                    b.append("Status: ")
                        .append(doc.getString("status"))
                        .append("\n");

                    b.append("----------------------\n");
                }

                onlineOrders.setText(b.toString());
            });
    }

    JSONArray loadOrders() {

        try {
            return new JSONArray(
                getSharedPreferences("orders", MODE_PRIVATE)
                    .getString("data", "[]")
            );
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    void persist() {

        getSharedPreferences("orders", MODE_PRIVATE)
            .edit()
            .putString("data", savedOrders.toString())
            .apply();
    }

    void renderOrders() {

        if (orders == null) return;

        StringBuilder b = new StringBuilder();
        double sum = 0;

        for (int i = savedOrders.length() - 1; i >= 0; i--) {

            JSONObject o = savedOrders.optJSONObject(i);

            if (o == null) continue;

            sum += o.optDouble("amount");

            b.append(o.optString("date"))
                .append("\n")
                .append(o.optString("name"))
                .append(" • ")
                .append(o.optString("milk"))
                .append(" • ")
                .append(o.optDouble("qty"))
                .append(" L • ₹")
                .append(
                    String.format(
                        Locale.getDefault(),
                        "%.2f",
                        o.optDouble("amount")
                    )
                )
                .append("\n\n");
        }

        if (savedOrders.length() == 0) {
            b.append("No orders saved yet.");
        } else {
            b.insert(
                0,
                "Orders total: ₹" +
                String.format(
                    Locale.getDefault(),
                    "%.2f",
                    sum
                ) +
                "\n\n"
            );
        }

        orders.setText(b.toString());
    }

    @Override
    protected void onDestroy() {

        if (orderListener != null) {
            orderListener.remove();
        }

        super.onDestroy();
    }
}
