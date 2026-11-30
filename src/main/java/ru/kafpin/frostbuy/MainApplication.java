package ru.kafpin.frostbuy;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Locale;
import java.util.ResourceBundle;

public class MainApplication extends Application {
    private static final Logger logger = LoggerFactory.getLogger(MainApplication.class);
    private static Locale currentLocale = new Locale("ru");

    public static Locale getCurrentLocale() {
        return currentLocale;
    }

    public static void setCurrentLocale(Locale locale) {
        currentLocale = locale;
    }

    @Override
    public void start(Stage stage) {
        logger.info("Запуск приложения FrostBuy...");

        boolean authenticated = false;
        DatabaseManager dbManager = DatabaseManager.getInstance();

        // --- ЦИКЛ АВТОРИЗАЦИИ (Authentication Loop) ---
        // Запрашивает логин/пароль у пользователя с помощью LoginDialog.
        // Выполняет попытку подключения к PostgreSQL. Повторяется, пока соединение не будет успешно установлено или пользователь не отменит вход.
        while (!authenticated) {
            LoginDialog loginDialog = new LoginDialog(currentLocale);
            LoginDialog.Credentials creds = loginDialog.showAndWait();

            // Если вход был отменен (кнопка Отмена или закрытие диалога), завершаем работу приложения
            if (creds.cancelled) {
                logger.info("Пользователь отменил вход. Завершение работы.");
                Platform.exit();
                System.exit(0);
                return;
            }

            currentLocale = creds.locale;
            ResourceBundle bundle = ResourceBundle.getBundle("ru.kafpin.frostbuy.main", currentLocale);

            try {
                // Инициализируем соединение с БД с переданными учетными данными
                dbManager.initConnection(creds.username, creds.password);
                authenticated = true;
                logger.info("Успешная авторизация под пользователем: {}", creds.username);
            } catch (SQLException e) {
                logger.error("Не удалось подключиться к базе данных под пользователем {}", creds.username, e);
                
                // Отображаем окно с ошибкой подключения (с поддержкой текущей локализации)
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle(bundle.getString("dialog.login.error_connect_title"));
                alert.setHeaderText(bundle.getString("dialog.login.error_connect_header"));
                alert.setContentText(bundle.getString("dialog.login.error_connect_content") + "\n\nDetails: " + e.getMessage());
                try {
                    String cssPath = getClass().getResource("style.css").toExternalForm();
                    alert.getDialogPane().getStylesheets().add(cssPath);
                    alert.getDialogPane().getStyleClass().add("root");
                } catch (Exception ex) {
                    logger.warn("Не удалось применить стили к предупреждению", ex);
                }
                alert.showAndWait();
            }
        }

        // --- ЗАПУСК ГЛАВНОГО ИНТЕРФЕЙСА (Main UI Load) ---
        try {
            // Загружаем основной интерфейс, передавая выбранный пользователем ResourceBundle для мультиязычности
            ResourceBundle bundle = ResourceBundle.getBundle("ru.kafpin.frostbuy.main", currentLocale);
            FXMLLoader fxmlLoader = new FXMLLoader(MainApplication.class.getResource("main-view.fxml"));
            fxmlLoader.setResources(bundle);
            
            Scene scene = new Scene(fxmlLoader.load(), 1200, 800);
            stage.setTitle(bundle.getString("logo.text"));
            stage.setScene(scene);
            
            // --- ЗАВЕРШЕНИЕ РАБОТЫ (Graceful Shutdown) ---
            // ВАЖНО: Когда пользователь нажимает кнопку закрытия окна ('X' или Alt+F4),
            // мы явно освобождаем соединение с БД, завершаем платформу JavaFX и принудительно останавливаем JVM (System.exit(0)),
            // чтобы фоновые потоки логгера (Logback) и драйвера БД не мешали процессу полностью закрыться.
            stage.setOnCloseRequest(event -> {
                logger.info("Закрытие главного окна, освобождение ресурсов...");
                dbManager.closeConnection();
                logger.info("Завершение процесса JVM.");
                Platform.exit();
                System.exit(0);
            });

            stage.show();
            logger.info("Главный интерфейс успешно запущен.");
        } catch (IOException e) {
            logger.error("Критическая ошибка при загрузке main-view.fxml", e);
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Critical Error");
            alert.setHeaderText("Failed to load application layout");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
            Platform.exit();
        }
    }

    public static void main(String[] args) {
        launch();
    }
}