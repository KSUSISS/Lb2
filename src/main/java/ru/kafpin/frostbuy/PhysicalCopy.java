package ru.kafpin.frostbuy;

// Модель физической копии игры (диска) на складе
public class PhysicalCopy {
    private Long id;
    private Long gameId;
    private String platform;
    private int stockCount;

    public PhysicalCopy() {}

    public PhysicalCopy(Long id, Long gameId, String platform, int stockCount) {
        this.id = id;
        this.gameId = gameId;
        this.platform = platform;
        this.stockCount = stockCount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGameId() {
        return gameId;
    }

    public void setGameId(Long gameId) {
        this.gameId = gameId;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public int getStockCount() {
        return stockCount;
    }

    public void setStockCount(int stockCount) {
        this.stockCount = stockCount;
    }
}
