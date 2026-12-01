package com.cjlu.dietplan.model;

/**
 * One ingredient of a recipe: a reference to a food item ("refers to" association)
 * and the required amount in grams. All internal quantities are stored in grams.
 */
public class RecipeIngredient {

    private final FoodItem foodItem;   // "refers to" FoodItem
    private final double quantityGrams;

    public RecipeIngredient(FoodItem foodItem, double quantityGrams) {
        this.foodItem = foodItem;
        this.quantityGrams = quantityGrams;
    }

    public FoodItem getFoodItem() {
        return foodItem;
    }

    public double getQuantityGrams() {
        return quantityGrams;
    }

    /** Nutrition of this single ingredient at its quantity (per-100 g values scaled to grams). */
    public NutritionInfo calculateNutrition() {
        double factor = quantityGrams / 100.0;
        return new NutritionInfo(
                foodItem.getCaloriesPer100g() * factor,
                foodItem.getProteinPer100g() * factor,
                foodItem.getCarbohydratesPer100g() * factor,
                foodItem.getFatPer100g() * factor);
    }

    @Override
    public String toString() {
        return String.format("%s %.0f g", foodItem.getName(), quantityGrams);
    }
}
