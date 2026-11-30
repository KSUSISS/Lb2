package ru.kafpin.frostbuy;

// Модель данных позиции (элемента) заказа
public class OrderItem {
    private Long id;
    private Long orderId;
    private Long gameId;
    private String gameTitle;
    private String itemType;
    private int quantity;
    private Long assignedKeyId;
    private String assignedKeyValue;
    private String platform;
    private double price;
    private double cost;

    public OrderItem() {}

    public OrderItem(Long id, Long orderId, Long gameId, String gameTitle, String itemType, 
                     int quantity, Long assignedKeyId, String assignedKeyValue, String platform, 
                     double price, double cost) {
        this.id = id;
        this.orderId = orderId;
        this.gameId = gameId;
        this.gameTitle = gameTitle;
        this.itemType = itemType;
        this.quantity = quantity;
        this.assignedKeyId = assignedKeyId;
        this.assignedKeyValue = assignedKeyValue;
        this.platform = platform;
        this.price = price;
        this.cost = cost;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public Long getGameId() {
        return gameId;
    }

    public void setGameId(Long gameId) {
        this.gameId = gameId;
    }

    public String getGameTitle() {
        return gameTitle;
    }

    public void setGameTitle(String gameTitle) {
        this.gameTitle = gameTitle;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Long getAssignedKeyId() {
        return assignedKeyId;
    }

    public void setAssignedKeyId(Long assignedKeyId) {
        this.assignedKeyId = assignedKeyId;
    }

    public String getAssignedKeyValue() {
        return assignedKeyValue;
    }

    public void setAssignedKeyValue(String assignedKeyValue) {
        this.assignedKeyValue = assignedKeyValue;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public double getCost() {
        return cost;
    }

    public void setCost(double cost) {
        this.cost = cost;
    }
}
