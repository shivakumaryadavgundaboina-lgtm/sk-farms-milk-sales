
        String quantityText = litres.getText().toString().trim();

        if (name.isEmpty() || mobile.isEmpty() || quantityText.isEmpty()) {
            Toast.makeText(this, "Please enter all customer details",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double quantity = Double.parseDouble(quantityText);

            if (quantity <= 0 || quantity > 100) {
                Toast.makeText(this, "Enter quantity between 0 and 100",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            String type = milkType.getSelectedItem().toString();
            int price = type.equals("Cow Milk") ? cowPrice : buffaloPrice;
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

            Toast.makeText(this, "Manual order saved",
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
            item.setBackground(round(lightGreen, 10));
            manualOrderList.addView(item);
        }
    }

    // OWNER LOGIN

    void signInOwner() {

        String email = ownerEmail.getText().toString().trim();
        String password = ownerPassword.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter owner email and password",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    Toast.makeText(this, "Owner login successful",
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

    // FIRESTORE ONLINE ORDERS

    void listenForOnlineOrders() {

        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login as owner first",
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
                                "Unable to load orders: " + error.getMessage());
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

    // ONLINE ORDER CARD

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
        card.setPadding(12, 12, 12, 12);
        card.setBackground(round(lightGreen, 12));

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
                    "GPS: " + latitude + ", " + longitude, 14);
            card.addView(gps);

            Button mapButton = makeButton("OPEN LOCATION IN GOOGLE MAPS");
            card.addView(mapButton);

            double lat = latitude;
            double lon = longitude;

            mapButton.setOnClickListener(v -> {

                String mapUrl =
                        "https://www.google.com/maps/search/?api=1&query="
                                + lat + "," + lon;

                Intent intent = new Intent(
                        Intent.ACTION_VIEW, Uri.parse(mapUrl));

                try {
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Unable to open map",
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

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, 0, 0, 12);

        onlineOrderList.addView(card, params);
    }

    @Override
    protected void onDestroy() {
        if (orderListener != null) {
            orderListener.remove();
        }
        super.onDestroy();
    }
}
