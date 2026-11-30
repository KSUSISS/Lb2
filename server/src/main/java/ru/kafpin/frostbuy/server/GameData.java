package ru.kafpin.frostbuy.server;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GameData(
        Long id, String title, BigDecimal price, BigDecimal discountPrice, GenreData genre,
        String developer, String publisher, LocalDate releaseDate, String platform,
        String sysRequirements, String description, String imagePath, String ageRating) {
    public record GenreData(int id, String title) {
    }
}
