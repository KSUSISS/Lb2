package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class QueryLoader {
    private static final Logger logger = LoggerFactory.getLogger(QueryLoader.class);
    private static final Properties properties = new Properties();

    // Статический блок инициализации для загрузки SQL-запросов при первом обращении к классу
    static {
        logger.info("Инициализация QueryLoader, загрузка queries.properties...");
        try (InputStream is = QueryLoader.class.getResourceAsStream("/ru/kafpin/frostbuy/queries.properties")) {
            if (is != null) {
                // ВАЖНО: Используем InputStreamReader с кодировкой UTF-8 вместо дефолтной ISO-8859-1,
                // чтобы избежать искажения кириллицы (русских букв) в SQL-запросах.
                try (java.io.InputStreamReader reader = new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8)) {
                    properties.load(reader);
                }
                logger.info("Успешно загружено {} SQL-запросов из queries.properties", properties.size());
            } else {
                logger.error("Файл queries.properties не найден в ресурсах!");
            }
        } catch (IOException e) {
            logger.error("Ошибка при чтении queries.properties", e);
        }
    }

    /**
     * Получает SQL-запрос по его ключу из файла конфигурации.
     * @param key Уникальный идентификатор запроса (например, 'game.get_all')
     * @return Текст SQL-запроса или null, если ключ не найден
     */
    public static String get(String key) {
        String query = properties.getProperty(key);
        if (query == null) {
            logger.warn("SQL-запрос для ключа '{}' не найден в queries.properties!", key);
        } else {
            logger.trace("Получен SQL-запрос для ключа '{}': {}", key, query);
        }
        return query;
    }
}
