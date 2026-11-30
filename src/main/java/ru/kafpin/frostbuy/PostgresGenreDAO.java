package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.CallableStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// DAO для работы с жанрами в PostgreSQL
public class PostgresGenreDAO implements GenreDAO {
    private static final Logger logger = LoggerFactory.getLogger(PostgresGenreDAO.class);
    private final Connection connection;

    public PostgresGenreDAO(Connection connection) {
        this.connection = connection;
    }

    // Получение списка всех жанров
    @Override
    public List<Genre> getAll() {
        logger.debug("Запрос списка всех жанров");
        List<Genre> genres = new ArrayList<>();
        String sql = QueryLoader.get("genre.get_all");
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Genre genre = new Genre();
                genre.setId(rs.getInt("id"));
                genre.setTitle(rs.getString("title"));
                genres.add(genre);
            }
            logger.debug("Получено {} жанров", genres.size());
        } catch (SQLException e) {
            logger.error("Ошибка при получении всех жанров", e);
        }
        return genres;
    }

    // Получение жанра по ID
    @Override
    public Optional<Genre> getById(int id) {
        logger.debug("Запрос жанра с ID: {}", id);
        String sql = QueryLoader.get("genre.get_by_id");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Genre genre = new Genre();
                    genre.setId(rs.getInt("id"));
                    genre.setTitle(rs.getString("title"));
                    logger.debug("Найден жанр: {}", genre.getTitle());
                    return Optional.of(genre);
                }
            }
        } catch (SQLException e) {
            logger.error("Ошибка при получении жанра с ID: {}", id, e);
        }
        return Optional.empty();
    }

    // Добавление нового жанра (хранимая процедура)
    @Override
    public void add(Genre genre) {
        logger.info("Добавление нового жанра: {}", genre.getTitle());
        String sql = QueryLoader.get("genre.add");
        try (CallableStatement cs = connection.prepareCall(sql)) {
            cs.setString(1, genre.getTitle());
            cs.execute();
            logger.info("Жанр '{}' успешно добавлен", genre.getTitle());
        } catch (SQLException e) {
            logger.error("Ошибка при добавлении жанра: {}", genre.getTitle(), e);
            throw new RuntimeException("Ошибка добавления жанра: " + e.getMessage(), e);
        }
    }

    // Обновление названия жанра (хранимая процедура)
    @Override
    public void update(Genre genre) {
        logger.info("Обновление жанра с ID {}: новая версия '{}'", genre.getId(), genre.getTitle());
        String sql = QueryLoader.get("genre.update");
        try (CallableStatement cs = connection.prepareCall(sql)) {
            cs.setInt(1, genre.getId());
            cs.setString(2, genre.getTitle());
            cs.execute();
            logger.info("Жанр с ID {} успешно обновлен", genre.getId());
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении жанра с ID {}", genre.getId(), e);
            throw new RuntimeException("Ошибка изменения жанра: " + e.getMessage(), e);
        }
    }

    // Удаление жанра (хранимая процедура)
    @Override
    public void delete(int id) {
        logger.warn("Удаление жанра с ID: {}", id);
        String sql = QueryLoader.get("genre.delete");
        try (CallableStatement cs = connection.prepareCall(sql)) {
            cs.setInt(1, id);
            cs.execute();
            logger.info("Жанр с ID {} успешно удален", id);
        } catch (SQLException e) {
            logger.error("Ошибка при удалении жанра с ID {}", id, e);
            throw new RuntimeException("Не удалось удалить жанр. Возможно, к нему привязаны игры.", e);
        }
    }
}
