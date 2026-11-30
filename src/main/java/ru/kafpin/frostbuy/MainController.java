package ru.kafpin.frostbuy;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.application.Platform;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

public class MainController {

    // --- Свойства FXML (Каталог) ---
    @FXML private FlowPane gamesFlowPane;
    @FXML private TextField searchField;
    @FXML private ChoiceBox<Genre> genreFilter;

    // --- Свойства FXML (Настройки) ---
    @FXML private ChoiceBox<String> themeChoiceBox;
    @FXML private ChoiceBox<String> languageChoiceBox;

    // --- Свойства FXML (Склад и Ключи) ---
    @FXML private TextField inventorySearchField;
    @FXML private ListView<Game> inventoryGamesListView;
    @FXML private Label selectedGameTitleLabel;
    @FXML private TabPane inventoryTabPane;
    
    @FXML private TableView<DigitalKey> keysTableView;
    @FXML private TableColumn<DigitalKey, String> keyValueColumn;
    @FXML private TableColumn<DigitalKey, String> keyStatusColumn;
    
    @FXML private TextField newKeyField;
    @FXML private ChoiceBox<String> keyStatusChoiceBox;
    @FXML private ChoiceBox<String> changeStatusChoiceBox;
    
    @FXML private Spinner<Integer> physicalStockSpinner;
    @FXML private TableView<PhysicalCopy> physicalCopiesTableView;
    @FXML private TableColumn<PhysicalCopy, String> physicalPlatformColumn;
    @FXML private TableColumn<PhysicalCopy, Integer> physicalStockColumn;
    @FXML private Label editPhysicalPlatformLabel;

    // --- Свойства FXML (Заказы) ---
    @FXML private TextField orderSearchField;
    @FXML private ChoiceBox<String> orderStatusFilterChoiceBox;
    @FXML private TableView<Order> ordersTableView;
    @FXML private TableColumn<Order, Long> orderIdColumn;
    @FXML private TableColumn<Order, String> orderCustomerColumn;
    @FXML private TableColumn<Order, String> orderDateColumn;
    @FXML private TableColumn<Order, Double> orderSumColumn;
    @FXML private TableColumn<Order, String> orderStatusColumn;

    @FXML private VBox orderDetailsVBox;
    @FXML private Label customerNameLabel;
    @FXML private Label customerEmailLabel;
    @FXML private Label customerPhoneLabel;
    @FXML private Label orderPaymentLabel;
    @FXML private Label orderDeliveryLabel;
    @FXML private Label orderStatusLabel;
    @FXML private ChoiceBox<String> changeOrderStatusChoiceBox;

    @FXML private TableView<OrderItem> orderItemsTableView;
    @FXML private TableColumn<OrderItem, String> itemGameColumn;
    @FXML private TableColumn<OrderItem, String> itemFormatColumn;
    @FXML private TableColumn<OrderItem, String> itemDetailColumn;
    @FXML private TableColumn<OrderItem, Double> itemPriceColumn;
    @FXML private TableColumn<OrderItem, Integer> itemQtyColumn;
    @FXML private TableColumn<OrderItem, Double> itemCostColumn;

    // --- Свойства FXML (Статистика) ---
    @FXML private Label revenueLabel;
    @FXML private Label copiesSoldLabel;
    @FXML private Label paidOrdersLabel;
    @FXML private Label bestSellerLabel;

    // --- Локализация ---
    @FXML private ResourceBundle resources;

    // --- Сервисы и Данные ---
    private GameDAO gameDAO;
    private GenreDAO genreDAO;
    private DigitalKeyDAO digitalKeyDAO;
    private PhysicalCopyDAO physicalCopyDAO;
    private OrderDAO orderDAO;
    private StatisticsDAO statisticsDAO;
    
    private List<Game> allGames = new ArrayList<>();
    private Game selectedInventoryGame;
    private List<Order> allOrders = new ArrayList<>();
    private Order selectedOrder;

    // --- Глобальное состояние темы ---
    public static boolean globalLightTheme = false;

    private String getLocText(String key, String defaultValue) {
        if (resources != null && resources.containsKey(key)) {
            return resources.getString(key);
        }
        return defaultValue;
    }

