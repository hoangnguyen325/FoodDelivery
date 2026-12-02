package com.fooddelivery.app.data.local;

import com.fooddelivery.app.data.model.MenuItemDto;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * In-memory shopping cart supporting items from multiple restaurants simultaneously.
 */
public class CartManager {

    public static class CartItem {
        private final long restaurantId;
        private final String restaurantName;
        private final MenuItemDto menuItem;
        private int quantity;

        public CartItem(long restaurantId, String restaurantName, MenuItemDto menuItem, int quantity) {
            this.restaurantId = restaurantId;
            this.restaurantName = restaurantName != null ? restaurantName : "Nhà hàng";
            this.menuItem = menuItem;
            this.quantity = quantity;
        }

        public long getRestaurantId() {
            return restaurantId;
        }

        public String getRestaurantName() {
            return restaurantName;
        }

        public MenuItemDto getMenuItem() {
            return menuItem;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        public double getSubtotal() {
            return menuItem.getPrice() * quantity;
        }
    }

    private static CartManager instance;
    private final Map<Long, CartItem> items = new LinkedHashMap<>();

    private CartManager() {
    }

    public static synchronized CartManager getInstance() {
        if (instance == null) {
            instance = new CartManager();
        }
        return instance;
    }

    public synchronized void addItem(long restaurantId, String restaurantName, MenuItemDto menuItem) {
        if (menuItem == null) {
            return;
        }
        CartItem existing = items.get(menuItem.getId());
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + 1);
        } else {
            items.put(menuItem.getId(), new CartItem(restaurantId, restaurantName, menuItem, 1));
        }
    }

    public synchronized void updateQuantity(long menuItemId, int delta) {
        CartItem existing = items.get(menuItemId);
        if (existing == null) {
            return;
        }
        int nextQty = existing.getQuantity() + delta;
        if (nextQty <= 0) {
            items.remove(menuItemId);
        } else {
            existing.setQuantity(nextQty);
        }
    }

    public synchronized void removeRestaurantItems(long restaurantId) {
        Iterator<Map.Entry<Long, CartItem>> it = items.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().getRestaurantId() == restaurantId) {
                it.remove();
            }
        }
    }

    /**
     * Returns all cart items ordered so items from the same restaurant appear contiguously.
     */
    public synchronized List<CartItem> getItems() {
        List<CartItem> ordered = new ArrayList<>(items.size());
        for (List<CartItem> group : getItemsGroupedByRestaurant().values()) {
            ordered.addAll(group);
        }
        return ordered;
    }

    public synchronized Map<Long, List<CartItem>> getItemsGroupedByRestaurant() {
        Map<Long, List<CartItem>> grouped = new LinkedHashMap<>();
        for (CartItem item : items.values()) {
            List<CartItem> list = grouped.get(item.getRestaurantId());
            if (list == null) {
                list = new ArrayList<>();
                grouped.put(item.getRestaurantId(), list);
            }
            list.add(item);
        }
        return grouped;
    }

    public synchronized int getRestaurantCount() {
        return getItemsGroupedByRestaurant().size();
    }

    public synchronized int getTotalCount() {
        int total = 0;
        for (CartItem item : items.values()) {
            total += item.getQuantity();
        }
        return total;
    }

    public synchronized double getFoodTotal() {
        double total = 0;
        for (CartItem item : items.values()) {
            total += item.getSubtotal();
        }
        return total;
    }

    public synchronized boolean isEmpty() {
        return items.isEmpty();
    }

    public synchronized void clear() {
        items.clear();
    }
}
