package com.nandibasket.fresh;

public class Product {
    public final String id;
    public final String name;
    public final String category;
    public final int priceInr;
    public int quantity;

    public Product(String id, String name, String category, int priceInr) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.priceInr = priceInr;
        this.quantity = 0;
    }
}
