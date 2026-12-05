package com.talentotech.backend_java.service;

import com.talentotech.backend_java.model.Product;

public interface InventoryService {
    boolean hasStock(Product product, int quantity);

    void decreaseStock(Product product, int quantity);

    void increaseStock(Product product, int quantity);
}
