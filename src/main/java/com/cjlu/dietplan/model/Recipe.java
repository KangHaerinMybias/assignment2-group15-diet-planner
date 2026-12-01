package com.cjlu.dietplan.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A meal recipe: an id, a name, cooking instructions and a list of ingredients.
 */
public class Recipe {

    private final String recipeId;
    private final String name;
    private final String instructions;
    private final List<RecipeIngredient> ingredients = new ArrayList<>();

    public Recipe(String recipeId, String name, String instructions) {
        this.recipeId = recipeId;
        this.name = name;
        this.instructions = instructions;
    }

    public void addIngredient(FoodItem food, double grams) {
        ingredients.add(new RecipeIngredient(food, grams));
    }

    /** Total nutrition of the whole recipe, summed over its ingredients. */
    public NutritionInfo calculateNutrition() {
        double calories = 0, protein = 0, carbohydrates = 0, fat = 0;
        for (RecipeIngredient ingredient : ingredients) {
            NutritionInfo part = ingredient.calculateNutrition();
            calories += part.getCalories();
            protein += part.getProtein();
            carbohydrates += part.getCarbohydrates();
            fat += part.getFat();
        }
        return new NutritionInfo(calories, protein, carbohydrates, fat);
    }

    public String getRecipeId() {
        return recipeId;
    }

    public String getName() {
        return name;
    }

    public String getInstructions() {
        return instructions;
    }

    public List<RecipeIngredient> getIngredients() {
        return Collections.unmodifiableList(ingredients);
    }

    public List<String> getIngredientNames() {
        List<String> names = new ArrayList<>();
        for (RecipeIngredient ingredient : ingredients) {
            names.add(ingredient.getFoodItem().getName());
        }
        return names;
    }

    @Override
    public String toString() {
        return name + " (" + recipeId + ") -> " + ingredients;
    }
}
