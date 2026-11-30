package ru.kafpin.frostbuy;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import java.io.File;
import java.util.ResourceBundle;

// Контроллер детального обзора игры
public class GameDetailsController {

    @FXML private Label headerTitleLabel;
    @FXML private Label titleLabel;
    @FXML private Label priceLabel;
    @FXML private Label ageRatingLabel;
    @FXML private Label genreLabel;
    @FXML private Label platformLabel;
    @FXML private Label developerLabel;
    @FXML private Label publisherLabel;
    @FXML private Label releaseDateLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label sysRequirementsLabel;
    
    @FXML private StackPane coverContainer;
    @FXML private ImageView coverImageView;

    @FXML private ResourceBundle resources;

    private Game game;

    // Получение текста локализации
    private String getLocText(String key, String defaultValue) {
        if (resources != null && resources.containsKey(key)) {
            return resources.getString(key);
        }
        return defaultValue;
    }

    // Заполнение полей формы деталями игры и обложкой (или плейсхолдером)
    public void setGame(Game game) {
        this.game = game;

        headerTitleLabel.setText(getLocText("label.review", "Обзор") + ": " + game.getTitle());
        titleLabel.setText(game.getTitle());
        
        String priceFormat = getLocText("price.format", "%,.2f ₽");
        priceLabel.setText(String.format(priceFormat, game.getPrice()));
        
        String age = game.getAgeRating();
        ageRatingLabel.setText(age != null && !age.trim().isEmpty() ? age : "0+");
        
        genreLabel.setText(game.getGenre() != null ? game.getGenre().getTitle() : getLocText("genre.none", "Нет жанра"));
        platformLabel.setText(game.getPlatform() != null && !game.getPlatform().trim().isEmpty() ? game.getPlatform() : getLocText("label.all_platforms", "Все платформы"));
        developerLabel.setText(game.getDeveloper() != null && !game.getDeveloper().trim().isEmpty() ? game.getDeveloper() : getLocText("label.unknown", "Неизвестен"));
        publisherLabel.setText(game.getPublisher() != null && !game.getPublisher().trim().isEmpty() ? game.getPublisher() : getLocText("label.unknown", "Неизвестен"));
        
        if (game.getReleaseDate() != null) {
            releaseDateLabel.setText(game.getReleaseDate().toString());
        } else {
            releaseDateLabel.setText(getLocText("label.not_specified", "Не указана"));
        }

        String desc = game.getDescription();
        descriptionLabel.setText(desc != null && !desc.trim().isEmpty() ? desc : getLocText("label.no_description", "Описание отсутствует."));

        String reqs = game.getSysRequirements();
        sysRequirementsLabel.setText(reqs != null && !reqs.trim().isEmpty() ? reqs : getLocText("label.no_sys_requirements", "Системные требования не указаны."));

        // Загрузка обложки
        boolean imageLoaded = false;
        String imagePath = game.getImagePath();
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            try {
                File imgFile = new File(imagePath);
                if (imgFile.exists()) {
                    Image img = new Image(imgFile.toURI().toString(), 200, 280, true, true);
                    if (!img.isError()) {
                        coverImageView.setImage(img);
                        
                        Rectangle clip = new Rectangle(200, 280);
                        clip.setArcWidth(16);
                        clip.setArcHeight(16);
                        coverImageView.setClip(clip);
                        
                        imageLoaded = true;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        if (!imageLoaded) {
            coverImageView.setImage(null);
            
            VBox placeholder = new VBox(10);
            placeholder.setAlignment(Pos.CENTER);
            placeholder.getStyleClass().add("card-image-placeholder");
            placeholder.setStyle("-fx-border-radius: 8; -fx-background-radius: 8; -fx-border-width: 2;");
            placeholder.setPrefSize(200, 280);
            
            Label iconLabel = new Label("🎮");
            iconLabel.setStyle("-fx-font-size: 64px;");
            
            Label textLabel = new Label("NO COVER");
            textLabel.getStyleClass().add("placeholder-text");
            textLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
            
            placeholder.getChildren().addAll(iconLabel, textLabel);
            coverContainer.getChildren().add(placeholder);
        }
    }

    // Нажатие кнопки "Назад" (закрытие окна)
    @FXML
    public void onBackClick() {
        Stage stage = (Stage) titleLabel.getScene().getWindow();
        stage.close();
    }
}
