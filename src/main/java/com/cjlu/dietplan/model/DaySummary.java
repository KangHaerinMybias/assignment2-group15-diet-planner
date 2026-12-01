package com.cjlu.dietplan.model;

import java.util.List;

public final class DaySummary {
    public static NutritionInfo total(List<Meal> meals) {
        double kcal=0, protein=0, carbs=0, fat=0;
        for (Meal meal:meals) {
            NutritionInfo n=meal.nutrition();
            kcal+=n.getCalories(); protein+=n.getProtein(); carbs+=n.getCarbohydrates(); fat+=n.getFat();
        }
        return new NutritionInfo(kcal,protein,carbs,fat);
    }
}
