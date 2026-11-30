package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

// DAO для работы с физическими копиями игр в PostgreSQL
public class PostgresPhysicalCopyDAO implements PhysicalCopyDAO {
    private static final Logger logger = LoggerFactory.getLogger(PostgresPhysicalCopyDAO.class);
    private final Connection connection;

    public PostgresPhysicalCopyDAO(Connection connection) {
        this.connection = connection;
    }

    // Получение списка физических копий игры по ее ID
    @Override
    public List<PhysicalCopy> getCopiesByGameId(Long gameId) {
        logger.debug("Запрос физических копий для игры с ID: {}", gameId);
        List<PhysicalCopy> copies = new ArrayList<>();
        String sql = QueryLoader.get("physical.get_by_game_id");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, gameId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    copies.add(new PhysicalCopy(
                        rs.getLong("id"),
                        rs.getLong("game_id"),
                        rs.getString("platform"),
                        rs.getInt("stock_count")
                    ));
                }
            }
            logger.debug("Найдено {} платформ с копиями для игры с ID: {}", copies.size(), gameId);
        } catch (SQLException e) {
            logger.error("Ошибка при получении физических копий для игры с ID: {}", gameId, e);
        }
        return copies;
    }

    // Вставка или обновление количества дисков
    @Override
    public void saveOrUpdate(PhysicalCopy copy) {
        logger.info("Сохранение/обновление физических копий для игры с ID: {}, платформа: {}", copy.getGameId(), copy.getPlatform());
        String checkSql = QueryLoader.get("physical.check_exists");
        try {
            Long existingId = null;
            try (PreparedStatement ps = connection.prepareStatement(checkSql)) {
                ps.setLong(1, copy.getGameId());
                ps.setString(2, copy.getPlatform());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        existingId = rs.getLong("id");
                    }
                }
            }

            if (existingId != null) {
                // Обновление количества (Update)
                logger.debug("Найдена существующая запись physical_copy с ID: {}. Выполняется обновление.", existingId);
                String updateSql = QueryLoader.get("physical.update");
                try (PreparedStatement ps = connection.prepareStatement(updateSql)) {
                    ps.setInt(1, copy.getStockCount());
                    ps.setLong(2, existingId);
                    ps.executeUpdate();
                    copy.setId(existingId);
                    logger.info("Успешно обновлено количество копий для ID: {} до {}", existingId, copy.getStockCount());
                }
            } else {
                // Создание новой записи (Insert)
                logger.debug("Запись для игры с ID {} и платформы {} не найдена. Создание новой.", copy.getGameId(), copy.getPlatform());
                String insertSql = QueryLoader.get("physical.insert");
                try (PreparedStatement ps = connection.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setLong(1, copy.getGameId());
                    ps.setString(2, copy.getPlatform());
                    ps.setInt(3, copy.getStockCount());
                    ps.executeUpdate();
                    try (ResultSet gk = ps.getGeneratedKeys()) {
                        if (gk.next()) {
                            copy.setId(gk.getLong(1));
                            logger.info("Успешно добавлена новая запись physical_copy с ID: {}", copy.getId());
                        }
                    }
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при сохранении/обновлении физических копий", e);
            throw new RuntimeException("Не удалось сохранить физические копии: " + e.getMessage(), e);
        }
    }
}
