package ru.kafpin.frostbuy;

import java.sql.SQLException;
import java.util.List;

// Интерфейс управления данными заказов
public interface OrderDAO {
    List<Order> getAllOrders();
    List<OrderItem> getOrderItemsByOrderId(Long orderId);
    void updateOrderStatus(Long orderId, String status);
    void confirmOrderPayment(Long orderId) throws SQLException;
    Customer getCustomerById(Long customerId);
}
