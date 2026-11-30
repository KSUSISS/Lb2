package ru.kafpin.frostbuy.dao;

import ru.kafpin.frostbuy.Game;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;

public final class ApiGameDAO {
    private static final int TIMEOUT_MS = 5_000;

    private final URI gamesEndpoint;
    private final GameDecoder decoder;

    public ApiGameDAO(URI gamesEndpoint, GameDecoder decoder) {
        Objects.requireNonNull(gamesEndpoint, "gamesEndpoint");
        if ((!"http".equalsIgnoreCase(gamesEndpoint.getScheme())
                && !"https".equalsIgnoreCase(gamesEndpoint.getScheme()))
                || gamesEndpoint.getHost() == null
                || gamesEndpoint.getRawQuery() != null
                || gamesEndpoint.getRawFragment() != null) {
            throw new IllegalArgumentException("Укажите HTTP(S)-адрес списка игр без запроса и фрагмента");
        }
        String endpoint = gamesEndpoint.toString();
        this.gamesEndpoint = endpoint.endsWith("/") ? gamesEndpoint : URI.create(endpoint + "/");
        this.decoder = Objects.requireNonNull(decoder, "decoder");
    }

    public Optional<Game> getById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("ID игры должен быть положительным");
        }
        return requestGame(gamesEndpoint.resolve(id.toString()));
    }

    private Optional<Game> requestGame(URI uri) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) uri.toURL().openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json");
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                return Optional.empty();
            }
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IllegalStateException("API игр вернуло HTTP " + status);
            }
            try (InputStream body = connection.getInputStream()) {
                String json = new String(body.readAllBytes(), StandardCharsets.UTF_8);
                return Optional.of(decoder.decode(json));
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Не удалось получить или прочитать ответ API игр", exception);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    @FunctionalInterface
    public interface GameDecoder {
        Game decode(String json) throws IOException;
    }
}
