package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.FoodItem;

import java.util.List;

/**
 * A food database that keeps everything in memory. The initial collection is seeded
 * through {@link #loadAllFoods()}; {@link #writeAllFoods(List)} is a no-op because there
 * is nothing to persist.
 */
public class InMemoryFoodDatabase extends FoodDatabase {

    @Override
    protected List<FoodItem> loadAllFoods() {
        return List.of(
                new FoodItem("F01", "rice",        130,  2.7,  28.0,  0.3),
                new FoodItem("F02", "chicken breast", 165, 31.0,  0.0,  3.6),
                new FoodItem("F03", "egg",         155, 13.0,  1.1, 11.0),
                new FoodItem("F04", "broccoli",     34,  2.8,  7.0,  0.4),
                new FoodItem("F05", "tomato",       18,  0.9,  3.9,  0.2),
                new FoodItem("F06", "salmon",      208, 20.0,  0.0, 13.0),
                new FoodItem("F07", "potato",       77,  2.0, 17.0,  0.1),
                new FoodItem("F08", "tofu",         76,  8.0,  1.9,  4.8),
                new FoodItem("F09", "peanut",      567, 25.8, 16.1, 49.2)
        );
    }

    @Override
    protected void writeAllFoods(List<FoodItem> foods) {
        // In-memory storage: no persistence needed.
    }
}
