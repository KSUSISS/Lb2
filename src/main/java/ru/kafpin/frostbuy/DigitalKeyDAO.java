package ru.kafpin.frostbuy;

import java.util.List;

// Интерфейс управления данными цифровых ключей
public interface DigitalKeyDAO {
    List<DigitalKey> getKeysByGameId(Long gameId);
    void add(DigitalKey key);
    void delete(Long keyId);
    void updateStatus(Long keyId, String status);
}
