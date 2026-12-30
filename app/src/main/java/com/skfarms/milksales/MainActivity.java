
package com.skfarms.milksales;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import android.text.InputType;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.FieldValue;

public class MainActivity extends Activity {

    EditText customer, phone, litres;
    EditText ownerEmail, ownerPassword;
    Spinner milkType;
    TextView total, orders, onlineOrders;

    double rate = 100.0;
    JSONArray savedOrders;

    FirebaseAuth auth;
    FirebaseFirestore db;
    ListenerRegistration orderListener;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        savedOrders = loadOrders();

        buildScreen();
        renderOrders();

        if (auth.getCurrentUser() != null) {
            listenForOnlineOrders();
        }
    }

    int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density);
    }

    TextView label(String text, int size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(0xFF222222);
        return t;
    }

    void buildScreen() {

        ScrollView scroll = new ScrollView(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(20), dp(18), dp(24));
        page.setBackgroundColor(0xFFF6F8F3);

        scroll.addView(page);

        TextView title = label("SK FARMS", 27);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(0xFF236B3B);
        page.addView(title);

        TextView subtitle = label("DAILY MILK ORDERS", 14);
        subtitle.setGravity(Gravity.CENTER);
        page.addView(subtitle);

        TextView prices = label(
            "Buffalo milk ₹100/L  •  Cow milk ₹70/L", 15
        );
        prices.setGravity(Gravity.CENTER);
        prices.setPadding(0, dp(12), 0, dp(18));
        page.addView(prices);

        page.addView(label("Customer name", 16));
        customer = input("Enter customer name", false);
        page.addView(customer);

        page.addView(label("Phone number", 16));
        phone = input("Enter phone number", true);
        page.addView(phone);

        page.addView(label("Milk type", 16));

        milkType = new Spinner(this);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            new String[]{
                "Buffalo milk - ₹100/L",
                "Cow milk - ₹70/L"
            }
        );

        milkType.setAdapter(adapter);

        milkType.setOnItemSelectedListener(
            new android.widget.AdapterView.OnItemSelectedListener() {

                public void onNothingSelected(
                    android.widget.AdapterView<?> p
                ) {}

                public void onItemSelected(
                    android.widget.AdapterView<?> p,
                    View v, int pos, long id
                ) {
                    rate = pos == 0 ? 100.0 : 70.0;
                    updateTotal();
                }
            }
        );

        page.addView(milkType);

        page.addView(label("Quantity (litres)", 16));

        litres = input("Enter litres", true);
        litres.setInputType(
            InputType.TYPE_CLASS_NUMBER |
            InputType.TYPE_NUMBER_FLAG_DECIMAL
        );

        page.addView(litres);

        litres.addTextChangedListener(
            new android.text.TextWatcher() {
                public void beforeTextChanged(
                    CharSequence s, int st, int c, int a
                ) {}

                public void onTextChanged(
                    CharSequence s, int st, int before, int count
                ) {
                    updateTotal();
                }

                public void afterTextChanged(
                    android.text.Editable e
                ) {}
            }
        );

        total = label("Total: ₹0.00", 20);
        total.setTypeface(null, Typeface.BOLD);
        total.setTextColor(0xFF236B3B);
        total.setPadding(0, dp(12), 0, dp(12));
        page.addView(total);

        Button add = new Button(this);
        add.setText("SAVE MILK ORDER");
        page.addView(add);
        add.setOnClickListener(v -> saveOrder());

        TextView contact = label(
            "Contact: +91 8125328916", 15
        );
        contact.setGravity(Gravity.CENTER);
        contact.setPadding(0, dp(14), 0, dp(14));
        page.addView(contact);

        TextView heading = label("Saved orders", 20);
        heading.setTypeface(null, Typeface.BOLD);
        page.addView(heading);

        orders = label("", 14);
        page.addView(orders);

        Button clear = new Button(this);
        clear.setText("CLEAR ALL LOCAL ORDERS");
        page.addView(clear);

        clear.setOnClickListener(v ->
            new android.app.AlertDialog.Builder(this)
                .setMessage("Delete all orders saved on this phone?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    savedOrders = new JSONArray();
                    persist();
                    renderOrders();
                })
                .show()
        );

        // OWNER LOGIN

        TextView ownerHeading = label(
            "OWNER LOGIN - ONLINE ORDERS", 20
        );
        ownerHeading.setTypeface(null, Typeface.BOLD);
        ownerHeading.setPadding(0, dp(22), 0, dp(10));
        page.addView(ownerHeading);

        ownerEmail = input("Firebase owner email", false);
        ownerEmail.setInputType(
            InputType.TYPE_CLASS_TEXT |
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );
        page.addView(ownerEmail);

        ownerPassword = input("Firebase owner password", false);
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
        onlineHeading.setPadding(0, dp(15), 0, dp(8));
        page.addView(onlineHeading);

        onlineOrders = label(
            "Please sign in to view online orders.", 14
        );
        page.addView(onlineOrders);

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

        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-1, dp(52));

        lp.bottomMargin = dp(8);
        e.setLayoutParams(lp);

        return e;
    }

    void updateTotal() {

        double q = 0;

        try {
            q = Double.parseDouble(
                litres.getText().toString()
            );
        } catch (Exception ignored) {}

        total.setText(
            String.format(
                Locale.getDefault(),
                "Total: ₹%.2f",
                q * rate
            )
        );
    }

    void saveOrder() {

        String name = customer.getText().toString().trim();
        String qtyText = litres.getText().toString().trim();
        String phoneNumber = phone.getText().toString().trim();

        if (name.isEmpty() || qtyText.isEmpty()) {
            Toast.makeText(
                this,
                "Enter customer name and quantity",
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

            // Send the manual order to Firebase

            Map<String, Object> cloudOrder = new HashMap<>();

            cloudOrder.put("customerName", name);
            cloudOrder.put("phone", phoneNumber);
            cloudOrder.put("milkType", milk);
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
