package com.cjlu.dietplan.model;

public record Meal(String slot, Recipe recipe, double servings) {
    public NutritionInfo nutrition() {
        NutritionInfo n=recipe.calculateNutrition();
        return new NutritionInfo(n.getCalories()*servings,n.getProtein()*servings,n.getCarbohydrates()*servings,n.getFat()*servings);
    }
}
