
package com.skfarms.milksales;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
    TextView pendingOrdersText, totalOrdersText;

    LinearLayout onlineOrderList, manualOrderList;
    LinearLayout appRoot, screenContainer;

    View homeScreen, ordersScreen, deliveryScreen, settingsScreen;

    FirebaseAuth auth;
    FirebaseFirestore db;
    ListenerRegistration orderListener;

    Calendar selectedDate = Calendar.getInstance();
    ArrayList<String> manualOrders = new ArrayList<>();

    SharedPreferences preferences;

    int cowPrice = 70;
    int buffaloPrice = 100;

    int green = Color.rgb(24, 105, 65);
    int lightGreen = Color.rgb(232, 245, 236);
    int dark = Color.rgb(35, 45, 40);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        preferences = getSharedPreferences("SK_FARMS", MODE_PRIVATE);

        loadManualOrders();
        buildScreen();
        renderManualOrders();

        if (auth.getCurrentUser() != null) {
            listenForOnlineOrders();
        }

        updateDashboard(0, 0);
    }

    TextView makeText(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(dark);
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

    GradientDrawable roundedBackground(int color) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(22);
        return shape;
    }

    LinearLayout makeVerticalLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 12, 16, 12);
        return layout;
    }

    LinearLayout makeCard() {
        LinearLayout card = makeVerticalLayout();
        card.setBackground(roundedBackground(Color.WHITE));
        card.setElevation(5);
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(4, 8, 4, 8);
        card.setLayoutParams(params);
        return card;
    }

    ScrollView makeScroll(LinearLayout content) {
        ScrollView scroll = new ScrollView(this);
        scroll.addView(content);
        return scroll;
    }

    void buildScreen() {

        appRoot = new LinearLayout(this);
        appRoot.setOrientation(LinearLayout.VERTICAL);
        appRoot.setBackgroundColor(lightGreen);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(18, 16, 18, 16);
        header.setBackgroundColor(green);

        TextView heading = makeText("SK FARMS", 25);
        heading.setTextColor(Color.WHITE);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);

        TextView subtitle = makeText("MILK SALES MANAGEMENT", 13);
        subtitle.setTextColor(Color.WHITE);
        subtitle.setGravity(Gravity.CENTER);

        header.addView(heading);
        header.addView(subtitle);
        appRoot.addView(header);

        // Screen area
        screenContainer = new LinearLayout(this);
        screenContainer.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams screenParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);

        appRoot.addView(screenContainer, screenParams);

        homeScreen = createHomeScreen();
        ordersScreen = createOrdersScreen();
        deliveryScreen = createDeliveryScreen();
        settingsScreen = createSettingsScreen();

        screenContainer.addView(homeScreen);
        screenContainer.addView(ordersScreen);
        screenContainer.addView(deliveryScreen);
        screenContainer.addView(settingsScreen);

        // Bottom navigation
        LinearLayout navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setBackgroundColor(Color.WHITE);
        navigation.setElevation(8);

        Button home = makeButton("🏠 HOME");
Button orders = makeButton("📋 ORDERS");
Button delivery = makeButton("🚚 DELIVERY");
Button settings = makeButton("⚙ SETTINGS");

home.setTextColor(Color.WHITE);
orders.setTextColor(Color.WHITE);
delivery.setTextColor(Color.WHITE);
settings.setTextColor(Color.WHITE);

home.setTextSize(10);
orders.setTextSize(10);
delivery.setTextSize(10);
settings.setTextSize(10);

home.setBackgroundColor(green);
orders.setBackgroundColor(green);
delivery.setBackgroundColor(green);
settings.setBackgroundColor(green);

        int navHeight = (int) (60 * getResources().getDisplayMetrics().density);

navigation.addView(home, new LinearLayout.LayoutParams(0, navHeight, 1));
navigation.addView(orders, new LinearLayout.LayoutParams(0, navHeight, 1));
navigation.addView(delivery, new LinearLayout.LayoutParams(0, navHeight, 1));
navigation.addView(settings, new LinearLayout.LayoutParams(0, navHeight, 1));

