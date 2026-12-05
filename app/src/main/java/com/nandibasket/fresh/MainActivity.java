package com.nandibasket.fresh;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private final List<Product> allProducts = new ArrayList<>();
    private final List<Product> filteredProducts = new ArrayList<>();
    private final Map<String, String> serviceablePincodes = new HashMap<>();

    private ProductAdapter adapter;
    private String selectedCategory = "All";
    private String currentQuery = "";
    private String activePincode = "562101";
    private boolean isServiceable = true;

    private TextView deliveryLocationLabel;
    private TextView serviceStatusText;
    private TextView cartSummaryText;
    private TextView deliveryFeeHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        setupChikkaballapurPincodes();
        seedFreshCatalog();

        deliveryLocationLabel = findViewById(R.id.deliveryLocationLabel);
        serviceStatusText = findViewById(R.id.serviceStatusText);
        cartSummaryText = findViewById(R.id.cartSummaryText);
        deliveryFeeHint = findViewById(R.id.deliveryFeeHint);

        EditText pincodeInput = findViewById(R.id.pincodeInput);
        Button checkPincodeButton = findViewById(R.id.checkPincodeButton);
        EditText searchInput = findViewById(R.id.searchInput);
        Button placeOrderButton = findViewById(R.id.placeOrderButton);

        RecyclerView recyclerView = findViewById(R.id.productRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        filteredProducts.addAll(allProducts);
        adapter = new ProductAdapter(filteredProducts, this::updateCartSummary);
        recyclerView.setAdapter(adapter);

        checkPincodeButton.setOnClickListener(v -> {
            String pin = pincodeInput.getText().toString().trim();
            if (serviceablePincodes.containsKey(pin)) {
                activePincode = pin;
                isServiceable = true;
                String area = serviceablePincodes.get(pin);
                deliveryLocationLabel.setText("Delivering to: " + area + ", " + pin);
                serviceStatusText.setText("Available • 25 min express delivery in " + area);
            } else {
                isServiceable = false;
                deliveryLocationLabel.setText("Outside Delivery Zone (" + pin + ")");
                serviceStatusText.setText("Sorry! NandiBasket delivers only in Chikkaballapur (562101, 562103, 562104)");
            }
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase();
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.catAll).setOnClickListener(v -> { selectedCategory = "All"; applyFilters(); });
        findViewById(R.id.catVeg).setOnClickListener(v -> { selectedCategory = "Vegetables"; applyFilters(); });
        findViewById(R.id.catDairy).setOnClickListener(v -> { selectedCategory = "Dairy"; applyFilters(); });
        findViewById(R.id.catStaples).setOnClickListener(v -> { selectedCategory = "Staples"; applyFilters(); });

        placeOrderButton.setOnClickListener(v -> handleCheckout());
    }

    private void setupChikkaballapurPincodes() {
        serviceablePincodes.put("562101", "Chikkaballapur Town & Nandi Hills");
        serviceablePincodes.put("562103", "Agalagurki & Kalavara");
        serviceablePincodes.put("562104", "Peresandra & Sadali");
    }

    private void seedFreshCatalog() {
        allProducts.add(new Product("p1", "Fresh Nandi Tomatoes (1 kg)", "Vegetables", 32));
        allProducts.add(new Product("p2", "Farm Fresh Onions (1 kg)", "Vegetables", 38));
        allProducts.add(new Product("p3", "Fresh Coriander Bunch", "Vegetables", 15));
        allProducts.add(new Product("p4", "Nandini Shubham Milk (500 ml)", "Dairy", 27));
        allProducts.add(new Product("p5", "Nandini Fresh Curd (500 g)", "Dairy", 30));
        allProducts.add(new Product("p6", "Farm White Eggs (6 pcs)", "Dairy", 42));
        allProducts.add(new Product("p7", "Sona Masoori Raw Rice (5 kg)", "Staples", 285));
        allProducts.add(new Product("p8", "Toor Dal Unpolished (1 kg)", "Staples", 155));
    }

    private void applyFilters() {
        filteredProducts.clear();
        for (Product p : allProducts) {
            boolean matchesCat = selectedCategory.equals("All") || p.category.equalsIgnoreCase(selectedCategory);
            boolean matchesText = currentQuery.isEmpty() || p.name.toLowerCase().contains(currentQuery);
            if (matchesCat && matchesText) {
                filteredProducts.add(p);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void updateCartSummary() {
        int totalItems = 0;
        int itemTotal = 0;
        for (Product p : allProducts) {
            totalItems += p.quantity;
            itemTotal += p.quantity * p.priceInr;
        }
        int deliveryFee = (itemTotal == 0 || itemTotal >= 199) ? 0 : 20;
        cartSummaryText.setText(totalItems + " Items • ₹" + (itemTotal + deliveryFee));
        if (itemTotal == 0) {
            deliveryFeeHint.setText("Free delivery on orders ₹199+");
        } else if (deliveryFee == 0) {
            deliveryFeeHint.setText("FREE Delivery applied!");
        } else {
            deliveryFeeHint.setText("Includes ₹20 delivery fee (Add ₹" + (199 - itemTotal) + " for FREE delivery)");
        }
    }

    private void handleCheckout() {
        if (!isServiceable) {
            new AlertDialog.Builder(this)
                    .setTitle("Area Not Serviceable")
                    .setMessage("NandiBasket currently delivers only in Chikkaballapur (562101, 562103, 562104).")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        int totalItems = 0;
        int itemTotal = 0;
        for (Product p : allProducts) {
            totalItems += p.quantity;
            itemTotal += p.quantity * p.priceInr;
        }

        if (totalItems == 0) {
            new AlertDialog.Builder(this)
                    .setTitle("Cart is Empty")
                    .setMessage("Please add fresh items before placing an order.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        int deliveryFee = itemTotal >= 199 ? 0 : 20;
        int grandTotal = itemTotal + deliveryFee;

        new AlertDialog.Builder(this)
                .setTitle("Order Confirmed!")
                .setMessage("Delivering " + totalItems + " fresh items to "
                        + serviceablePincodes.get(activePincode) + " (" + activePincode + ") in 25 mins.\n\n"
                        + "Total Payable (UPI / COD): ₹" + grandTotal)
                .setPositiveButton("Done", (dialog, which) -> {
                    for (Product p : allProducts) {
                        p.quantity = 0;
                    }
                    adapter.notifyDataSetChanged();
                    updateCartSummary();
                })
                .show();
    }
}
