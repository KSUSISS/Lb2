package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.kafpin.frostbuy.dao.ApiGameDAO;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Реализация интерфейса GameDAO для СУБД PostgreSQL.
 * Выполняет все CRUD-операции над играми с использованием подготовленных SQL-запросов и процедур.
 */
public class PostgresGameDAO implements GameDAO {
    private static final Logger logger = LoggerFactory.getLogger(PostgresGameDAO.class);
    // Соединение с базой данных, передаваемое при инициализации
    private final Connection connection;
    private final ApiGameDAO api;

    public PostgresGameDAO(Connection connection) {
        this.connection = connection;
        this.api = DatabaseManager.getInstance().getApiGameDAO(connection);
    }

    /**
     * Получает список всех игр из БД.
     * Использует функцию/представление get_all_games().
     */
    @Override
    public List<Game> getAll() {
        if (api != null) {
            return api.getAll();
        }
        logger.debug("Запрос получения всех игр из базы данных...");
        List<Game> games = new ArrayList<>();
        String sql = QueryLoader.get("game.get_all");

        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                games.add(mapRowToGame(rs));
            }
            logger.debug("Успешно получено {} игр", games.size());
        } catch (SQLException e) {
            logger.error("Ошибка при получении списка всех игр", e);
        }
        return games;
    }

    /**
     * Получает детальную информацию об игре по её идентификатору.
     * Использует функцию get_game_by_id(?).
     */
    @Override
    public Optional<Game> getById(Long id) {
        if (api != null) {
            return api.getById(id);
        }
        logger.debug("Запрос получения игры по ID: {}", id);
        String sql = QueryLoader.get("game.get_by_id");
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Game game = mapRowToGame(rs);
                logger.debug("Найденная игра: {}", game.getTitle());
                return Optional.of(game);
            }
            logger.warn("Игра с ID: {} не найдена", id);
        } catch (SQLException e) {
            logger.error("Ошибка при получении игры по ID: {}", id, e);
        }
        return Optional.empty();
    }

    /**
     * Добавляет новую игру в базу данных.
     * Вызывает хранимую процедуру add_game через CallableStatement.
     */
    @Override
    public void add(Game game) {
        if (api != null) {
            api.add(game);
            return;
        }
        logger.info("Добавление новой игры: {}", game.getTitle());
        String sql = QueryLoader.get("game.add");
        try (CallableStatement cs = connection.prepareCall(sql)) {
            cs.setString(1, game.getTitle());
            cs.setBigDecimal(2, java.math.BigDecimal.valueOf(game.getPrice()));
            cs.setInt(3, game.getGenre().getId());
            cs.setString(4, game.getDeveloper());
            cs.setString(5, game.getPublisher());
            if (game.getReleaseDate() != null) {
                cs.setDate(6, java.sql.Date.valueOf(game.getReleaseDate()));
            } else {
                cs.setNull(6, java.sql.Types.DATE);
            }
            cs.setString(7, game.getPlatform());
            cs.setString(8, game.getSysRequirements());
            cs.setString(9, game.getDescription());
            cs.setString(10, game.getImagePath());
            cs.setString(11, game.getAgeRating());
            cs.execute();
            logger.info("Игра '{}' успешно добавлена в базу данных", game.getTitle());
        } catch (SQLException e) {
            logger.error("Ошибка при добавлении игры: {}", game.getTitle(), e);
            throw new RuntimeException("Не удалось добавить игру в БД: " + e.getMessage(), e);
        }
    }

    /**
     * Обновляет существующую игру в базе данных.
     * Вызывает хранимую процедуру update_game через CallableStatement.
     */
    @Override
    public void update(Game game) {
        if (api != null) {
            api.update(game);
            return;
        }
        logger.info("Обновление игры с ID: {}, Название: {}", game.getId(), game.getTitle());
        String sql = QueryLoader.get("game.update");
        try (CallableStatement cs = connection.prepareCall(sql)) {
            cs.setLong(1, game.getId());
            cs.setString(2, game.getTitle());
            cs.setBigDecimal(3, java.math.BigDecimal.valueOf(game.getPrice()));
            cs.setInt(4, game.getGenre().getId());
            cs.setString(5, game.getDeveloper());
            cs.setString(6, game.getPublisher());
            if (game.getReleaseDate() != null) {
                cs.setDate(7, java.sql.Date.valueOf(game.getReleaseDate()));
            } else {
                cs.setNull(7, java.sql.Types.DATE);
            }
            cs.setString(8, game.getPlatform());
            cs.setString(9, game.getSysRequirements());
            cs.setString(10, game.getDescription());
            cs.setString(11, game.getImagePath());
            cs.setString(12, game.getAgeRating());
            cs.execute();
            logger.info("Данные игры с ID: {} успешно обновлены", game.getId());
        } catch (SQLException e) {
            logger.error("Ошибка при обновлении данных игры с ID: {}", game.getId(), e);
            throw new RuntimeException("Не удалось обновить игру в БД: " + e.getMessage(), e);
        }
    }

    /**
     * Удаляет игру из базы данных по её идентификатору.
     * Вызывает хранимую процедуру delete_game.
     */
    @Override
    public void delete(Long id) {
        if (api != null) {
            api.delete(id);
            return;
        }
        logger.warn("Удаление игры с ID: {}", id);
        String sql = QueryLoader.get("game.delete");
        try (CallableStatement cs = connection.prepareCall(sql)) {
            cs.setLong(1, id);
            cs.execute();
            logger.info("Игра с ID: {} успешно удалена", id);
        } catch (SQLException e) {
            logger.error("Ошибка при удалении игры с ID: {}", id, e);
            throw new RuntimeException("Не удалось удалить игру из БД: " + e.getMessage(), e);
        }
    }

    /**
     * Выполняет поиск игр по названию.
     * Вызывает функцию поиска search_games_by_title(?).
     */
    @Override
    public List<Game> findByTitle(String title) {
        if (api != null) {
            return api.findByTitle(title);
        }
        logger.debug("Поиск игры по названию: '{}'", title);
        List<Game> games = new ArrayList<>();
        String sql = QueryLoader.get("game.find_by_title");

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, "%" + title + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                games.add(mapRowToGame(rs));
            }
            logger.debug("Найдено {} совпадений для запроса '{}'", games.size(), title);
        } catch (SQLException e) {
            logger.error("Ошибка при поиске игры по названию: '{}'", title, e);
        }
        return games;
    }

    @Override
    public List<Game> findByGenre(Genre genre) {
        if (api != null) {
            return api.findByGenre(genre);
        }
        return List.of();
    }

    /**
     * Вспомогательный метод для маппинга строки ResultSet в объект Game и связанный объект Genre.
     */
    private Game mapRowToGame(ResultSet rs) throws SQLException {
        Genre genre = new Genre();
        genre.setId(rs.getInt("genre_id"));
        genre.setTitle(rs.getString("genre_name"));

        Game game = new Game();
        game.setId(rs.getLong("id"));
        game.setTitle(rs.getString("title"));
        game.setPrice(rs.getDouble("price"));
        game.setGenre(genre);
        game.setDeveloper(rs.getString("developer"));
        game.setPublisher(rs.getString("publisher"));

        Date releaseDate = rs.getDate("release_date");
        if (releaseDate != null) {
            game.setReleaseDate(releaseDate.toLocalDate());
        }

        game.setPlatform(rs.getString("platform"));
        game.setSysRequirements(rs.getString("system_requirements"));
        game.setDescription(rs.getString("description"));
        game.setImagePath(rs.getString("image_path"));
        game.setAgeRating(rs.getString("age_rating"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            game.setCreatedAt(createdAt.toLocalDateTime());
        }

        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            game.setUpdatedAt(updatedAt.toLocalDateTime());
        }

        return game;
    }
}
