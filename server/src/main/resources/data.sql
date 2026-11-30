INSERT INTO genres (title) VALUES ('Приключения'), ('Стратегия');

INSERT INTO games (title, price, genre_id, platform, release_date, description)
VALUES ('Северный маяк', 299.00, (SELECT id FROM genres WHERE title = 'Приключения'),
        'PC', DATE '2025-04-18', 'Исследуйте побережье и восстановите старый маяк.'),
       ('Орбита', 499.00, (SELECT id FROM genres WHERE title = 'Стратегия'),
        'PC', DATE '2025-09-12', 'Развивайте космическую станцию и управляйте её экипажем.');
