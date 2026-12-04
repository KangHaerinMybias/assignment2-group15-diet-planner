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
                // Staples
                new FoodItem("F01", "rice",           130,  2.7, 28.0,  0.3),
                new FoodItem("F45", "noodles",        137,  4.5, 25.0,  1.0),
                // Meat & poultry
                new FoodItem("F02", "chicken breast", 165, 31.0,  0.0,  3.6),
                new FoodItem("F18", "chicken thigh",  209, 26.0,  0.0, 10.9),
                new FoodItem("F17", "chicken wing",   240, 18.0,  0.0, 18.0),
                new FoodItem("F10", "pork belly",     508,  9.3,  0.0, 50.0),
                new FoodItem("F11", "pork loin",      143, 21.0,  0.0,  6.2),
                new FoodItem("F12", "ground pork",    263, 17.0,  0.0, 21.0),
                new FoodItem("F40", "pork ribs",      278, 16.7,  0.0, 23.1),
                new FoodItem("F13", "beef",           250, 26.0,  0.0, 15.0),
                new FoodItem("F14", "beef brisket",   332, 17.0,  0.0, 29.0),
                // Seafood
                new FoodItem("F06", "salmon",         208, 20.0,  0.0, 13.0),
                new FoodItem("F15", "fish",           113, 18.0,  0.0,  4.5),
                new FoodItem("F16", "shrimp",          99, 20.0,  0.2,  1.4),
                // Eggs
                new FoodItem("F03", "egg",            155, 13.0,  1.1, 11.0),
                // Soy products
                new FoodItem("F08", "tofu",            76,  8.0,  1.9,  4.8),
                new FoodItem("F37", "firm tofu",       81,  8.1,  4.2,  3.7),
                new FoodItem("F09", "peanut",         567, 25.8, 16.1, 49.2),
                new FoodItem("F33", "bean sprout",     47,  4.5,  7.0,  0.5),
                // Vegetables
                new FoodItem("F04", "broccoli",        34,  2.8,  7.0,  0.4),
                new FoodItem("F05", "tomato",          18,  0.9,  3.9,  0.2),
                new FoodItem("F07", "potato",          77,  2.0, 17.0,  0.1),
                new FoodItem("F19", "green pepper",    22,  1.0,  5.4,  0.2),
                new FoodItem("F20", "cabbage",         17,  1.5,  3.2,  0.2),
                new FoodItem("F21", "spinach",         23,  2.9,  3.6,  0.4),
                new FoodItem("F22", "cucumber",        15,  0.7,  3.6,  0.1),
                new FoodItem("F23", "carrot",          41,  0.9, 10.0,  0.2),
                new FoodItem("F24", "onion",           40,  1.1,  9.3,  0.1),
                new FoodItem("F25", "eggplant",        25,  1.0,  6.0,  0.2),
                new FoodItem("F26", "green bean",      31,  1.8,  7.0,  0.1),
                new FoodItem("F27", "mushroom",        26,  2.2,  5.2,  0.3),
                new FoodItem("F28", "wood ear",        35,  1.5,  7.0,  0.2),
                new FoodItem("F29", "bamboo shoot",    27,  2.6,  5.2,  0.3),
                new FoodItem("F30", "corn",            96,  3.4, 21.0,  1.5),
                new FoodItem("F31", "lotus root",      74,  1.9, 17.0,  0.1),
                new FoodItem("F32", "pumpkin",         26,  1.0,  6.5,  0.1),
                new FoodItem("F38", "chive",           26,  2.4,  4.6,  0.4),
                new FoodItem("F39", "celery",          16,  0.7,  3.0,  0.2),
                new FoodItem("F41", "winter melon",    13,  0.4,  3.0,  0.2),
                new FoodItem("F42", "bok choy",        13,  1.5,  2.3,  0.2),
                new FoodItem("F43", "water spinach",   20,  2.2,  3.0,  0.3),
                new FoodItem("F44", "garlic sprout",   66,  2.1, 14.0,  0.2),
                // Aromatics
                new FoodItem("F34", "green onion",     32,  1.7,  6.5,  0.3),
                new FoodItem("F35", "garlic",         149,  6.4, 33.0,  0.5),
                new FoodItem("F36", "ginger",          80,  1.8, 18.0,  0.8)
        );
    }

    @Override
    protected void writeAllFoods(List<FoodItem> foods) {
        // In-memory storage: no persistence needed.
    }
}
