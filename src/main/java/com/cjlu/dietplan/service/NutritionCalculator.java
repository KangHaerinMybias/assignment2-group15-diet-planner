package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.FoodItem;
import com.cjlu.dietplan.model.NutritionGoal;
import com.cjlu.dietplan.model.NutritionInfo;
import com.cjlu.dietplan.model.User;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Nutrition calculations: per-food nutrition at a given mass, unit conversion and
 * the daily goal derived from a user's physical data.
 */
public class NutritionCalculator {

    /** Grams per one unit, used by {@link #convertPortion}. */
    private static final Map<String, Double> GRAMS_PER_UNIT = new HashMap<>();
    static {
        GRAMS_PER_UNIT.put("g", 1.0);
        GRAMS_PER_UNIT.put("gram", 1.0);
        GRAMS_PER_UNIT.put("kg", 1000.0);
        GRAMS_PER_UNIT.put("mg", 0.001);
        GRAMS_PER_UNIT.put("lb", 453.592);
        GRAMS_PER_UNIT.put("oz", 28.3495);
    }

    /** FR-4: convert a quantity between units (g, kg, mg, lb, oz). */
    public double convertPortion(double quantity, String fromUnit, String toUnit) {
        double inGrams = quantity * factor(fromUnit);
        return inGrams / factor(toUnit);
    }

    private double factor(String unit) {
        Double factor = GRAMS_PER_UNIT.get(unit.toLowerCase(Locale.ROOT).trim());
        if (factor == null) {
            throw new IllegalArgumentException("Unknown unit: " + unit);
        }
        return factor;
    }

    /** Nutrition of {@code food} at {@code grams} (per-100 g values scaled to grams). */
    public NutritionInfo calculateFoodNutrition(FoodItem food, double grams) {
        double factor = grams / 100.0;
        return new NutritionInfo(
                food.getCaloriesPer100g() * factor,
                food.getProteinPer100g() * factor,
                food.getCarbohydratesPer100g() * factor,
                food.getFatPer100g() * factor);
    }

    /** FR-8: daily calorie/protein/carb/fat target from the user's physical data. */
    public NutritionGoal calculateDailyGoal(User user) {
        // Mifflin-St Jeor BMR (male) scaled by a light-activity factor.
        double bmr = 10 * user.getWeightKg() + 6.25 * user.getHeightCm() - 5 * user.getAge() + 5;
        double calories = bmr * 1.375;
        return new NutritionGoal(
                calories,
                user.getWeightKg() * 1.6,
                calories * 0.50 / 4.0,
                calories * 0.30 / 9.0);
    }
}
