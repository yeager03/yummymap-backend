package com.yeager.yummymap.service;

import com.yeager.yummymap.dto.recipe.ImportRecipeRequest;
import com.yeager.yummymap.exception.ImageStorageException;

public interface RecipeImportService {
    Long importOne(ImportRecipeRequest dto) throws ImageStorageException;
}
