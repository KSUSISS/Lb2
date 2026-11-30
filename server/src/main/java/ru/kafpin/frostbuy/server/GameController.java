package ru.kafpin.frostbuy.server;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/games")
public class GameController {
    private final GameRepository games;

    public GameController(GameRepository games) {
        this.games = games;
    }

    @GetMapping
    public List<GameData> list(@RequestParam(required = false) Integer genreId,
                               @RequestParam(required = false) String title) {
        return games.findAll(genreId, title);
    }

    @GetMapping("/{id}")
    public GameData find(@PathVariable long id) {
        return games.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@RequestBody GameData game) {
        validate(game);
        games.insert(game);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long id, @RequestBody GameData game) {
        validate(game);
        if (!games.update(id, game)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (!games.delete(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public void handleConstraintViolation() {
    }

    private void validate(GameData game) {
        if (game.title() == null || game.title().isBlank() || game.price() == null || game.price().signum() < 0
                || game.genre() == null || game.genre().id() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Укажите название, цену и жанр игры");
        }
    }
}