appRoot.addView(navigation,
        new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                navHeight));

        home.setOnClickListener(v -> showScreen(homeScreen));
        orders.setOnClickListener(v -> showScreen(ordersScreen));
        delivery.setOnClickListener(v -> showScreen(deliveryScreen));
        settings.setOnClickListener(v -> showScreen(settingsScreen));

        showScreen(homeScreen);
        setContentView(appRoot);
    }

    void showScreen(View selected) {
        homeScreen.setVisibility(selected == homeScreen
                ? View.VISIBLE : View.GONE);
        ordersScreen.setVisibility(selected == ordersScreen
                ? View.VISIBLE : View.GONE);
        deliveryScreen.setVisibility(selected == deliveryScreen
                ? View.VISIBLE : View.GONE);
        settingsScreen.setVisibility(selected == settingsScreen
                ? View.VISIBLE : View.GONE);
    }

    View createHomeScreen() {

        LinearLayout content = makeVerticalLayout();

        TextView welcome = makeText("Welcome to SK Farms", 22);
        welcome.setTypeface(null, Typeface.BOLD);
        content.addView(welcome);

        TextView description =
                makeText("Your daily milk sales dashboard", 15);
        content.addView(description);

        // Pending orders card
        LinearLayout pendingCard = makeCard();

        TextView pendingTitle = makeText("PENDING ORDERS", 16);
        pendingTitle.setTextColor(green);
        pendingTitle.setTypeface(null, Typeface.BOLD);

        pendingOrdersText = makeText("0", 32);
        pendingOrdersText.setTypeface(null, Typeface.BOLD);
        pendingOrdersText.setTextColor(green);

        pendingCard.addView(pendingTitle);
        pendingCard.addView(pendingOrdersText);
        content.addView(pendingCard);

        // Total orders card
        LinearLayout totalCard = makeCard();

        TextView totalTitle = makeText("TOTAL ORDERS", 16);
        totalTitle.setTextColor(green);
        totalTitle.setTypeface(null, Typeface.BOLD);

        totalOrdersText = makeText("0", 32);
        totalOrdersText.setTypeface(null, Typeface.BOLD);
        totalOrdersText.setTextColor(green);

        totalCard.addView(totalTitle);
        totalCard.addView(totalOrdersText);
        content.addView(totalCard);

        TextView prices = makeText(
                "Milk Prices\nCow Milk: ₹70 / litre\nBuffalo Milk: ₹100 / litre",
                17);
        prices.setGravity(Gravity.CENTER);
        content.addView(prices);

        return makeScroll(content);
    }

    void updateDashboard(int pending, int onlineTotal) {

        if (pendingOrdersText != null) {
            pendingOrdersText.setText(String.valueOf(pending));
        }

        if (totalOrdersText != null) {
            totalOrdersText.setText(
                    String.valueOf(onlineTotal + manualOrders.size()));
        }
    }

    View createOrdersScreen() {

        LinearLayout content = makeVerticalLayout();

        TextView title = makeText("CUSTOMER ORDERS", 22);
        title.setTypeface(null, Typeface.BOLD);
        content.addView(title);

        LinearLayout entryCard = makeCard();

        entryCard.addView(makeText("NEW MANUAL ORDER", 18));

        customer = makeInput("Customer name");
        entryCard.addView(customer);

        phone = makeInput("Mobile number");
        phone.setInputType(3);
        entryCard.addView(phone);

        milkType = new Spinner(this);

        String[] types = {"Cow Milk", "Buffalo Milk"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                types
        );

        milkType.setAdapter(adapter);
        entryCard.addView(milkType);

        litres = makeInput("Quantity in litres");
        litres.setInputType(8194);
        entryCard.addView(litres);

        total = makeText("Total: ₹0", 20);
        total.setTypeface(null, Typeface.BOLD);
        entryCard.addView(total);

        Button calculate = makeButton("CALCULATE TOTAL");
        entryCard.addView(calculate);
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
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                });

        Button manualSave = makeButton("SAVE MANUAL ORDER");
        entryCard.addView(manualSave);
        manualSave.setOnClickListener(v -> saveManualOrder());

        content.addView(entryCard);

        LinearLayout manualCard = makeCard();

        manualCard.addView(makeText("MANUAL ORDERS", 19));

        manualOrderList = new LinearLayout(this);
        manualOrderList.setOrientation(LinearLayout.VERTICAL);

        manualCard.addView(manualOrderList);
        content.addView(manualCard);

        return makeScroll(content);
    }

    View createDeliveryScreen() {

        LinearLayout content = makeVerticalLayout();

        TextView title = makeText("DELIVERY MANAGEMENT", 22);
        title.setTypeface(null, Typeface.BOLD);
        content.addView(title);

        LinearLayout dateCard = makeCard();

        dateCard.addView(makeText("SELECT DELIVERY DATE", 18));

        Button dateButton = makeButton("SELECT DATE");
        dateCard.addView(dateButton);
        dateButton.setOnClickListener(v -> chooseDate());

        selectedDateText = makeText("", 16);
        dateCard.addView(selectedDateText);
        updateDateText();

        onlineSummary = makeText(
                "Please login to view online orders.", 16);
        dateCard.addView(onlineSummary);

        content.addView(dateCard);

        LinearLayout ordersCard = makeCard();

        ordersCard.addView(makeText("ONLINE CUSTOMER ORDERS", 19));

        onlineOrderList = new LinearLayout(this);
        onlineOrderList.setOrientation(LinearLayout.VERTICAL);

        ordersCard.addView(onlineOrderList);
        content.addView(ordersCard);

        return makeScroll(content);
    }

    View createSettingsScreen() {

        LinearLayout content = makeVerticalLayout();

        TextView title = makeText("SETTINGS", 22);
        title.setTypeface(null, Typeface.BOLD);
        content.addView(title);

        LinearLayout loginCard = makeCard();

        loginCard.addView(makeText("OWNER LOGIN", 19));

        ownerEmail = makeInput("Owner email");
        ownerEmail.setInputType(33);
        loginCard.addView(ownerEmail);

        ownerPassword = makeInput("Owner password");
        ownerPassword.setInputType(129);
        loginCard.addView(ownerPassword);

        Button login = makeButton("OWNER LOGIN");
        loginCard.addView(login);
        login.setOnClickListener(v -> signInOwner());

        Button logout = makeButton("LOGOUT");
        loginCard.addView(logout);
        logout.setOnClickListener(v -> signOutOwner());

        content.addView(loginCard);

        return makeScroll(content);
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

            if (quantity <= 0) {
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

        if (name.isEmpty() || mobile.isEmpty()
                || quantityText.isEmpty()) {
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
            updateDashboard(0, 0);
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

        if (onlineOrderList != null) {
            onlineOrderList.removeAllViews();
        }

        if (onlineSummary != null) {
            onlineSummary.setText(
                    "Please login to view online orders.");
        }

        updateDashboard(0, 0);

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
                                "Unable to load orders: "
                                        + error.getMessage());
                        return;
                    }

                    if (snapshot == null) return;

                    onlineOrderList.removeAllViews();

                    int count = snapshot.size();
                    int pending = 0;

                    double cowCount = 0;
                    double buffaloCount = 0;

                    for (DocumentSnapshot doc :
                            snapshot.getDocuments()) {

                        String name = doc.getString("customerName");
                        String mobile = doc.getString("phone");
                        String type = doc.getString("milkType");
                        String status = doc.getString("status");
                        String address =
                                doc.getString("deliveryAddress");

                        if (name == null) name = "Customer";
                        if (mobile == null) mobile = "";
                        if (type == null) type = "";
                        if (status == null) status = "Pending";

                        if (address == null
                                || address.trim().isEmpty()) {
                            address = "Address not provided";
                        }

                        if (!status.equalsIgnoreCase("Delivered")) {
                            pending++;
                        }

                        Object quantityValue = doc.get("quantity");
                        Object amountValue = doc.get("total");
                        Object latitudeValue =
                                doc.get("locationLatitude");
                        Object longitudeValue =
                                doc.get("locationLongitude");

                        double quantity =
                                quantityValue instanceof Number
                                ? ((Number) quantityValue).doubleValue()
                                : 0;

                        double amount =
                                amountValue instanceof Number
                                ? ((Number) amountValue).doubleValue()
                                : 0;

                        Double latitude =
                                latitudeValue instanceof Number
                                ? ((Number) latitudeValue).doubleValue()
                                : null;

                        Double longitude =
                                longitudeValue instanceof Number
                                ? ((Number) longitudeValue).doubleValue()
                                : null;

                        if (type.equals("Cow")
                                || type.equals("Cow Milk")) {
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
                                    + "\nPending orders: " + pending
                                    + "\nCow milk: " + cowCount + " L"
                                    + "\nBuffalo milk: " + buffaloCount + " L"
                    );

                    updateDashboard(pending, count);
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

        LinearLayout card = makeCard();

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

            Button mapButton =
                    makeButton("OPEN LOCATION IN GOOGLE MAPS");

            card.addView(mapButton);

            double lat = latitude;
            double lon = longitude;

            mapButton.setOnClickListener(v -> {

                String mapUrl =
                        "https://www.google.com/maps/search/?api=1&query="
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
            card.addView(makeText(
                    "GPS location not shared.", 14));
        }

        if (!status.equalsIgnoreCase("Delivered")) {

            Button delivered =
                    makeButton("MARK AS DELIVERED");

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
                                            "Update failed: "
                                                    + e.getMessage(),
                                            Toast.LENGTH_LONG).show())
            );
        }

        onlineOrderList.addView(card);
    }

    @Override
    protected void onDestroy() {

        if (orderListener != null) {
            orderListener.remove();
        }

        super.onDestroy();
    }
}
