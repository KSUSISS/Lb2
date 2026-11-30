package ru.kafpin.frostbuy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

// Класс-менеджер для подключения к PostgreSQL
public class DatabaseManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);
    private static DatabaseManager instance;
    private Connection connection;
    private String dbUrl;

    // Конструктор: загрузка настроек из properties
    private DatabaseManager() {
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
            Class.forName("org.postgresql.Driver");
            connection = DriverManager.getConnection(dbUrl, user, password);
            logger.info("Подключение к БД успешно установлено для пользователя: {}", user);
            return true;
        } catch (ClassNotFoundException e) {
            logger.error("Драйвер PostgreSQL не найден!", e);
            throw new SQLException("Драйвер PostgreSQL не найден", e);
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
            }
        }
    }
}