package ru.kafpin.frostbuy;

import java.util.List;
import java.util.Optional;

// Интерфейс управления данными жанров
public interface GenreDAO {
    List<Genre> getAll();
    Optional<Genre> getById(int id);
    void add(Genre genre);
    void update(Genre genre);
    void delete(int id);
}
