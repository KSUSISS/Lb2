package ru.kafpin.frostbuy;

// Модель цифрового лицензионного ключа игры
public class DigitalKey {
    private Long id;
    private Long gameId;
    private String keyValue;
    private String status;

    public DigitalKey() {}

    public DigitalKey(Long id, Long gameId, String keyValue, String status) {
        this.id = id;
        this.gameId = gameId;
        this.keyValue = keyValue;
        this.status = status;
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

    public String getKeyValue() {
        return keyValue;
    }

    public void setKeyValue(String keyValue) {
        this.keyValue = keyValue;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
