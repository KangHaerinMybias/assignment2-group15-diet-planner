package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.Recipe;

import java.util.List;

/**
 * A recipe evaluated against a user's available ingredients: how many of the recipe's
 * ingredients they already have, and the names of the ones still missing. A complete
 * match has an empty missing list; an incomplete match is a "similar dish" suggestion.
 */
public record RecipeMatch(Recipe recipe, int availableIngredients, int totalIngredients,
                          List<String> missingIngredientNames) {

    public boolean isComplete() {
        return missingIngredientNames.isEmpty();
    }
}
