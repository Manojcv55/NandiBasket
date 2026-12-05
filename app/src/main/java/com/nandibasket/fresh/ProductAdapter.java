package com.nandibasket.fresh;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ViewHolder> {

    public interface CartUpdateListener {
        void onCartChanged();
    }

    private final List<Product> visibleProducts;
    private final CartUpdateListener listener;

    public ProductAdapter(List<Product> visibleProducts, CartUpdateListener listener) {
        this.visibleProducts = visibleProducts;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = visibleProducts.get(position);
        holder.categoryText.setText(product.category.toUpperCase());
        holder.nameText.setText(product.name);
        holder.priceText.setText("₹" + product.priceInr);
        holder.qtyText.setText(String.valueOf(product.quantity));

        holder.plusButton.setContentDescription("Add " + product.name);
        holder.minusButton.setContentDescription("Remove " + product.name);

        holder.plusButton.setOnClickListener(v -> {
            product.quantity++;
            holder.qtyText.setText(String.valueOf(product.quantity));
            listener.onCartChanged();
        });

        holder.minusButton.setOnClickListener(v -> {
            if (product.quantity > 0) {
                product.quantity--;
                holder.qtyText.setText(String.valueOf(product.quantity));
                listener.onCartChanged();
            }
        });
    }

    @Override
    public int getItemCount() {
        return visibleProducts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView categoryText;
        final TextView nameText;
        final TextView priceText;
        final TextView qtyText;
        final Button minusButton;
        final Button plusButton;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            categoryText = itemView.findViewById(R.id.productCategory);
            nameText = itemView.findViewById(R.id.productName);
            priceText = itemView.findViewById(R.id.productPrice);
            qtyText = itemView.findViewById(R.id.qtyText);
            minusButton = itemView.findViewById(R.id.minusButton);
            plusButton = itemView.findViewById(R.id.plusButton);
        }
    }
}
