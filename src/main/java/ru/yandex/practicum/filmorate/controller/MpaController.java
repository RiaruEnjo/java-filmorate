package ru.yandex.practicum.filmorate.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.filmorate.model.MpaRating;
import ru.yandex.practicum.filmorate.service.CatalogService;

import java.util.List;

@RestController
@RequestMapping("/mpa")
public class MpaController {

    private final CatalogService catalogService;

    public MpaController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public List<MpaRating> findAll() {
        return catalogService.getRatings();
    }

    @GetMapping("/{id}")
    public MpaRating findById(@PathVariable int id) {
        return catalogService.getRating(id);
    }
}
