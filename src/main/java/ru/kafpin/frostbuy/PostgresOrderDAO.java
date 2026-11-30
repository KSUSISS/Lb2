package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// DAO для работы с заказами в PostgreSQL
public class
PostgresOrderDAO implements OrderDAO {
    private static final Logger logger = LoggerFactory.getLogger(PostgresOrderDAO.class);
    private final Connection connection;

    public PostgresOrderDAO(Connection connection) {
        this.connection = connection;
    }

    // Получение списка всех заказов
    @Override
    public List<Order> getAllOrders() {
        logger.debug("Запрос списка всех заказов");
        List<Order> orders = new ArrayList<>();
        String sql = QueryLoader.get("order.get_all");

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LocalDateTime date = null;
                Timestamp ts = rs.getTimestamp("order_date");
                if (ts != null) {
                    date = ts.toLocalDateTime();
                }
                orders.add(new Order(
                    rs.getLong("id"),
                    rs.getLong("customer_id"),
                    rs.getString("customer_name"),
                    date,
                    rs.getString("status"),
                    rs.getString("payment_method"),
                    rs.getString("delivery_method"),
                    rs.getDouble("total_amount")
                ));
            }
            logger.debug("Получено {} заказов", orders.size());
        } catch (SQLException e) {
            logger.error("Ошибка при получении всех заказов", e);
        }
        return orders;
    }

    // Получение позиций конкретного заказа по его ID
    @Override
    public List<OrderItem> getOrderItemsByOrderId(Long orderId) {
        logger.debug("Запрос позиций заказа для заказа с ID: {}", orderId);
        List<OrderItem> items = new ArrayList<>();
        String sql = QueryLoader.get("order.get_items");

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double price = rs.getDouble("unit_price");
                    int qty = rs.getInt("quantity");
                    items.add(new OrderItem(
                        rs.getLong("id"),
                        rs.getLong("order_id"),
                        rs.getLong("game_id"),
                        rs.getString("game_title"),
                        rs.getString("item_type"),
                        qty,
                        rs.getObject("assigned_key_id") != null ? rs.getLong("assigned_key_id") : null,
                        rs.getString("assigned_key_value"),
                        rs.getString("platform"),
                        price,
                        price * qty
                    ));
                }
            }
            logger.debug("Найдено {} позиций для заказа с ID: {}", items.size(), orderId);
        } catch (SQLException e) {
            logger.error("Ошибка при получении позиций заказа с ID: {}", orderId, e);
        }
        return items;
    }

    // Изменение статуса заказа
    @Override
    public void updateOrderStatus(Long orderId, String status) {
        logger.info("Обновление статуса заказа с ID: {} на '{}'", orderId, status);
        String sql = QueryLoader.get("order.update_status");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, orderId);
            ps.executeUpdate();
            logger.info("Статус заказа с ID: {} успешно изменен на '{}'", orderId, status);
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении статуса заказа с ID: {}", orderId, e);
            throw new RuntimeException("Не удалось обновить статус заказа в БД: " + e.getMessage(), e);
        }
    }

    // Подтверждение оплаты заказа (хранимая процедура)
    @Override
    public void confirmOrderPayment(Long orderId) throws SQLException {
        logger.info("Подтверждение оплаты для заказа с ID: {}", orderId);
        String sql = QueryLoader.get("order.confirm_payment");
        try (CallableStatement cs = connection.prepareCall(sql)) {
            cs.setInt(1, orderId.intValue());
            cs.execute();
            logger.info("Оплата для заказа с ID: {} успешно подтверждена (вызвана процедура confirm_payment)", orderId);
        } catch (SQLException e) {
            logger.error("Ошибка при вызове процедуры подтверждения оплаты заказа с ID: {}", orderId, e);
            throw e;
        }
    }

    // Получение информации о клиенте по его ID
    @Override
    public Customer getCustomerById(Long customerId) {
        logger.debug("Запрос данных клиента с ID: {}", customerId);
        String sql = QueryLoader.get("order.get_customer");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Customer customer = new Customer(
                        rs.getLong("id"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("phone")
                    );
                    logger.debug("Найден клиент: {}", customer.getFullName());
                    return customer;
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении данных клиента с ID: {}", customerId, e);
        }
        return null;
    }
}
