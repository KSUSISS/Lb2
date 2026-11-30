package ru.kafpin.frostbuy;

// Интерфейс получения бизнес-статистики
public interface StatisticsDAO {
    double getTotalRevenue();
    int getTotalCopiesSold();
    int getPaidOrdersCount();
    String getBestSellingGame();
}
