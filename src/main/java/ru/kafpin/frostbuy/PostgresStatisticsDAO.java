package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PostgresStatisticsDAO implements StatisticsDAO {
    private static final Logger logger = LoggerFactory.getLogger(PostgresStatisticsDAO.class);
    private final Connection connection;

    public PostgresStatisticsDAO(Connection connection) {
        this.connection = connection;
    }

    @Override
    public double getTotalRevenue() {
        logger.debug("Запрос общей выручки");
        String sql = QueryLoader.get("stats.total_revenue");
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                double revenue = rs.getDouble("revenue");
                logger.debug("Общая выручка: {}", revenue);
                return revenue;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении общей выручки", e);
        }
        return 0.0;
    }

    @Override
    public int getTotalCopiesSold() {
        logger.debug("Запрос общего количества проданных копий");
        String sql = QueryLoader.get("stats.total_copies_sold");
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int sold = rs.getInt("sold");
                logger.debug("Общее количество проданных копий: {}", sold);
                return sold;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении количества проданных копий", e);
        }
        return 0;
    }

    @Override
    public int getPaidOrdersCount() {
        logger.debug("Запрос количества оплаченных заказов");
        String sql = QueryLoader.get("stats.paid_orders_count");
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int count = rs.getInt("count");
                logger.debug("Количество оплаченных заказов: {}", count);
                return count;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении количества оплаченных заказов", e);
        }
        return 0;
    }

    /**
     * Запрашивает самую продаваемую игру из БД.
     * ВАЖНО: Возвращает данные в формате "Название;Количество" (например, "Doom 2016;15").
     * Это позволяет UI-контроллеру гибко форматировать и переводить единицы измерения (шт. / pcs. / Stk.)
     * на клиенте в зависимости от выбранного языка, избегая зашивания русского текста в DAO/БД.
     * 
     * @return Строка с названием и количеством через точку с запятой, либо null при отсутствии продаж.
     */
    @Override
    public String getBestSellingGame() {
        logger.debug("Запрос самой продаваемой игры");
        String sql = QueryLoader.get("stats.best_selling_game");
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String title = rs.getString("title");
                int qty = rs.getInt("sold_qty");
                String result = title + ";" + qty;
                logger.debug("Самая продаваемая игра: {}", result);
                return result;
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении самой продаваемой игры", e);
        }
        return null;
    }
}
