package ru.kafpin.frostbuy;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.time.LocalDate;
import java.util.ResourceBundle;

// Контроллер добавления/редактирования игры
public class AddGameController {

    @FXML private TextField titleField;
    @FXML private TextField priceField;
    @FXML private ChoiceBox<Genre> genreChoice;
    @FXML private TextArea descriptionArea;
    @FXML private TextField platformField;
    @FXML private TextField ageRatingField;
    @FXML private DatePicker releaseDatePicker;
    @FXML private TextField developerField;
    @FXML private TextField publisherField;
    @FXML private TextArea sysRequirementsArea;

    @FXML private ResourceBundle resources;

    private String selectedImagePath = null;
    private GameDAO gameDAO;
    private GenreDAO genreDAO;
    private Game gameToEdit = null;

    // Вспомогательный метод для получения текста локализации
    private String getLocText(String key, String defaultValue) {
        if (resources != null && resources.containsKey(key)) {
            return resources.getString(key);
        }
        return defaultValue;
    }

    // Инициализация DAO и списка жанров
    @FXML
    public void initialize() {
        gameDAO = new PostgresGameDAO(DatabaseManager.getInstance().getConnection());
        genreDAO = new PostgresGenreDAO(DatabaseManager.getInstance().getConnection());

        genreChoice.getItems().addAll(genreDAO.getAll());
        if (!genreChoice.getItems().isEmpty()) {
            genreChoice.getSelectionModel().selectFirst();
        }
    }

    // Заполнение формы данными игры для редактирования
    public void setGameToEdit(Game game) {
        this.gameToEdit = game;
        
        titleField.setText(game.getTitle());
        priceField.setText(String.valueOf(game.getPrice()));
        descriptionArea.setText(game.getDescription());
        platformField.setText(game.getPlatform());
        ageRatingField.setText(game.getAgeRating());
        releaseDatePicker.setValue(game.getReleaseDate());
        developerField.setText(game.getDeveloper());
        publisherField.setText(game.getPublisher());
        sysRequirementsArea.setText(game.getSysRequirements());
        selectedImagePath = game.getImagePath();

        if (game.getGenre() != null) {
            for (Genre g : genreChoice.getItems()) {
                if (g.getId() == game.getGenre().getId()) {
                    genreChoice.getSelectionModel().select(g);
                    break;
                }
            }
        }
    }

    // Выбор файла обложки игры
    @FXML
    public void onImageSelect() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle(getLocText("dialog.select_cover.title", "Выберите обложку игры"));
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(getLocText("label.images", "Изображения"), "*.png", "*.jpg", "*.jpeg")
        );

        Stage stage = (Stage) titleField.getScene().getWindow();
        File file = fileChooser.showOpenDialog(stage);

        if (file != null) {
            selectedImagePath = file.getAbsolutePath();
            System.out.println("Выбрана картинка: " + selectedImagePath);
        }
    }

    // Сохранение изменений в БД
    @FXML
    public void onSaveClick() {
        try {
            String title = titleField.getText();
            double price = Double.parseDouble(priceField.getText().replace(",", "."));
            String description = descriptionArea.getText();
            Genre selectedGenre = genreChoice.getValue();

            if (selectedGenre == null) {
                Alert alert = new Alert(Alert.AlertType.ERROR, getLocText("error.select_genre", "Ошибка! Пожалуйста, выберите жанр."));
                alert.showAndWait();
                return;
            }

            Game game = (gameToEdit != null) ? gameToEdit : new Game();
            game.setTitle(title);
            game.setPrice(price);
            game.setDescription(description);
            game.setGenre(selectedGenre);
            game.setImagePath(selectedImagePath);
            
            game.setPlatform(platformField.getText());
            game.setAgeRating(ageRatingField.getText());
            game.setReleaseDate(releaseDatePicker.getValue() != null ? releaseDatePicker.getValue() : LocalDate.now());
            game.setDeveloper(developerField.getText());
            game.setPublisher(publisherField.getText());
            game.setSysRequirements(sysRequirementsArea.getText());

            if (gameToEdit == null) {
                gameDAO.add(game);
            } else {
                gameDAO.update(game);
            }

            Stage stage = (Stage) titleField.getScene().getWindow();
            stage.close();

        } catch (NumberFormatException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR, getLocText("error.check_price", "Ошибка! Проверьте правильность цены."));
            alert.showAndWait();
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR, getLocText("error.save_game", "Ошибка сохранения игры: ") + e.getMessage());
            alert.showAndWait();
        }
    }
}