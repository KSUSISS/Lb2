package ru.kafpin.frostbuy;

import java.util.List;

// Интерфейс управления данными физических копий
public interface PhysicalCopyDAO {
    List<PhysicalCopy> getCopiesByGameId(Long gameId);
    void saveOrUpdate(PhysicalCopy copy);
}
