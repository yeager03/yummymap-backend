package com.yeager.yummymap.controller;

import com.yeager.yummymap.dto.recipe.ImportRecipeRequest;
import com.yeager.yummymap.exception.ImageStorageException;
import com.yeager.yummymap.service.RecipeImportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/import")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ImportController {
    private final RecipeImportService recipeImportService;

    @PostMapping("/recipes")
    public ResponseEntity<String> importRecipe(@Valid @RequestBody ImportRecipeRequest dto) throws ImageStorageException {
        recipeImportService.importOne(dto);

        return ResponseEntity.status(HttpStatus.OK).body("Recipe imported successfully");
    }
}
