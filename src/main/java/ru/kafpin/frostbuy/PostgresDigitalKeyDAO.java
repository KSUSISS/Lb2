package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Реализация интерфейса DigitalKeyDAO для СУБД PostgreSQL.
 * Управляет кодами цифровых ключей активации игр в базе данных.
 */
public class PostgresDigitalKeyDAO implements DigitalKeyDAO {
    private static final Logger logger = LoggerFactory.getLogger(PostgresDigitalKeyDAO.class);
    // Соединение с базой данных
    private final Connection connection;

    public PostgresDigitalKeyDAO(Connection connection) {
        this.connection = connection;
    }

    /**
     * Возвращает список всех цифровых ключей, привязанных к конкретной игре.
     */
    @Override
    public List<DigitalKey> getKeysByGameId(Long gameId) {
        logger.debug("Запрос цифровых ключей для игры с ID: {}", gameId);
        List<DigitalKey> keys = new ArrayList<>();
        String sql = QueryLoader.get("key.get_by_game_id");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, gameId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    keys.add(new DigitalKey(
                        rs.getLong("id"),
                        rs.getLong("game_id"),
                        rs.getString("key_value"),
                        rs.getString("status")
                    ));
                }
            }
            logger.debug("Найдено {} ключей для игры с ID: {}", keys.size(), gameId);
        } catch (SQLException e) {
            logger.error("Ошибка при получении ключей для игры с ID: {}", gameId, e);
        }
        return keys;
    }

    /**
     * Добавляет новый ключ в базу данных и извлекает сгенерированный ID.
     */
    @Override
    public void add(DigitalKey key) {
        logger.info("Добавление нового цифрового ключа для игры с ID: {}", key.getGameId());
        String sql = QueryLoader.get("key.add");
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, key.getGameId());
            ps.setString(2, key.getKeyValue());
            // Кастим переданную строку к специфичному типу enum базы данных ::key_status
            ps.setString(3, key.getStatus());
            ps.executeUpdate();
            try (ResultSet gk = ps.getGeneratedKeys()) {
                if (gk.next()) {
                    key.setId(gk.getLong(1));
                    logger.info("Цифровой ключ успешно добавлен с ID: {}", key.getId());
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при добавлении цифрового ключа для игры с ID: {}", key.getGameId(), e);
            throw new RuntimeException("Не удалось добавить цифровой ключ: " + e.getMessage(), e);
        }
    }

    /**
     * Удаляет цифровой ключ из БД по ID.
     */
    @Override
    public void delete(Long keyId) {
        logger.warn("Удаление цифрового ключа с ID: {}", keyId);
        String sql = QueryLoader.get("key.delete");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, keyId);
            int rows = ps.executeUpdate();
            if (rows > 0) {
                logger.info("Цифровой ключ с ID: {} успешно удален", keyId);
            } else {
                logger.warn("Цифровой ключ с ID: {} не найден для удаления", keyId);
            }
        } catch (SQLException e) {
            logger.error("Ошибка при удалении цифрового ключа с ID: {}", keyId, e);
            throw new RuntimeException("Не удалось удалить цифровой ключ: " + e.getMessage(), e);
        }
    }

    /**
     * Обновляет статус цифрового ключа (например, на "свободен", "продан", "зарезервирован").
     */
    @Override
    public void updateStatus(Long keyId, String status) {
        logger.info("Обновление статуса цифрового ключа с ID: {} на '{}'", keyId, status);
        String sql = QueryLoader.get("key.update_status");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, keyId);
            ps.executeUpdate();
            logger.info("Статус цифрового ключа с ID: {} успешно обновлен", keyId);
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении статуса цифрового ключа с ID: {}", keyId, e);
            throw new RuntimeException("Не удалось обновить статус цифрового ключа: " + e.getMessage(), e);
        }
    }
}
