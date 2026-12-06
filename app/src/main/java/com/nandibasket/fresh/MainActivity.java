package com.nandibasket.fresh;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final List<String> ORDER_STAGES = Arrays.asList(
            "PLACED", "PACKING", "OUT_FOR_DELIVERY", "DELIVERED"
    );

    private final List<Product> allProducts = new ArrayList<>();
    private final List<Product> filteredProducts = new ArrayList<>();
    private final Map<String, String> serviceablePincodes = new HashMap<>();

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private ProductAdapter adapter;
    private String selectedCategory = "All";
    private String currentQuery = "";
    private String activePincode = "562101";
    private boolean isServiceable = true;

    private TextView deliveryLocationLabel;
    private TextView serviceStatusText;
    private TextView cartSummaryText;
    private TextView deliveryFeeHint;
    private EditText addressInput;
    private Button loginHeaderButton;
    private LinearLayout adminConsoleBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        setupChikkaballapurPincodes();
        seedFallbackCatalog();

        deliveryLocationLabel = findViewById(R.id.deliveryLocationLabel);
        serviceStatusText = findViewById(R.id.serviceStatusText);
        cartSummaryText = findViewById(R.id.cartSummaryText);
        deliveryFeeHint = findViewById(R.id.deliveryFeeHint);
        addressInput = findViewById(R.id.addressInput);
        loginHeaderButton = findViewById(R.id.loginHeaderButton);
        adminConsoleBar = findViewById(R.id.adminConsoleBar);

        EditText pincodeInput = findViewById(R.id.pincodeInput);
        Button checkPincodeButton = findViewById(R.id.checkPincodeButton);
        EditText searchInput = findViewById(R.id.searchInput);
        Button placeOrderButton = findViewById(R.id.placeOrderButton);
        Button myOrdersButton = findViewById(R.id.myOrdersButton);
        Button adminButton = findViewById(R.id.adminButton);
        Button manageOrdersAdminButton = findViewById(R.id.manageOrdersAdminButton);
        Button seedCatalogButton = findViewById(R.id.seedCatalogButton);
        Button toggleStockButton = findViewById(R.id.toggleStockButton);

        RecyclerView recyclerView = findViewById(R.id.productRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        filteredProducts.addAll(allProducts);
        adapter = new ProductAdapter(filteredProducts, this::updateCartSummary);
        recyclerView.setAdapter(adapter);

        loadLiveProductsFromFirestore();

        loginHeaderButton.setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));

        myOrdersButton.setOnClickListener(v -> showCustomerOrdersDialog());

        adminButton.setOnClickListener(v -> {
            int nextVisibility = adminConsoleBar.getVisibility() == View.VISIBLE
                    ? View.GONE : View.VISIBLE;
            adminConsoleBar.setVisibility(nextVisibility);
        });

        manageOrdersAdminButton.setOnClickListener(v -> showAdminOrdersDialog());
        seedCatalogButton.setOnClickListener(v -> syncCatalogToFirestore());
        toggleStockButton.setOnClickListener(v -> showStockToggleDialog());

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

    @Override
    protected void onResume() {
        super.onResume();
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null && user.getPhoneNumber() != null) {
            loginHeaderButton.setText(user.getPhoneNumber().replace("+91", ""));
        } else {
            loginHeaderButton.setText("Login");
        }
    }

    private void loadLiveProductsFromFirestore() {
        db.collection("products")
                .whereEqualTo("inStock", true)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (!snapshots.isEmpty()) {
                        allProducts.clear();
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            String name = doc.getString("name");
                            String category = doc.getString("category");
                            Long price = doc.getLong("priceInr");
                            if (name != null && category != null && price != null) {
                                allProducts.add(new Product(doc.getId(), name, category, price.intValue()));
                            }
                        }
                        applyFilters();
                    }
                });
    }

    private void syncCatalogToFirestore() {
        for (Product p : allProducts) {
            Map<String, Object> data = new HashMap<>();
            data.put("name", p.name);
            data.put("category", p.category);
            data.put("priceInr", p.priceInr);
            data.put("inStock", true);
            data.put("hub", "Chikkaballapur Dark Store");
            db.collection("products").document(p.id).set(data);
        }
        new AlertDialog.Builder(this)
                .setTitle("Catalog Synced")
                .setMessage("Published " + allProducts.size() + " Chikkaballapur items to Firestore 'products'.")
                .setPositiveButton("OK", null)
                .show();
    }

    private void showStockToggleDialog() {
        db.collection("products").get().addOnSuccessListener(snapshots -> {
            List<DocumentSnapshot> docs = snapshots.getDocuments();
            if (docs.isEmpty()) {
                new AlertDialog.Builder(this)
                        .setTitle("No Firestore Products Yet")
                        .setMessage("Tap 'Sync Catalog' first to create product documents in Firestore.")
                        .setPositiveButton("OK", null)
                        .show();
                return;
            }
            String[] labels = new String[docs.size()];
            for (int i = 0; i < docs.size(); i++) {
                DocumentSnapshot d = docs.get(i);
                Boolean inStock = d.getBoolean("inStock");
                boolean active = inStock == null || inStock;
                labels[i] = d.getString("name") + " [" + (active ? "IN STOCK" : "OUT OF STOCK") + "]";
            }
            new AlertDialog.Builder(this)
                    .setTitle("Toggle Product Stock")
                    .setItems(labels, (dialog, which) -> {
                        DocumentSnapshot target = docs.get(which);
                        Boolean current = target.getBoolean("inStock");
                        boolean nextState = !(current == null || current);
                        target.getReference().update("inStock", nextState)
                                .addOnSuccessListener(unused -> loadLiveProductsFromFirestore());
                    })
                    .show();
        });
    }

    private void showAdminOrdersDialog() {
        db.collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<DocumentSnapshot> docs = snapshots.getDocuments();
                    if (docs.isEmpty()) {
                        new AlertDialog.Builder(this)
                                .setTitle("Dark Store Orders")
                                .setMessage("No orders in Firestore yet.")
                                .setPositiveButton("OK", null)
                                .show();
                        return;
                    }
                    String[] labels = new String[docs.size()];
                    for (int i = 0; i < docs.size(); i++) {
                        DocumentSnapshot d = docs.get(i);
                        String status = d.getString("status");
                        Long total = d.getLong("grandTotalInr");
                        String pin = d.getString("pincode");
                        String addr = d.getString("addressLine");
                        labels[i] = "[" + status + "] ₹" + total + " • " + pin + " (" + addr + ")";
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("Tap Order to Advance Status")
                            .setItems(labels, (dialog, which) -> {
                                DocumentSnapshot orderDoc = docs.get(which);
                                String currentStatus = orderDoc.getString("status");
                                int idx = ORDER_STAGES.indexOf(currentStatus);
                                String nextStatus = ORDER_STAGES.get(Math.min(idx + 1, ORDER_STAGES.size() - 1));
                                orderDoc.getReference().update("status", nextStatus);
                            })
                            .show();
                });
    }

    private void setupChikkaballapurPincodes() {
        serviceablePincodes.put("562101", "Chikkaballapur Town & Nandi Hills");
        serviceablePincodes.put("562103", "Agalagurki & Kalavara");
        serviceablePincodes.put("562104", "Peresandra & Sadali");
    }

    private void seedFallbackCatalog() {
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
		List<Map<String, Object>> orderItems = new ArrayList<>();
        for (Product p : allProducts) {
            if (p.quantity > 0) {
                totalItems += p.quantity;
                itemTotal += p.quantity * p.priceInr;
                Map<String, Object> itemMap = new HashMap<>();
                itemMap.put("productId", p.id);
                itemMap.put("name", p.name);
                itemMap.put("qty", p.quantity);
                itemMap.put("priceInr", p.priceInr);
                orderItems.add(itemMap);
            }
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
        String address = addressInput.getText().toString().trim();
        if (address.isEmpty()) {
            address = serviceablePincodes.get(activePincode);
        }

        FirebaseUser user = mAuth.getCurrentUser();
        Map<String, Object> orderDoc = new HashMap<>();
        orderDoc.put("userId", user != null ? user.getUid() : "guest");
        orderDoc.put("phone", user != null && user.getPhoneNumber() != null ? user.getPhoneNumber() : "Guest");
        orderDoc.put("pincode", activePincode);
        orderDoc.put("addressLine", address);
        orderDoc.put("items", orderItems);
        orderDoc.put("itemTotalInr", itemTotal);
        orderDoc.put("deliveryFeeInr", deliveryFee);
        orderDoc.put("grandTotalInr", grandTotal);
        orderDoc.put("status", "PLACED");
        orderDoc.put("createdAt", Timestamp.now());

        db.collection("orders").add(orderDoc);

        final int itemsCount = totalItems;
        new AlertDialog.Builder(this)
                .setTitle("Order Confirmed!")
                .setMessage("Delivering " + itemsCount + " fresh items to "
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

    private void showCustomerOrdersDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        String uid = user != null ? user.getUid() : "guest";

        db.collection("orders")
                .whereEqualTo("userId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(5)
                .get()
                .addOnSuccessListener(snapshots -> {
                    StringBuilder sb = new StringBuilder();
                    if (snapshots.isEmpty()) {
                        sb.append("No recent orders found.");
                    } else {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            String status = doc.getString("status");
                            Long total = doc.getLong("grandTotalInr");
                            String pin = doc.getString("pincode");
                            sb.append("• ₹").append(total).append(" (").append(pin).append(") — ")
                              .append(status).append("\n\n");
                        }
                    }
                    new AlertDialog.Builder(this)
                            .setTitle("Recent Chikkaballapur Orders")
                            .setMessage(sb.toString())
                            .setPositiveButton("Close", null)
                            .show();
                });
    }
}