    // --- Инициализация ---
    @FXML
    public void initialize() {
        Connection conn = DatabaseManager.getInstance().getConnection();
        gameDAO = new PostgresGameDAO(conn);
        genreDAO = new PostgresGenreDAO(conn);
        digitalKeyDAO = new PostgresDigitalKeyDAO(conn);
        physicalCopyDAO = new PostgresPhysicalCopyDAO(conn);
        orderDAO = new PostgresOrderDAO(conn);
        statisticsDAO = new PostgresStatisticsDAO(conn);

        setupFilters();
        loadGamesData();
        setupThemeSettings();
        setupLanguageSettings();
        setupInventoryTab();
        setupOrdersTab();
        loadStatistics();
    }

    // --- Настройка фильтров ---
    private void setupFilters() {
        genreFilter.getItems().clear();
        Genre allGenresOption = new Genre(-1, getLocText("genre.all", "Все жанры"));
        genreFilter.getItems().add(allGenresOption);
        try {
            genreFilter.getItems().addAll(genreDAO.getAll());
        } catch (Exception e) {
            e.printStackTrace();
        }
        genreFilter.getSelectionModel().select(allGenresOption);

        // Слушатели для мгновенной фильтрации
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        genreFilter.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> applyFilters());
    }

    // --- Загрузка данных ---
    private void loadGamesData() {
        try {
            allGames = gameDAO.getAll();
            applyFilters();
            if (inventoryGamesListView != null) {
                updateInventoryGamesListView();
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.load_data", "Не удалось загрузить данные из базы данных: ") + e.getMessage());
        }
    }

    // --- Фильтрация ---
    private void applyFilters() {
        gamesFlowPane.getChildren().clear();
        String searchText = searchField.getText().trim().toLowerCase();
        Genre selectedGenre = genreFilter.getValue();

        for (Game game : allGames) {
            // Фильтр по названию
            if (!searchText.isEmpty() && !game.getTitle().toLowerCase().contains(searchText)) {
                continue;
            }
            // Фильтр по жанру
            if (selectedGenre != null && selectedGenre.getId() != -1) {
                if (game.getGenre() == null || game.getGenre().getId() != selectedGenre.getId()) {
                    continue;
                }
            }
            gamesFlowPane.getChildren().add(createGameCard(game));
        }
    }

    // --- Сброс фильтров ---
    @FXML
    public void onClearFiltersClick() {
        searchField.clear();
        genreFilter.getSelectionModel().selectFirst();
        applyFilters();
    }

    // --- Создание карточки игры ---
    private VBox createGameCard(Game game) {
        VBox card = new VBox(10);
        card.getStyleClass().add("game-card");
        card.setPrefWidth(220);
        card.setPrefHeight(360);
        card.setPadding(new Insets(15));
        card.setAlignment(Pos.TOP_LEFT);

        // Контейнер для изображения обложки или плейсхолдера
        Parent coverNode = null;
        String imagePath = game.getImagePath();
        boolean imageLoaded = false;
        
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            try {
                java.io.File imgFile = new java.io.File(imagePath);
                if (imgFile.exists()) {
                    Image img = new Image(imgFile.toURI().toString(), 190, 140, true, true);
                    if (!img.isError()) {
                        ImageView imgView = new ImageView(img);
                        imgView.setFitWidth(190);
                        imgView.setFitHeight(140);
                        
                        // Скругляем саму картинку через маску клиппинга
                        Rectangle clip = new Rectangle(190, 140);
                        clip.setArcWidth(12);
                        clip.setArcHeight(12);
                        imgView.setClip(clip);

                        StackPane imgContainer = new StackPane(imgView);
                        imgContainer.getStyleClass().add("card-image-container");
                        imgContainer.setPrefSize(190, 140);
                        coverNode = imgContainer;
                        imageLoaded = true;
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }

        if (!imageLoaded) {
            // Красивый векторный плейсхолдер с неоновым свечением
            VBox placeholder = new VBox(5);
            placeholder.setAlignment(Pos.CENTER);
            placeholder.getStyleClass().add("card-image-placeholder");
            placeholder.setPrefSize(190, 140);

            Label iconLabel = new Label("🎮");
            iconLabel.setStyle("-fx-font-size: 36px;");

            Label textLabel = new Label("NO COVER");
            textLabel.getStyleClass().add("placeholder-text");
            textLabel.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");

            placeholder.getChildren().addAll(iconLabel, textLabel);
            coverNode = placeholder;
        }

        // Название игры
        Label titleLabel = new Label(game.getTitle());
        titleLabel.getStyleClass().add("card-title");
        titleLabel.setWrapText(true);

        // Жанр и платформа
        String genreName = game.getGenre() != null ? game.getGenre().getTitle() : getLocText("genre.none", "Нет жанра");
        Label infoLabel = new Label(genreName + " | " + game.getPlatform());
        infoLabel.getStyleClass().add("card-info");

        // Цена
        String priceFormat = getLocText("price.format", "%,.2f ₽");
        Label priceLabel = new Label(String.format(priceFormat, game.getPrice()));
        priceLabel.getStyleClass().add("card-price");

        // Кнопки управления
        Button editBtn = new Button("✏");
        editBtn.getStyleClass().add("action-button");
        editBtn.setOnAction(e -> {
            e.consume(); // Поглощаем событие клика
            onEditGameClick(game);
        });

        Button deleteBtn = new Button("🗑");
        deleteBtn.getStyleClass().add("action-button-danger");
        deleteBtn.setOnAction(e -> {
            e.consume(); // Поглощаем событие клика
            onDeleteGameClick(game);
        });

        HBox actionBox = new HBox(10, editBtn, deleteBtn);
        actionBox.setAlignment(Pos.BOTTOM_RIGHT);
        VBox.setVgrow(actionBox, javafx.scene.layout.Priority.ALWAYS);

        // Собираем карточку
        card.getChildren().addAll(coverNode, titleLabel, infoLabel, priceLabel, actionBox);

        // Обработчик открытия карточки по клику
        card.setOnMouseClicked(e -> showGameDetails(game));

        return card;
    }

    // --- Детальный просмотр игры ---
    private void showGameDetails(Game game) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("game-details-dialog.fxml"));
            loader.setResources(resources);
            Parent root = loader.load();
            applyThemeToModal(root);

            GameDetailsController controller = loader.getController();
            controller.setGame(game);

            Stage stage = new Stage();
            stage.setTitle(getLocText("dialog.game_details.title", "Детали игры: ") + game.getTitle());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.open_details", "Не удалось открыть диалог детального просмотра: ") + e.getMessage());
        }
    }

    // --- События (Добавление/Редактирование/Удаление игр) ---
    @FXML
    public void onManageGenresClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("genres-dialog.fxml"));
            loader.setResources(resources);
            Parent root = loader.load();
            applyThemeToModal(root);

            Stage stage = new Stage();
            stage.setTitle(getLocText("dialog.genres.title", "Управление жанрами"));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            setupFilters();
            loadGamesData();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.open_genres", "Не удалось открыть диалог управления жанрами: ") + e.getMessage());
        }
    }

    @FXML
    public void onAddGameClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("add-game-dialog.fxml"));
            loader.setResources(resources);
            Parent root = loader.load();
            applyThemeToModal(root);

            Stage stage = new Stage();
            stage.setTitle(getLocText("dialog.add_game.title", "Добавление новой игры"));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            loadGamesData();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.open_add", "Не удалось открыть диалог: ") + e.getMessage());
        }
    }

    private void onEditGameClick(Game game) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("add-game-dialog.fxml"));
            loader.setResources(resources);
            Parent root = loader.load();
            applyThemeToModal(root);

            AddGameController controller = loader.getController();
            controller.setGameToEdit(game);

            Stage stage = new Stage();
            stage.setTitle(getLocText("dialog.edit_game.title", "Редактирование игры"));
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            loadGamesData();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.open_edit", "Не удалось открыть диалог редактирования: ") + e.getMessage());
        }
    }

    private void onDeleteGameClick(Game game) {
        String confirmMsg = java.text.MessageFormat.format(getLocText("dialog.delete_game.confirm", "Вы действительно хотите удалить игру \"{0}\"?"), game.getTitle());
        Alert alert = new Alert(
            Alert.AlertType.CONFIRMATION,
            confirmMsg,
            ButtonType.YES,
            ButtonType.NO
        );
        alert.setTitle(getLocText("dialog.delete_game.title", "Удаление игры"));
        alert.setHeaderText(null);
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    gameDAO.delete(game.getId());
                    loadGamesData();
                } catch (Exception e) {
                    e.printStackTrace();
                    showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.delete_game", "Не удалось удалить игру: ") + e.getMessage());
                }
            }
        });
    }

    // --- Настройка темы оформления ---
    private void setupThemeSettings() {
        String darkThemeLabel = getLocText("theme.dark", "Тёмная тема (Steam/Neon)");
        String lightThemeLabel = getLocText("theme.light", "Светлая тема (Classic Light)");
        themeChoiceBox.getItems().addAll(darkThemeLabel, lightThemeLabel);
        themeChoiceBox.setValue(globalLightTheme ? lightThemeLabel : darkThemeLabel);
        
        themeChoiceBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean light = newVal != null && newVal.equals(lightThemeLabel);
            globalLightTheme = light;
            applyTheme(light);
        });

        // Применяем тему после инициализации сцены
        Platform.runLater(() -> applyTheme(globalLightTheme));
    }

    private void applyTheme(boolean light) {
        if (themeChoiceBox.getScene() != null) {
            Parent root = themeChoiceBox.getScene().getRoot();
            if (root != null) {
                if (light) {
                    if (!root.getStyleClass().contains("light-theme")) {
                        root.getStyleClass().add("light-theme");
                    }
                } else {
                    root.getStyleClass().remove("light-theme");
                }
            }
        }
    }

    public static void applyThemeToModal(Parent root) {
        if (globalLightTheme) {
            if (!root.getStyleClass().contains("light-theme")) {
                root.getStyleClass().add("light-theme");
            }
        } else {
            root.getStyleClass().remove("light-theme");
        }
    }

    // --- Настройка языка интерфейса ---
    private void setupLanguageSettings() {
        languageChoiceBox.getItems().addAll("Русский", "English", "Deutsch");
        Locale current = MainApplication.getCurrentLocale();
        if (current.getLanguage().equals("ru")) {
            languageChoiceBox.setValue("Русский");
        } else if (current.getLanguage().equals("de")) {
            languageChoiceBox.setValue("Deutsch");
        } else {
            languageChoiceBox.setValue("English");
        }

        languageChoiceBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            Locale nextLocale;
            if ("Русский".equals(newVal)) {
                nextLocale = new Locale("ru");
            } else if ("Deutsch".equals(newVal)) {
                nextLocale = new Locale("de");
            } else {
                nextLocale = new Locale("en");
            }

            if (!nextLocale.getLanguage().equals(MainApplication.getCurrentLocale().getLanguage())) {
                MainApplication.setCurrentLocale(nextLocale);
                reloadInterface(nextLocale);
            }
        });
    }

    private void reloadInterface(Locale locale) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("main-view.fxml"));
            ResourceBundle newBundle = ResourceBundle.getBundle("ru.kafpin.frostbuy.main", locale);
            loader.setResources(newBundle);
            Parent root = loader.load();
            applyThemeToModal(root);
            languageChoiceBox.getScene().setRoot(root);
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to reload language interface: " + e.getMessage());
        }
    }

    // --- Выход из системы ---
    @FXML
    public void onLogoutClick() {
        Stage currentStage = (Stage) themeChoiceBox.getScene().getWindow();
        currentStage.close();
        DatabaseManager.getInstance().closeConnection();
        Platform.runLater(() -> {
            try {
                new MainApplication().start(new Stage());
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type, content);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    // --- Настройка вкладки Склад и Ключи ---
    private void setupInventoryTab() {
        keyValueColumn.setCellValueFactory(new PropertyValueFactory<>("keyValue"));
        
        // Локализуем статус ключа при выводе в таблицу на лету
        keyStatusColumn.setCellValueFactory(cellData -> {
            String status = cellData.getValue().getStatus();
            return new javafx.beans.property.SimpleStringProperty(localizeKeyStatus(status));
        });

        // Константные статусы для ключей в БД
        List<String> statuses = List.of("свободен", "продан", "зарезервирован");
        
        // ВАЖНО: Используем StringConverter, чтобы отображать статусы на текущем языке пользователя,
        // но сохранять их внутреннее представление (свободен/продан/зарезервирован) для корректных запросов к БД.
        keyStatusChoiceBox.setConverter(new javafx.util.StringConverter<String>() {
            @Override
            public String toString(String object) {
                return localizeKeyStatus(object);
            }
            @Override
            public String fromString(String string) {
                return string;
            }
        });
        keyStatusChoiceBox.getItems().setAll(statuses);
        keyStatusChoiceBox.setValue("свободен");
        
        changeStatusChoiceBox.setConverter(new javafx.util.StringConverter<String>() {
            @Override
            public String toString(String object) {
                return localizeKeyStatus(object);
            }
            @Override
            public String fromString(String string) {
                return string;
            }
        });
        changeStatusChoiceBox.getItems().setAll(statuses);
        changeStatusChoiceBox.setValue("свободен");

        physicalStockSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 10000, 0));

        // Настройка таблицы физических копий
        physicalPlatformColumn.setCellValueFactory(new PropertyValueFactory<>("platform"));
        physicalStockColumn.setCellValueFactory(new PropertyValueFactory<>("stockCount"));

        physicalCopiesTableView.getSelectionModel().selectedItemProperty().addListener((obs, oldCopy, newCopy) -> {
            if (newCopy != null) {
                editPhysicalPlatformLabel.setText(getLocText("column.platform", "Платформа") + ": " + newCopy.getPlatform());
                physicalStockSpinner.getValueFactory().setValue(newCopy.getStockCount());
            } else {
                editPhysicalPlatformLabel.setText(getLocText("label.platform_not_selected", "Платформа: не выбрана"));
                physicalStockSpinner.getValueFactory().setValue(0);
            }
        });

        inventoryGamesListView.getSelectionModel().selectedItemProperty().addListener((obs, oldGame, newGame) -> {
            if (newGame != null) {
                selectInventoryGame(newGame);
            } else {
                deselectInventoryGame();
            }
        });

        inventorySearchField.textProperty().addListener((obs, oldVal, newVal) -> {
            updateInventoryGamesListView();
        });

        updateInventoryGamesListView();
    }

    private void updateInventoryGamesListView() {
        String query = inventorySearchField.getText().trim().toLowerCase();
        List<Game> filtered = new ArrayList<>();
        for (Game g : allGames) {
            if (query.isEmpty() || g.getTitle().toLowerCase().contains(query)) {
                filtered.add(g);
            }
        }
        inventoryGamesListView.getItems().setAll(filtered);
    }

    private void selectInventoryGame(Game game) {
        selectedInventoryGame = game;
        selectedGameTitleLabel.setText(game.getTitle());
        inventoryTabPane.setVisible(true);
        loadSelectedGameInventory();
    }

    private void deselectInventoryGame() {
        selectedInventoryGame = null;
        selectedGameTitleLabel.setText(getLocText("label.select_game", "Выберите игру из списка слева"));
        inventoryTabPane.setVisible(false);
    }

    private void loadSelectedGameInventory() {
        if (selectedInventoryGame == null) return;
        
        List<DigitalKey> keys = digitalKeyDAO.getKeysByGameId(selectedInventoryGame.getId());
        keysTableView.getItems().setAll(keys);

        List<PhysicalCopy> copies = physicalCopyDAO.getCopiesByGameId(selectedInventoryGame.getId());
        String platformStr = selectedInventoryGame.getPlatform();
        List<PhysicalCopy> displayList = new ArrayList<>();
        if (platformStr != null && !platformStr.trim().isEmpty()) {
            String[] platforms = platformStr.split(",\\s*");
            for (String platform : platforms) {
                platform = platform.trim();
                if (platform.isEmpty()) continue;
                
                PhysicalCopy foundCopy = null;
                for (PhysicalCopy copy : copies) {
                    if (platform.equalsIgnoreCase(copy.getPlatform())) {
                        foundCopy = copy;
                        break;
                    }
                }
                if (foundCopy != null) {
                    displayList.add(foundCopy);
                } else {
                    displayList.add(new PhysicalCopy(null, selectedInventoryGame.getId(), platform, 0));
                }
            }
        }
        
        physicalCopiesTableView.getItems().setAll(displayList);
        
        if (!displayList.isEmpty()) {
            physicalCopiesTableView.getSelectionModel().select(0);
        } else {
            editPhysicalPlatformLabel.setText(getLocText("label.platform_not_selected", "Платформа: не выбрана"));
            physicalStockSpinner.getValueFactory().setValue(0);
        }
    }

    @FXML
    private void onAddKeyClick() {
        if (selectedInventoryGame == null) return;
        String keyVal = newKeyField.getText().trim();
        if (keyVal.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Внимание"), getLocText("dialog.login.error_empty", "Поле не должно быть пустым!"));
            return;
        }
        String status = keyStatusChoiceBox.getValue();
        try {
            DigitalKey key = new DigitalKey(null, selectedInventoryGame.getId(), keyVal, status);
            digitalKeyDAO.add(key);
            newKeyField.clear();
            loadSelectedGameInventory();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.add_key", "Не удалось добавить ключ: ") + e.getMessage());
        }
    }

    @FXML
    private void onDeleteKeyClick() {
        DigitalKey selectedKey = keysTableView.getSelectionModel().getSelectedItem();
        if (selectedKey == null) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Внимание"), getLocText("error.update_status", "Пожалуйста, выберите ключ из таблицы для изменения его статуса!"));
            return;
        }
        Alert confirm = new Alert(
            Alert.AlertType.CONFIRMATION,
            getLocText("dialog.delete_key.confirm", "Вы действительно хотите удалить этот цифровой ключ?"),
            ButtonType.YES,
            ButtonType.NO
        );
        confirm.setTitle(getLocText("dialog.delete_key.title", "Подтверждение удаления"));
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    digitalKeyDAO.delete(selectedKey.getId());
                    loadSelectedGameInventory();
                } catch (Exception e) {
                    e.printStackTrace();
                    showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.delete_key", "Не удалось удалить ключ: ") + e.getMessage());
                }
            }
        });
    }

    @FXML
    private void onChangeStatusClick() {
        DigitalKey selectedKey = keysTableView.getSelectionModel().getSelectedItem();
        if (selectedKey == null) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Внимание"), getLocText("error.update_status", "Пожалуйста, выберите ключ из таблицы для изменения его статуса!"));
            return;
        }
        String newStatus = changeStatusChoiceBox.getValue();
        try {
            digitalKeyDAO.updateStatus(selectedKey.getId(), newStatus);
            loadSelectedGameInventory();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.update_status", "Не удалось обновить статус ключа: ") + e.getMessage());
        }
    }

    @FXML
    private void onSaveStockClick() {
        if (selectedInventoryGame == null) return;
        PhysicalCopy selectedCopy = physicalCopiesTableView.getSelectionModel().getSelectedItem();
        if (selectedCopy == null) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Внимание"), getLocText("error.select_platform", "Пожалуйста, выберите платформу из таблицы!"));
            return;
        }
        int count = physicalStockSpinner.getValue();
        try {
            selectedCopy.setStockCount(count);
            physicalCopyDAO.saveOrUpdate(selectedCopy);
            
            showAlert(Alert.AlertType.INFORMATION, getLocText("alert.success", "Успех"), getLocText("success.save_stock", "Остатки дисков на складе успешно сохранены!"));
            loadSelectedGameInventory();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.save_stock", "Не удалось сохранить остатки дисков: ") + e.getMessage());
        }
    }

    // --- Методы вкладки Заказы ---
    private void setupOrdersTab() {
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        orderCustomerColumn.setCellValueFactory(new PropertyValueFactory<>("customerName"));
        
        orderDateColumn.setCellValueFactory(cellData -> {
            LocalDateTime dt = cellData.getValue().getOrderDate();
            if (dt != null) {
                return new javafx.beans.property.SimpleStringProperty(
                    dt.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                );
            }
            return new javafx.beans.property.SimpleStringProperty("");
        });
        
        orderSumColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        
        // Локализуем статус заказа при выводе в таблицу на лету
        orderStatusColumn.setCellValueFactory(cellData -> {
            String status = cellData.getValue().getStatus();
            return new javafx.beans.property.SimpleStringProperty(localizeOrderStatus(status));
        });

        itemGameColumn.setCellValueFactory(new PropertyValueFactory<>("gameTitle"));
        
        // Локализуем формат игры (Цифровой / Физический) на лету
        itemFormatColumn.setCellValueFactory(cellData -> {
            String type = cellData.getValue().getItemType();
            if ("цифровой".equalsIgnoreCase(type)) {
                return new javafx.beans.property.SimpleStringProperty(getLocText("format.digital", "Цифровой"));
            } else if ("физический".equalsIgnoreCase(type)) {
                return new javafx.beans.property.SimpleStringProperty(getLocText("format.physical", "Физический"));
            }
            return new javafx.beans.property.SimpleStringProperty(type);
        });
        
        itemDetailColumn.setCellValueFactory(cellData -> {
            OrderItem item = cellData.getValue();
            if ("цифровой".equalsIgnoreCase(item.getItemType())) {
                String key = item.getAssignedKeyValue();
                return new javafx.beans.property.SimpleStringProperty(key != null ? key : getLocText("key.not_assigned", "Ключ не назначен"));
            } else {
                return new javafx.beans.property.SimpleStringProperty(item.getPlatform() != null ? item.getPlatform() : "");
            }
        });
        
        itemPriceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        itemQtyColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        itemCostColumn.setCellValueFactory(new PropertyValueFactory<>("cost"));

        // ВАЖНО: Используем StringConverter, чтобы отображать статусы фильтров на текущем языке пользователя,
        // но сохранять их внутреннее представление (Все/новый/оплачен/собирается/выполнен) для корректных фильтров и запросов к БД.
        orderStatusFilterChoiceBox.setConverter(new javafx.util.StringConverter<String>() {
            @Override
            public String toString(String object) {
                if ("Все".equals(object)) return getLocText("status.all", "Все");
                return localizeOrderStatus(object);
            }
            @Override
            public String fromString(String string) {
                return string;
            }
        });
        orderStatusFilterChoiceBox.getItems().setAll("Все", "новый", "оплачен", "собирается", "выполнен");
        orderStatusFilterChoiceBox.setValue("Все");

        changeOrderStatusChoiceBox.setConverter(new javafx.util.StringConverter<String>() {
            @Override
            public String toString(String object) {
                return localizeOrderStatus(object);
            }
            @Override
            public String fromString(String string) {
                return string;
            }
        });
        changeOrderStatusChoiceBox.getItems().setAll("новый", "оплачен", "собирается", "выполнен");

        ordersTableView.getSelectionModel().selectedItemProperty().addListener((obs, oldOrder, newOrder) -> {
            if (newOrder != null) {
                selectOrder(newOrder);
            } else {
                deselectOrder();
            }
        });

        orderSearchField.textProperty().addListener((obs, oldVal, newVal) -> applyOrderFilters());
        orderStatusFilterChoiceBox.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> applyOrderFilters());

        loadOrdersData();
    }

    private void loadOrdersData() {
        try {
            allOrders = orderDAO.getAllOrders();
            applyOrderFilters();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.load_orders", "Не удалось загрузить данные заказов: ") + e.getMessage());
        }
    }

    private void applyOrderFilters() {
        String search = orderSearchField.getText().trim().toLowerCase();
        String statusFilter = orderStatusFilterChoiceBox.getValue();
        List<Order> filtered = new ArrayList<>();
        for (Order o : allOrders) {
            boolean matchesSearch = search.isEmpty() || 
                                    (o.getCustomerName() != null && o.getCustomerName().toLowerCase().contains(search));
            boolean matchesStatus = "Все".equals(statusFilter) || 
                                    (o.getStatus() != null && o.getStatus().equalsIgnoreCase(statusFilter));
            if (matchesSearch && matchesStatus) {
                filtered.add(o);
            }
        }
        ordersTableView.getItems().setAll(filtered);
    }

    private void selectOrder(Order order) {
        selectedOrder = order;
        Customer customer = orderDAO.getCustomerById(order.getCustomerId());
        if (customer != null) {
            customerNameLabel.setText(customer.getFullName());
            customerEmailLabel.setText("Email: " + (customer.getEmail() != null ? customer.getEmail() : getLocText("label.not_specified_male", "не указан")));
            customerPhoneLabel.setText(getLocText("label.phone", "Тел: ") + (customer.getPhone() != null ? customer.getPhone() : getLocText("label.not_specified_male", "не указан")));
        } else {
            customerNameLabel.setText(getLocText("label.unknown_customer", "Неизвестный покупатель"));
            customerEmailLabel.setText("Email: -");
            customerPhoneLabel.setText(getLocText("label.phone", "Тел: ") + "-");
        }

        orderPaymentLabel.setText(getLocText("label.payment", "Оплата: ") + translatePaymentMethod(order.getPaymentMethod()));
        orderDeliveryLabel.setText(getLocText("label.delivery", "Доставка: ") + translateDeliveryMethod(order.getDeliveryMethod()));
        orderStatusLabel.setText(getLocText("label.status_colon", "Статус: ") + localizeOrderStatus(order.getStatus()));
        
        if ("новый".equalsIgnoreCase(order.getStatus())) {
            orderStatusLabel.setStyle("-fx-text-fill: #ff9f43; -fx-font-weight: bold;");
        } else if ("оплачен".equalsIgnoreCase(order.getStatus())) {
            orderStatusLabel.setStyle("-fx-text-fill: #00d2d3; -fx-font-weight: bold;");
        } else if ("собирается".equalsIgnoreCase(order.getStatus())) {
            orderStatusLabel.setStyle("-fx-text-fill: #54a0ff; -fx-font-weight: bold;");
        } else if ("выполнен".equalsIgnoreCase(order.getStatus())) {
            orderStatusLabel.setStyle("-fx-text-fill: #1dd1a1; -fx-font-weight: bold;");
        }

        changeOrderStatusChoiceBox.setValue(order.getStatus());

        List<OrderItem> items = orderDAO.getOrderItemsByOrderId(order.getId());
        orderItemsTableView.getItems().setAll(items);

        orderDetailsVBox.setVisible(true);
    }

    private void deselectOrder() {
        selectedOrder = null;
        orderDetailsVBox.setVisible(false);
    }

    @FXML
    private void onApplyOrderStatusClick() {
        if (selectedOrder == null) return;
        String newStatus = changeOrderStatusChoiceBox.getValue();
        if (newStatus == null || newStatus.equalsIgnoreCase(selectedOrder.getStatus())) {
            return;
        }

        try {
            if ("оплачен".equalsIgnoreCase(newStatus)) {
                orderDAO.confirmOrderPayment(selectedOrder.getId());
                showAlert(Alert.AlertType.INFORMATION, getLocText("alert.success", "Успех"), getLocText("success.order_paid", "Заказ успешно оплачен! Назначены цифровые ключи и списаны остатки на складе."));
            } else {
                orderDAO.updateOrderStatus(selectedOrder.getId(), newStatus);
                showAlert(Alert.AlertType.INFORMATION, getLocText("alert.success", "Успех"), java.text.MessageFormat.format(getLocText("success.order_status_updated", "Статус заказа успешно обновлен на ''{0}''. "), newStatus));
            }
            
            loadOrdersData();
            
            for (Order o : allOrders) {
                if (o.getId().equals(selectedOrder.getId())) {
                    ordersTableView.getSelectionModel().select(o);
                    break;
                }
            }

            if (selectedInventoryGame != null) {
                loadSelectedGameInventory();
            }
            
            loadStatistics();
            
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), 
                getLocText("error.order_status_update", "Не удалось обновить статус заказа:\n") + e.getMessage());
        }
    }

    private void loadStatistics() {
        try {
            double revenue = statisticsDAO.getTotalRevenue();
            int copiesSold = statisticsDAO.getTotalCopiesSold();
            int paidOrders = statisticsDAO.getPaidOrdersCount();
            String bestSeller = statisticsDAO.getBestSellingGame();

            String priceFormat = getLocText("price.format", "%,.2f ₽");
            revenueLabel.setText(String.format(priceFormat, revenue));
            copiesSoldLabel.setText(copiesSold + getLocText("unit.pcs", " шт."));
            paidOrdersLabel.setText(String.valueOf(paidOrders));
            
            if (bestSeller == null || !bestSeller.contains(";")) {
                bestSellerLabel.setText(getLocText("stats.no_sales", "Нет продаж"));
            } else {
                String[] parts = bestSeller.split(";");
                if (parts.length >= 2) {
                    bestSellerLabel.setText(parts[0] + " (" + parts[1] + getLocText("unit.pcs", " шт.") + ")");
                } else {
                    bestSellerLabel.setText(bestSeller);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.load_stats", "Не удалось загрузить данные статистики: ") + e.getMessage());
        }
    }

    private String localizeOrderStatus(String status) {
        if (status == null) return "";
        if ("новый".equalsIgnoreCase(status)) return getLocText("status.order.new", "Новый");
        if ("оплачен".equalsIgnoreCase(status)) return getLocText("status.order.paid", "Оплачен");
        if ("собирается".equalsIgnoreCase(status)) return getLocText("status.order.packing", "Собирается");
        if ("выполнен".equalsIgnoreCase(status)) return getLocText("status.order.completed", "Выполнен");
        return status;
    }

    private String localizeKeyStatus(String status) {
        if (status == null) return "";
        if ("свободен".equalsIgnoreCase(status)) return getLocText("status.key.free", "Свободен");
        if ("продан".equalsIgnoreCase(status)) return getLocText("status.key.sold", "Продан");
        if ("зарезервирован".equalsIgnoreCase(status)) return getLocText("status.key.reserved", "Зарезервирован");
        return status;
    }

    private String translatePaymentMethod(String method) {
        if (method == null) return getLocText("label.not_specified_female", "не указана");
        if ("картой".equalsIgnoreCase(method)) return getLocText("payment.card", "Картой");
        if ("наличными".equalsIgnoreCase(method)) return getLocText("payment.cash", "Наличными");
        return method;
    }

    private String translateDeliveryMethod(String method) {
        if (method == null) return getLocText("label.not_specified_female", "не указана");
        if ("самовывоз".equalsIgnoreCase(method)) return getLocText("delivery.pickup", "Самовывоз");
        if ("курьером".equalsIgnoreCase(method)) return getLocText("delivery.courier", "Курьером");
        return method;
    }
}