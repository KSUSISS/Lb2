package ru.kafpin.frostbuy;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import java.util.List;
import java.util.ResourceBundle;

// Контроллер управления жанрами
public class GenresController {

    @FXML private ListView<Genre> genresListView;
    @FXML private TextField genreNameField;
    @FXML private Button addBtn;
    @FXML private Button saveBtn;
    @FXML private Button deleteBtn;

    @FXML private ResourceBundle resources;

    private GenreDAO genreDAO;

    // Получение текста локализации
    private String getLocText(String key, String defaultValue) {
        if (resources != null && resources.containsKey(key)) {
            return resources.getString(key);
        }
        return defaultValue;
    }

    // Инициализация контроллера и слушателей UI
    @FXML
    public void initialize() {
        genreDAO = new PostgresGenreDAO(DatabaseManager.getInstance().getConnection());

        loadGenres();

        genresListView.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) {
                genreNameField.setText(newSelection.getTitle());
                saveBtn.setDisable(false);
            } else {
                genreNameField.clear();
                saveBtn.setDisable(true);
            }
        });
    }

    // Загрузка всех жанров в ListView
    private void loadGenres() {
        try {
            List<Genre> genres = genreDAO.getAll();
            genresListView.setItems(FXCollections.observableArrayList(genres));
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("alert.error", "Ошибка"), getLocText("error.load_genres", "Не удалось загрузить список жанров: ") + e.getMessage());
        }
    }

    // Добавление жанра
    @FXML
    public void onAddClick() {
        String title = genreNameField.getText().trim();
        if (title.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Предупреждение"), getLocText("warning.empty_genre", "Название жанра не может быть пустым."));
            return;
        }

        try {
            Genre genre = new Genre();
            genre.setTitle(title);
            genreDAO.add(genre);

            genreNameField.clear();
            loadGenres();
            genresListView.getSelectionModel().clearSelection();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("error.add_genre", "Ошибка добавления"), e.getMessage());
        }
    }

    // Сохранение изменений в названии жанра
    @FXML
    public void onSaveClick() {
        Genre selectedGenre = genresListView.getSelectionModel().getSelectedItem();
        if (selectedGenre == null) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Предупреждение"), getLocText("warning.select_genre_edit", "Выберите жанр для изменения."));
            return;
        }

        String title = genreNameField.getText().trim();
        if (title.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Предупреждение"), getLocText("warning.empty_genre", "Название жанра не может быть пустым."));
            return;
        }

        try {
            selectedGenre.setTitle(title);
            genreDAO.update(selectedGenre);

            genreNameField.clear();
            loadGenres();
            genresListView.getSelectionModel().clearSelection();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, getLocText("error.edit_genre", "Ошибка изменения"), e.getMessage());
        }
    }

    // Удаление выбранного жанра
    @FXML
    public void onDeleteClick() {
        Genre selectedGenre = genresListView.getSelectionModel().getSelectedItem();
        if (selectedGenre == null) {
            showAlert(Alert.AlertType.WARNING, getLocText("alert.warning", "Предупреждение"), getLocText("warning.select_genre_delete", "Выберите жанр для удаления."));
            return;
        }

        String confirmMsg = java.text.MessageFormat.format(getLocText("confirm.delete_genre", "Вы действительно хотите удалить жанр \"{0}\"?\nЭто может повлиять на связанные игры."), selectedGenre.getTitle());
        Alert confirmAlert = new Alert(
                Alert.AlertType.CONFIRMATION,
                confirmMsg,
                ButtonType.YES,
                ButtonType.NO
        );
        confirmAlert.setTitle(getLocText("title.delete_genre", "Удаление жанра"));
        confirmAlert.setHeaderText(null);
        
        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    genreDAO.delete(selectedGenre.getId());
                    genreNameField.clear();
                    loadGenres();
                    genresListView.getSelectionModel().clearSelection();
                } catch (Exception e) {
                    e.printStackTrace();
                    showAlert(Alert.AlertType.ERROR, getLocText("error.delete_genre", "Ошибка удаления"), e.getMessage());
                }
            }
        });
    }

    // Отображение диалогового окна
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type, content);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
