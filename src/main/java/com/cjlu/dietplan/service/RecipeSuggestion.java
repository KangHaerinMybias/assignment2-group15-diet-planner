package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.Recipe;

/**
 * A recipe recommended for the rest of the day, with a score and the fraction of each
 * remaining nutrient need it would cover (0..1 for energy, protein, carbs and fat).
 */
public record RecipeSuggestion(Recipe recipe, double score, double[] coverage) {
}
