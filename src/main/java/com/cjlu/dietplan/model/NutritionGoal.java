package com.cjlu.dietplan.model;

/**
 * Daily nutritional targets for a user (FR-8).
 */
public class NutritionGoal {

    private double dailyCalories;
    private double dailyProtein;
    private double dailyCarbohydrates;
    private double dailyFat;

    public NutritionGoal(double dailyCalories, double dailyProtein,
                         double dailyCarbohydrates, double dailyFat) {
        this.dailyCalories = dailyCalories;
        this.dailyProtein = dailyProtein;
        this.dailyCarbohydrates = dailyCarbohydrates;
        this.dailyFat = dailyFat;
    }

    public double getDailyCalories() {
        return dailyCalories;
    }

    public double getDailyProtein() {
        return dailyProtein;
    }

    public double getDailyCarbohydrates() {
        return dailyCarbohydrates;
    }

    public double getDailyFat() {
        return dailyFat;
    }

    @Override
    public String toString() {
        return String.format("Goal: %.0f kcal, protein %.1f g, carbs %.1f g, fat %.1f g",
                dailyCalories, dailyProtein, dailyCarbohydrates, dailyFat);
    }
}
