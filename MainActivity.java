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

public class MainActivity extends Activity {
    EditText customer, phone, litres;
    Spinner milkType;
    TextView total, orders;
    double rate = 100.0;
    JSONArray savedOrders;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        savedOrders = loadOrders();
        buildScreen();
        renderOrders();
    }

    int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density); }
    TextView label(String text, int size) {
        TextView t = new TextView(this); t.setText(text); t.setTextSize(size);
        t.setTextColor(0xFF222222); return t;
    }
    void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(18),dp(20),dp(18),dp(24));
        page.setBackgroundColor(0xFFF6F8F3);
        scroll.addView(page);
        TextView title = label("SK FARMS", 27); title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER); title.setTextColor(0xFF236B3B);
        page.addView(title, new LinearLayout.LayoutParams(-1,-2));
        TextView subtitle = label("DAILY MILK ORDERS", 14); subtitle.setGravity(Gravity.CENTER);
        page.addView(subtitle);
        TextView prices = label("Buffalo milk  ₹100/L     •     Cow milk  ₹70/L", 15);
        prices.setGravity(Gravity.CENTER); prices.setPadding(0,dp(12),0,dp(18)); page.addView(prices);

        page.addView(label("Customer name",16)); customer = input("Enter customer name", false); page.addView(customer);
        page.addView(label("Phone number",16)); phone = input("Enter phone number", true); page.addView(phone);
        page.addView(label("Milk type",16));
        milkType = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Buffalo milk - ₹100/L", "Cow milk - ₹70/L"});
        milkType.setAdapter(adapter);
        milkType.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(android.widget.AdapterView<?> p) {}
            public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) {
                rate = pos == 0 ? 100.0 : 70.0; updateTotal();
            }
        });
        page.addView(milkType);
        page.addView(label("Quantity (litres)",16)); litres = input("Enter litres", true);
        litres.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        page.addView(litres);
        litres.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { updateTotal(); }
            public void afterTextChanged(android.text.Editable e) {}
        });
        total = label("Total: ₹0.00",20); total.setTypeface(null,Typeface.BOLD);
        total.setTextColor(0xFF236B3B); total.setPadding(0,dp(12),0,dp(12)); page.addView(total);
        Button add = new Button(this); add.setText("SAVE MILK ORDER"); page.addView(add);
        add.setOnClickListener(v -> saveOrder());
        TextView contact = label("Contact: +91 8125328916",15);
        contact.setGravity(Gravity.CENTER); contact.setPadding(0,dp(14),0,dp(14)); page.addView(contact);
        TextView heading = label("Saved orders",20); heading.setTypeface(null,Typeface.BOLD); page.addView(heading);
        orders = label("",14); page.addView(orders);
        Button clear = new Button(this); clear.setText("CLEAR ALL ORDERS"); page.addView(clear);
        clear.setOnClickListener(v -> new android.app.AlertDialog.Builder(this)
            .setMessage("Delete all saved orders?").setNegativeButton("Cancel",null)
            .setPositiveButton("Delete",(d,w)->{ savedOrders = new JSONArray(); persist(); renderOrders(); }).show());
        setContentView(scroll);
    }
    EditText input(String hint, boolean numeric) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setHint(hint);
        e.setTextSize(16); e.setPadding(dp(10),dp(6),dp(10),dp(6));
        if (numeric) e.setInputType(InputType.TYPE_CLASS_PHONE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
        lp.bottomMargin = dp(8); e.setLayoutParams(lp); return e;
    }
    void updateTotal() {
        double q = 0; try { q = Double.parseDouble(litres.getText().toString()); } catch(Exception ignored) {}
        total.setText(String.format(Locale.getDefault(),"Total: ₹%.2f", q * rate));
    }
    void saveOrder() {
        String name = customer.getText().toString().trim();
        String qtyText = litres.getText().toString().trim();
        if (name.isEmpty() || qtyText.isEmpty()) {
            Toast.makeText(this,"Enter customer name and quantity",Toast.LENGTH_SHORT).show(); return;
        }
        double qty;
        try { qty = Double.parseDouble(qtyText); } catch(Exception e) { qty = 0; }
        if (qty <= 0) { Toast.makeText(this,"Enter a valid quantity",Toast.LENGTH_SHORT).show(); return; }
        try {
            JSONObject o = new JSONObject();
            o.put("name",name); o.put("phone",phone.getText().toString().trim());
            o.put("milk",milkType.getSelectedItemPosition()==0 ? "Buffalo" : "Cow");
            o.put("qty",qty); o.put("rate",rate); o.put("amount",qty*rate);
            o.put("date",new SimpleDateFormat("dd-MM-yyyy HH:mm",Locale.getDefault()).format(new Date()));
            savedOrders.put(o); persist(); renderOrders();
            customer.setText(""); phone.setText(""); litres.setText("");
            Toast.makeText(this,"Order saved",Toast.LENGTH_SHORT).show();
        } catch(Exception e) { Toast.makeText(this,"Could not save order",Toast.LENGTH_SHORT).show(); }
    }
    JSONArray loadOrders() {
        try { return new JSONArray(getSharedPreferences("orders",MODE_PRIVATE).getString("data","[]")); }
        catch(Exception e) { return new JSONArray(); }
    }
    void persist() { getSharedPreferences("orders",MODE_PRIVATE).edit().putString("data",savedOrders.toString()).apply(); }
    void renderOrders() {
        if (orders == null) return;
        StringBuilder b = new StringBuilder();
        double sum = 0;
        for(int i=savedOrders.length()-1;i>=0;i--) {
            JSONObject o=savedOrders.optJSONObject(i); if(o==null) continue;
            sum += o.optDouble("amount");
            b.append(o.optString("date")).append("\n")
             .append(o.optString("name")).append(" • ").append(o.optString("milk"))
             .append(" • ").append(o.optDouble("qty")).append(" L • ₹")
             .append(String.format(Locale.getDefault(),"%.2f",o.optDouble("amount"))).append("\n\n");
        }
        if(savedOrders.length()==0) b.append("No orders saved yet.");
        else b.insert(0,"Orders total: ₹"+String.format(Locale.getDefault(),"%.2f",sum)+"\n\n");
        orders.setText(b.toString());
    }
}
