package ru.kafpin.frostbuy.dao;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import ru.kafpin.frostbuy.Game;
import ru.kafpin.frostbuy.GameDAO;
import ru.kafpin.frostbuy.Genre;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ApiGameDAO implements GameDAO {
    private static final int TIMEOUT_MS = 5_000;

    private final URI gamesEndpoint;
    private final URI gameIdBase;
    private final ObjectMapper json;

    public ApiGameDAO(URI gamesEndpoint) {
        this(gamesEndpoint, JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build());
    }

    ApiGameDAO(URI gamesEndpoint, ObjectMapper json) {
        Objects.requireNonNull(gamesEndpoint, "gamesEndpoint");
        if ((!"http".equalsIgnoreCase(gamesEndpoint.getScheme())
                && !"https".equalsIgnoreCase(gamesEndpoint.getScheme()))
                || gamesEndpoint.getHost() == null
                || gamesEndpoint.getRawQuery() != null
                || gamesEndpoint.getRawFragment() != null) {
            throw new IllegalArgumentException("Укажите HTTP(S)-адрес списка игр без запроса и фрагмента");
        }
        String endpoint = gamesEndpoint.toString();
        this.gamesEndpoint = gamesEndpoint;
        this.gameIdBase = endpoint.endsWith("/") ? gamesEndpoint : URI.create(endpoint + "/");
        this.json = Objects.requireNonNull(json, "json");
    }

    @Override
    public Optional<Game> getById(Long id) {
        return Optional.ofNullable(request("GET", gameUri(id), null, Game.class, 200));
    }

    @Override
    public List<Game> getAll() {
        return readList(gamesEndpoint);
    }

    @Override
    public List<Game> findByGenre(Genre genre) {
        return readList(URI.create(gamesEndpoint + "?genreId=" + genre.getId()));
    }

    @Override
    public List<Game> findByTitle(String title) {
        try {
            String encoded = URLEncoder.encode(title, StandardCharsets.UTF_8.name());
            return readList(URI.create(gamesEndpoint + "?title=" + encoded));
        } catch (UnsupportedEncodingException exception) {
            throw new AssertionError(exception);
        }
    }

    @Override
    public void add(Game game) {
        request("POST", gamesEndpoint, game, Void.class, 201);
    }

    @Override
    public void update(Game game) {
        request("PUT", gameUri(game.getId()), game, Void.class, 204);
    }

    @Override
    public void delete(Long id) {
        request("DELETE", gameUri(id), null, Void.class, 204);
    }

    private URI gameUri(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("ID игры должен быть положительным");
        }
        return gameIdBase.resolve(id.toString());
    }

    private List<Game> readList(URI uri) {
        return List.of(request("GET", uri, null, Game[].class, 200));
    }

    private <T> T request(String method, URI uri, Game game, Class<T> responseType, int expectedStatus) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setRequestMethod(method);
            connection.setRequestProperty("Accept", "application/json");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            if (game != null) {
                byte[] payload = json.writeValueAsBytes(game);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json");
                connection.setFixedLengthStreamingMode(payload.length);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(payload);
                }
            }
            int status = connection.getResponseCode();
            if (responseType == Game.class && status == HttpURLConnection.HTTP_NOT_FOUND) {
                return null;
            }
            if (status != expectedStatus) {
                throw new IllegalStateException("API игр вернуло HTTP " + status);
            }
            if (responseType == Void.class) {
                return null;
            }
            try (InputStream body = connection.getInputStream()) {
                return Objects.requireNonNull(json.readValue(body, responseType), "Пустой ответ API игр");
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Не удалось получить или прочитать ответ API игр", exception);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
