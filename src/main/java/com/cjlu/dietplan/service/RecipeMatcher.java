package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.DietaryPreference;
import com.cjlu.dietplan.model.FoodItem;
import com.cjlu.dietplan.model.Recipe;
import com.cjlu.dietplan.model.RecipeIngredient;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Matches recipes against the ingredients a user has available, then filters by
 * allergens and dietary preferences (FR-9, FR-11).
 */
public class RecipeMatcher {

    private final List<Recipe> recipes = new ArrayList<>();

    /** Register a recipe in the catalog (helper used to seed the demo). */
    public void addRecipe(Recipe recipe) {
        recipes.add(recipe);
    }

    /** Match recipes whose ingredients are all available, then apply allergen and preference filters. */
    public List<Recipe> matchRecipes(List<FoodItem> ingredients, DietaryPreference preference) {
        Set<String> availableIds = new HashSet<>();
        for (FoodItem food : ingredients) {
            availableIds.add(food.getFoodId());
        }

        List<Recipe> matched = new ArrayList<>();
        for (Recipe recipe : recipes) {
            boolean allAvailable = true;
            for (RecipeIngredient ingredient : recipe.getIngredients()) {
                if (!availableIds.contains(ingredient.getFoodItem().getFoodId())) {
                    allAvailable = false;
                    break;
                }
            }
            if (allAvailable) {
                matched.add(recipe);
            }
        }

        matched = filterAllergens(matched, preference.getAllergens());
        return filterPreferences(matched, preference);
    }

    /**
     * Evaluate every recipe against the available ingredients and return the closest
     * partial matches ("similar dishes"), ranked by how much of the dish the user
     * already has. Complete matches are excluded; allergen and preference filters apply.
     */
    public List<RecipeMatch> nearMatches(List<FoodItem> ingredients, DietaryPreference preference) {
        Set<String> availableIds = new HashSet<>();
        for (FoodItem food : ingredients) {
            availableIds.add(food.getFoodId());
        }

        List<RecipeMatch> partial = new ArrayList<>();
        for (Recipe recipe : recipes) {
            RecipeMatch match = evaluate(recipe, availableIds);
            if (!match.isComplete() && match.availableIngredients() > 0) {
                partial.add(match);
            }
        }
        partial.sort(this::byCoverageDesc);
        return filterMatches(partial, preference);
    }

    private RecipeMatch evaluate(Recipe recipe, Set<String> availableIds) {
        List<String> missing = new ArrayList<>();
        int available = 0;
        for (RecipeIngredient ingredient : recipe.getIngredients()) {
            if (availableIds.contains(ingredient.getFoodItem().getFoodId())) {
                available++;
            } else {
                missing.add(ingredient.getFoodItem().getName());
            }
        }
        return new RecipeMatch(recipe, available, recipe.getIngredients().size(), missing);
    }

    /** Rank partial matches by highest ingredient coverage, then by name for stability. */
    private int byCoverageDesc(RecipeMatch a, RecipeMatch b) {
        double ca = (double) a.availableIngredients() / a.totalIngredients();
        double cb = (double) b.availableIngredients() / b.totalIngredients();
        int cmp = Double.compare(cb, ca);
        if (cmp != 0) {
            return cmp;
        }
        return a.recipe().getName().compareToIgnoreCase(b.recipe().getName());
    }

    /** Apply the allergen and preference filters to the matched recipes. */
    private List<RecipeMatch> filterMatches(List<RecipeMatch> matches, DietaryPreference preference) {
        List<RecipeMatch> result = new ArrayList<>();
        for (RecipeMatch match : matches) {
            if (!containsAny(match.recipe(), preference.getAllergens())
                    && preference.isSuitable(match.recipe())) {
                result.add(match);
            }
        }
        return result;
    }

    /** Remove recipes that contain any declared allergen. */
    public List<Recipe> filterAllergens(List<Recipe> recipes, List<String> allergens) {
        List<Recipe> result = new ArrayList<>();
        for (Recipe recipe : recipes) {
            if (!containsAny(recipe, allergens)) {
                result.add(recipe);
            }
        }
        return result;
    }

    /** Keep only recipes the preference marks as suitable. */
    public List<Recipe> filterPreferences(List<Recipe> recipes, DietaryPreference preference) {
        List<Recipe> result = new ArrayList<>();
        for (Recipe recipe : recipes) {
            if (preference.isSuitable(recipe)) {
                result.add(recipe);
            }
        }
        return result;
    }

    private boolean containsAny(Recipe recipe, List<String> terms) {
        for (String term : terms) {
            String t = term.toLowerCase(Locale.ROOT);
            for (String ingredient : recipe.getIngredientNames()) {
                if (ingredient.toLowerCase(Locale.ROOT).contains(t)) {
                    return true;
                }
            }
        }
        return false;
    }
}
