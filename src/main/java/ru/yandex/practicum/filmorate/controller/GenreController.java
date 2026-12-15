package ru.yandex.practicum.filmorate.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.service.CatalogService;

import java.util.List;

@RestController
@RequestMapping("/genres")
public class GenreController {

    private final CatalogService catalogService;

    public GenreController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<Genre> findAll() {
        return catalogService.getGenres();
    }

    @GetMapping("/{id}")
    public Genre findById(@PathVariable int id) {
        return catalogService.getGenre(id);
    }
}
