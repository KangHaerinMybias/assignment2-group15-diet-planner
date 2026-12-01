package com.cjlu.dietplan.model;

/**
 * A single food item and its nutritional values per 100 g (FR-3).
 */
public class FoodItem {

    private final String foodId;
    private final String name;
    private final double caloriesPer100g;
    private final double proteinPer100g;
    private final double carbohydratesPer100g;
    private final double fatPer100g;

    public FoodItem(String foodId, String name,
                    double caloriesPer100g, double proteinPer100g,
                    double carbohydratesPer100g, double fatPer100g) {
        this.foodId = foodId;
        this.name = name;
        this.caloriesPer100g = caloriesPer100g;
        this.proteinPer100g = proteinPer100g;
        this.carbohydratesPer100g = carbohydratesPer100g;
        this.fatPer100g = fatPer100g;
    }

    public String getFoodId() {
        return foodId;
    }

    public String getName() {
        return name;
    }

    public double getCaloriesPer100g() {
        return caloriesPer100g;
    }

    public double getProteinPer100g() {
        return proteinPer100g;
    }

    public double getCarbohydratesPer100g() {
        return carbohydratesPer100g;
    }

    public double getFatPer100g() {
        return fatPer100g;
    }

    @Override
    public String toString() {
        return String.format("%s (%s): %.0f kcal, P %.1f g, C %.1f g, F %.1f g per 100 g",
                name, foodId, caloriesPer100g, proteinPer100g, carbohydratesPer100g, fatPer100g);
    }
}
