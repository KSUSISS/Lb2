package ru.kafpin.frostbuy.server;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class GameRepository {
    private static final String SELECT = """
            SELECT g.*, genres.title AS genre_title
            FROM games g JOIN genres ON genres.id = g.genre_id
            """;
    private static final RowMapper<GameData> GAME_ROW = (row, index) -> new GameData(
            row.getLong("id"), row.getString("title"), row.getBigDecimal("price"),
            row.getBigDecimal("discount_price"),
            new GameData.GenreData(row.getInt("genre_id"), row.getString("genre_title")),
            row.getString("developer"), row.getString("publisher"), row.getObject("release_date", LocalDate.class),
            row.getString("platform"), row.getString("system_requirements"), row.getString("description"),
            row.getString("image_path"), row.getString("age_rating"));

    private final NamedParameterJdbcTemplate jdbc;

    public GameRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<GameData> findAll(Integer genreId, String title) {
        return jdbc.query(SELECT + """
                WHERE (:genreId IS NULL OR g.genre_id = :genreId)
                  AND (:title IS NULL OR LOCATE(LOWER(:title), LOWER(g.title)) > 0)
                ORDER BY g.id
                """, new MapSqlParameterSource().addValue("genreId", genreId, java.sql.Types.INTEGER)
                .addValue("title", title, java.sql.Types.VARCHAR), GAME_ROW);
    }

    public Optional<GameData> findById(long id) {
        return jdbc.query(SELECT + " WHERE g.id = :id", Map.of("id", id), GAME_ROW).stream().findFirst();
    }

    public void insert(GameData game) {
        jdbc.update("""
                INSERT INTO games (title, price, discount_price, genre_id, developer, publisher, release_date,
                    platform, system_requirements, description, image_path, age_rating)
                VALUES (:title, :price, :discount, :genre, :developer, :publisher, :releaseDate,
                    :platform, :requirements, :description, :imagePath, :ageRating)
                """, fields(game));
    }

    public boolean update(long id, GameData game) {
        return jdbc.update("""
                UPDATE games SET title = :title, price = :price, discount_price = :discount, genre_id = :genre,
                    developer = :developer, publisher = :publisher, release_date = :releaseDate,
                    platform = :platform, system_requirements = :requirements, description = :description,
                    image_path = :imagePath, age_rating = :ageRating
                WHERE id = :id
                """, fields(game).addValue("id", id)) != 0;
    }

    public boolean delete(long id) {
        return jdbc.update("DELETE FROM games WHERE id = :id", Map.of("id", id)) != 0;
    }

    private MapSqlParameterSource fields(GameData game) {
        return new MapSqlParameterSource("title", game.title())
                .addValue("price", game.price()).addValue("discount", game.discountPrice())
                .addValue("genre", game.genre().id()).addValue("developer", game.developer())
                .addValue("publisher", game.publisher()).addValue("releaseDate", game.releaseDate())
                .addValue("platform", game.platform()).addValue("requirements", game.sysRequirements())
                .addValue("description", game.description()).addValue("imagePath", game.imagePath())
                .addValue("ageRating", game.ageRating());
    }
}
