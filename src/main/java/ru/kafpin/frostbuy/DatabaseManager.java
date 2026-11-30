package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.kafpin.frostbuy.dao.ApiGameDAO;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Подключение к базе и каталогу игр текущего сеанса.
public class DatabaseManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);
    private static DatabaseManager instance;
    private Connection connection;
    private ApiGameDAO apiGameDAO;
    private String dbUrl;
    private final boolean postgres = "postgres".equalsIgnoreCase(System.getProperty("frostbuy.db"));

    // Конструктор: загрузка настроек из properties
    private DatabaseManager() {
        if (!postgres) {
            dbUrl = System.getProperty("frostbuy.h2.url", "jdbc:h2:tcp://127.0.0.1:9097/mem:frostbuy");
            return;
        }
        logger.info("Инициализация DatabaseManager, загрузка database.properties...");
        Properties properties = new Properties();
        try (InputStream is = DatabaseManager.class.getResourceAsStream("/ru/kafpin/frostbuy/database.properties")) {
            if (is != null) {
                properties.load(is);
                String baseUrl = properties.getProperty("db.url", "jdbc:postgresql://localhost:5433/");
                String dbName = properties.getProperty("db.name", "frostbuy");
                dbUrl = baseUrl + dbName;
                logger.info("Сконфигурирован URL базы данных: {}", dbUrl);
            } else {
                logger.error("Файл database.properties не найден в ресурсах!");
                dbUrl = "jdbc:postgresql://localhost:5433/frostbuy";
            }
        } catch (IOException e) {
            logger.error("Ошибка при чтении database.properties", e);
            dbUrl = "jdbc:postgresql://localhost:5433/frostbuy";
        }
    }

    // Получение инстанса менеджера
    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    // Инициализация подключения к БД
    public boolean initConnection(String user, String password) throws SQLException {
        logger.info("Попытка подключения к базе данных под пользователем: {}", user);
        try {
            Class.forName(postgres ? "org.postgresql.Driver" : "org.h2.Driver");
            ApiGameDAO games = postgres ? null : new ApiGameDAO(URI.create(System.getProperty(
                    "frostbuy.games.url", "http://127.0.0.1:8088/api/games")));
            Connection opened = DriverManager.getConnection(dbUrl, user, password);
            connection = opened;
            apiGameDAO = games;
            logger.info("Подключение к БД успешно установлено для пользователя: {}", user);
            return true;
        } catch (ClassNotFoundException e) {
            throw new SQLException("Драйвер базы данных не найден", e);
        } catch (SQLException e) {
            logger.error("Ошибка подключения к БД: {}", e.getMessage());
            throw e;
        }
    }

    // Предоставление соединения с БД
    public Connection getConnection() {
        if (connection == null) {
            logger.warn("Запрошено соединение с БД, но оно не инициализировано!");
        }
        return connection;
    }

    ApiGameDAO getApiGameDAO(Connection connection) {
        return this.connection == connection ? apiGameDAO : null;
    }

    // Закрытие соединения с БД
    public void closeConnection() {
        if (connection != null) {
            try {
                connection.close();
                logger.info("Соединение с БД успешно закрыто");
            } catch (SQLException e) {
                logger.error("Ошибка при закрытии соединения с БД", e);
            } finally {
                connection = null;
                apiGameDAO = null;
            }
        }
    }
}
