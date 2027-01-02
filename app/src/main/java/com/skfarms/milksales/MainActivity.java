
int green = 0xFF236B36;
int darkGreen = 0xFF184E27;
int lightGreen = 0xFFE8F5E9;
int backgroundColor = 0xFFF5F9F5;

TextView makeText(String value, int size) {
    TextView t = new TextView(this);
    t.setText(value);
    t.setTextSize(size);
    t.setTextColor(darkGreen);
    t.setPadding(8, 10, 8, 10);
    return t;
}

EditText makeInput(String hint) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setSingleLine(true);
    e.setTextSize(15);
    e.setPadding(14, 12, 14, 12);
    e.setBackground(round(backgroundColor, 10));
    return e;
}

Button makeButton(String value) {
    Button b = new Button(this);
    b.setText(value);
    b.setTextColor(0xFFFFFFFF);
    b.setTextSize(14);
    b.setTypeface(null, Typeface.BOLD);
    b.setAllCaps(false);
    b.setPadding(12, 10, 12, 10);
    b.setBackground(round(green, 12));
    return b;
}

android.graphics.drawable.GradientDrawable round(
        int color, int radius) {
    android.graphics.drawable.GradientDrawable shape =
            new android.graphics.drawable.GradientDrawable();
    shape.setColor(color);
    shape.setCornerRadius(radius *
            getResources().getDisplayMetrics().density);
    return shape;
}

LinearLayout createCard(LinearLayout parent) {
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.VERTICAL);
    card.setPadding(15, 15, 15, 15);
    card.setBackground(round(0xFFFFFFFF, 16));
    card.setElevation(3);

    LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                    -1, -2);
    params.setMargins(0, 0, 0, 14);
    parent.addView(card, params);

    return card;
}

void addTitle(LinearLayout layout, String title) {
    TextView t = makeText(title, 19);
    t.setTypeface(null, Typeface.BOLD);
    t.setTextColor(darkGreen);
    layout.addView(t);
}

void buildScreen() {

    getWindow().setStatusBarColor(darkGreen);
    getWindow().setNavigationBarColor(darkGreen);

    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setBackgroundColor(backgroundColor);

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(16, 16, 16, 22);

    scroll.addView(root);
    setContentView(scroll);

    // HEADER

    LinearLayout header = new LinearLayout(this);
    header.setOrientation(LinearLayout.VERTICAL);
    header.setGravity(android.view.Gravity.CENTER);
    header.setPadding(15, 25, 15, 25);
    header.setBackground(round(darkGreen, 18));

    TextView logo = makeText("🥛", 38);
    logo.setGravity(android.view.Gravity.CENTER);
    logo.setTextColor(0xFFFFFFFF);
    header.addView(logo);

    TextView heading = makeText("SK FARMS", 28);
    heading.setTypeface(null, Typeface.BOLD);
    heading.setTextColor(0xFFFFFFFF);
    heading.setGravity(android.view.Gravity.CENTER);
    header.addView(heading);

    TextView subtitle = makeText(
            "MILK SALES MANAGEMENT", 13);
    subtitle.setTextColor(0xFFFFFFFF);
    subtitle.setGravity(android.view.Gravity.CENTER);
    header.addView(subtitle);

    root.addView(header);

    // PRICE INFORMATION

    LinearLayout priceCard = createCard(root);
    addTitle(priceCard, "MILK PRICE LIST");

    TextView prices = makeText(
            "🐄 Cow Milk       ₹70 / Litre\n" +
            "🐃 Buffalo Milk   ₹100 / Litre", 16);
    prices.setBackground(round(lightGreen, 10));
    priceCard.addView(prices);

    // MANUAL ORDER ENTRY

    LinearLayout orderCard = createCard(root);
    addTitle(orderCard, "CUSTOMER ORDER ENTRY");

    customer = makeInput("Customer name");
    orderCard.addView(customer);

    phone = makeInput("Mobile number");
    phone.setInputType(3);
    orderCard.addView(phone);

    milkType = new Spinner(this);

    String[] types = {"Cow Milk", "Buffalo Milk"};

    ArrayAdapter<String> adapter = new ArrayAdapter<>(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            types
    );

    milkType.setAdapter(adapter);
    orderCard.addView(milkType);

    litres = makeInput("Quantity in litres");
    litres.setInputType(8194);
    orderCard.addView(litres);

    total = makeText("Total: ₹0", 23);
    total.setTypeface(null, Typeface.BOLD);
    total.setGravity(android.view.Gravity.CENTER);
    total.setTextColor(green);
    orderCard.addView(total);

    Button calculate = makeButton("CALCULATE TOTAL");
    orderCard.addView(calculate);
    calculate.setOnClickListener(v -> updateTotal());

    milkType.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(
                        AdapterView<?> parent,
                        View view, int position, long id) {
                    updateTotal();
                }

                @Override
                public void onNothingSelected(
                        AdapterView<?> parent) {
                }
            });

    Button manualSave = makeButton("SAVE MANUAL ORDER");
    orderCard.addView(manualSave);
    manualSave.setOnClickListener(v -> saveManualOrder());

    // MANUAL ORDERS

    LinearLayout manualCard = createCard(root);
    addTitle(manualCard, "MANUAL ORDERS");

    manualOrderList = new LinearLayout(this);
    manualOrderList.setOrientation(LinearLayout.VERTICAL);
    manualCard.addView(manualOrderList);

    // OWNER LOGIN

    LinearLayout loginCard = createCard(root);
    addTitle(loginCard, "OWNER LOGIN");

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
    logoutCard(loginCard, logout);

    // ONLINE ORDERS

    LinearLayout onlineCard = createCard(root);
    addTitle(onlineCard, "ONLINE CUSTOMER ORDERS");

    Button dateButton = makeButton("SELECT DELIVERY DATE");
    onlineCard.addView(dateButton);
    dateButton.setOnClickListener(v -> chooseDate());

    selectedDateText = makeText("", 16);
    onlineCard.addView(selectedDateText);
    updateDateText();

    onlineSummary = makeText(
            "Please login to view online orders.", 16);
    onlineCard.addView(onlineSummary);

    onlineOrderList = new LinearLayout(this);
    onlineOrderList.setOrientation(LinearLayout.VERTICAL);
    onlineCard.addView(onlineOrderList);

    TextView footer = makeText(
            "SK FARMS • Fresh Milk Management", 13);
    footer.setGravity(android.view.Gravity.CENTER);
    root.addView(footer);
}

void logoutCard(LinearLayout layout, Button logout) {
    layout.addView(logout);
    logout.setOnClickListener(v -> signOutOwner());
}
