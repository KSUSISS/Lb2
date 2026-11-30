package ru.kafpin.frostbuy;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.util.Locale;
import java.util.ResourceBundle;

// Диалог авторизации (выбор языка и ввод учетных данных БД)
public class LoginDialog {
    
    // Класс-контейнер для учетных данных
    public static class Credentials {
        public final String username;
        public final String password;
        public final Locale locale;
        public final boolean cancelled;

        public Credentials(String username, String password, Locale locale, boolean cancelled) {
            this.username = username;
            this.password = password;
            this.locale = locale;
            this.cancelled = cancelled;
        }
    }

    private Credentials result = new Credentials(null, null, null, true);
    private Locale currentLocale;
    private ResourceBundle bundle;

    public LoginDialog(Locale defaultLocale) {
        this.currentLocale = defaultLocale;
        loadBundle();
    }

    // Загрузка бандла локализации
    private void loadBundle() {
        this.bundle = ResourceBundle.getBundle("ru.kafpin.frostbuy.main", currentLocale);
    }

    // Показ диалогового окна авторизации
    public Credentials showAndWait() {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(bundle.getString("dialog.login.title"));
        stage.setResizable(false);

        VBox root = new VBox(20);
        root.setPadding(new Insets(25));
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("root");

        // Title/Header Label
        Label headerLabel = new Label(bundle.getString("dialog.login.header"));
        headerLabel.getStyleClass().add("logo-text");
        headerLabel.setStyle("-fx-font-size: 20px; -fx-padding: 0 0 10 0;");

        // Grid for inputs
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(15);
        grid.setAlignment(Pos.CENTER);

        Label lblUser = new Label(bundle.getString("dialog.login.username"));
        lblUser.setStyle("-fx-text-fill: #c7d5e0;");
        TextField txtUser = new TextField("postgres");
        txtUser.setStyle("-fx-background-color: #0d1b2a; -fx-text-fill: white; -fx-border-color: #415a77; -fx-border-radius: 4; -fx-background-radius: 4;");

        Label lblPass = new Label(bundle.getString("dialog.login.password"));
        lblPass.setStyle("-fx-text-fill: #c7d5e0;");
        PasswordField txtPass = new PasswordField();
        txtPass.setText("1234"); // default helper for convenience
        txtPass.setStyle("-fx-background-color: #0d1b2a; -fx-text-fill: white; -fx-border-color: #415a77; -fx-border-radius: 4; -fx-background-radius: 4;");

        Label lblLang = new Label(bundle.getString("label.language"));
        lblLang.setStyle("-fx-text-fill: #c7d5e0;");
        ChoiceBox<String> cbLang = new ChoiceBox<>();
        cbLang.getItems().addAll("Русский", "English", "Deutsch");
        if (currentLocale.getLanguage().equals("ru")) {
            cbLang.setValue("Русский");
        } else if (currentLocale.getLanguage().equals("de")) {
            cbLang.setValue("Deutsch");
        } else {
            cbLang.setValue("English");
        }
        cbLang.setStyle("-fx-background-color: #0d1b2a; -fx-text-base-color: white; -fx-border-color: #415a77; -fx-border-radius: 4;");

        grid.add(lblUser, 0, 0);
        grid.add(txtUser, 1, 0);
        grid.add(lblPass, 0, 1);
        grid.add(txtPass, 1, 1);
        grid.add(lblLang, 0, 2);
        grid.add(cbLang, 1, 2);

        // Buttons
        Button btnLogin = new Button(bundle.getString("dialog.login.btn_login"));
        btnLogin.setDefaultButton(true);
        btnLogin.setPrefWidth(100);

        Button btnCancel = new Button(bundle.getString("dialog.login.btn_cancel"));
        btnCancel.setCancelButton(true);
        btnCancel.setPrefWidth(100);
        btnCancel.setStyle("-fx-background-color: #415a77; -fx-text-fill: white;");

        // Reacting to language switch in dialog
        cbLang.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if ("Русский".equals(newVal)) {
                currentLocale = new Locale("ru");
            } else if ("Deutsch".equals(newVal)) {
                currentLocale = new Locale("de");
            } else {
                currentLocale = new Locale("en");
            }
            loadBundle();
            // Refresh dialog strings dynamically
            stage.setTitle(bundle.getString("dialog.login.title"));
            headerLabel.setText(bundle.getString("dialog.login.header"));
            lblUser.setText(bundle.getString("dialog.login.username"));
            lblPass.setText(bundle.getString("dialog.login.password"));
            lblLang.setText(bundle.getString("label.language"));
            btnLogin.setText(bundle.getString("dialog.login.btn_login"));
            btnCancel.setText(bundle.getString("dialog.login.btn_cancel"));
        });

        // Event handling
        btnLogin.setOnAction(e -> {
            String username = txtUser.getText().trim();
            String password = txtPass.getText();
            if (username.isEmpty()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle(bundle.getString("dialog.login.title"));
                alert.setHeaderText(null);
                alert.setContentText(bundle.getString("dialog.login.error_empty"));
                alert.showAndWait();
                return;
            }
            result = new Credentials(username, password, currentLocale, false);
            stage.close();
        });

        btnCancel.setOnAction(e -> {
            result = new Credentials(null, null, currentLocale, true);
            stage.close();
        });

        HBox buttonsBox = new HBox(15, btnLogin, btnCancel);
        buttonsBox.setAlignment(Pos.CENTER);
        buttonsBox.setPadding(new Insets(10, 0, 0, 0));

        root.getChildren().addAll(headerLabel, grid, buttonsBox);

        Scene scene = new Scene(root, 360, 280);
        // Load stylesheet
        String cssPath = getClass().getResource("style.css").toExternalForm();
        scene.getStylesheets().add(cssPath);

        stage.setScene(scene);
        stage.showAndWait();

        return result;
    }
}
