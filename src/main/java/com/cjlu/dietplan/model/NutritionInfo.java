package com.cjlu.dietplan.model;

/**
 * Immutable nutritional totals (a value object). Returned by the calculation methods
 * of {@link Recipe}, {@link RecipeIngredient} and {@code NutritionCalculator}.
 */
public class NutritionInfo {

    private final double calories;
    private final double protein;
    private final double carbohydrates;
    private final double fat;

    public NutritionInfo(double calories, double protein, double carbohydrates, double fat) {
        this.calories = calories;
        this.protein = protein;
        this.carbohydrates = carbohydrates;
        this.fat = fat;
    }

    public double getCalories() {
        return calories;
    }

    public double getProtein() {
        return protein;
    }

    public double getCarbohydrates() {
        return carbohydrates;
    }

    public double getFat() {
        return fat;
    }

    @Override
    public String toString() {
        return String.format("%.1f kcal, protein %.1f g, carbs %.1f g, fat %.1f g",
                calories, protein, carbohydrates, fat);
    }
}
