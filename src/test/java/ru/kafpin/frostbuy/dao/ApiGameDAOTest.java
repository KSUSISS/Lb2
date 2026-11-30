package ru.kafpin.frostbuy.dao;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import ru.kafpin.frostbuy.Game;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ApiGameDAOTest {
    private static final String GAME_PATH = "/api/games";

    @Test
    void loadsGameAndCatalogFromH2() throws Exception {
        String database = "jdbc:h2:mem:frostbuy_" + UUID.randomUUID();
        ObjectMapper json = new ObjectMapper();

        try (Connection connection = DriverManager.getConnection(database)) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE games (id BIGINT PRIMARY KEY, title VARCHAR(255), "
                        + "price DECIMAL(10,2), genre_title VARCHAR(100))");
                statement.executeUpdate("INSERT INTO games VALUES (1, 'Северный маяк', 299.00, 'Приключения'), "
                        + "(2, 'Орбита', 499.00, 'Стратегия')");
            }
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext(GAME_PATH, exchange -> getGame(exchange, database, json));
            server.start();
            try {
                URI gamesEndpoint = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + GAME_PATH);
                ApiGameDAO dao = new ApiGameDAO(gamesEndpoint);

                Game game = dao.getById(1L).orElseThrow(() -> new AssertionError("Игра с ID 1 не найдена"));
                assertEquals(1L, game.getId());
                assertEquals("Северный маяк", game.getTitle());
                assertEquals(299.0, game.getPrice());
                assertEquals("Приключения", game.getGenre().getTitle());
                assertFalse(dao.getById(99L).isPresent());

                List<Game> games = dao.getAll();
                assertEquals(2, games.size());
                assertEquals(1L, games.get(0).getId());
                assertEquals(2L, games.get(1).getId());
                assertEquals("Орбита", games.get(1).getTitle());

                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate("DELETE FROM games");
                }
                assertEquals(List.of(), dao.getAll());
            } finally {
                server.stop(0);
            }
        }
    }

    private void getGame(HttpExchange exchange, String database, ObjectMapper json) throws IOException {
        try {
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }
            String path = exchange.getRequestURI().getPath();
            boolean catalog = GAME_PATH.equals(path);
            try (Connection connection = DriverManager.getConnection(database);
                 PreparedStatement query = connection.prepareStatement(
                         "SELECT id, title, price, genre_title FROM games"
                                 + (catalog ? " ORDER BY id" : " WHERE id = ?"))) {
                if (!catalog) {
                    long id = Long.parseLong(path.substring(GAME_PATH.length() + 1));
                    query.setLong(1, id);
                }
                try (ResultSet row = query.executeQuery()) {
                    List<Map<String, Object>> games = new ArrayList<>();
                    while (row.next()) {
                        games.add(Map.of(
                                "id", row.getLong("id"),
                                "title", row.getString("title"),
                                "price", row.getBigDecimal("price"),
                                "genre", Map.of("id", 1, "title", row.getString("genre_title"))));
                    }
                    if (!catalog && games.isEmpty()) {
                        exchange.sendResponseHeaders(404, -1);
                        return;
                    }
                    byte[] body = json.writeValueAsBytes(catalog ? games : games.get(0));
                    exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            }
        } catch (SQLException exception) {
            exchange.sendResponseHeaders(500, -1);
            throw new IOException("Не удалось прочитать игры из H2", exception);
        } finally {
            exchange.close();
        }
    }
}
