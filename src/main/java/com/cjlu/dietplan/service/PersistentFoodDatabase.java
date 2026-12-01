package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.FoodItem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A food database persisted to a CSV file. Same interface as {@link InMemoryFoodDatabase};
 * only the two storage hooks differ, which demonstrates the template method / LSP design.
 */
public class PersistentFoodDatabase extends FoodDatabase {

    private static final Path STORAGE = Path.of("foods.csv");

    @Override
    protected List<FoodItem> loadAllFoods() {
        List<FoodItem> foods = new ArrayList<>();
        if (!Files.exists(STORAGE)) {
            return foods;
        }
        try {
            for (String line : Files.readAllLines(STORAGE)) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length >= 6) {
                    foods.add(new FoodItem(
                            parts[0].trim(),
                            parts[1].trim(),
                            Double.parseDouble(parts[2]),
                            Double.parseDouble(parts[3]),
                            Double.parseDouble(parts[4]),
                            Double.parseDouble(parts[5])));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read " + STORAGE, e);
        }
        return foods;
    }

    @Override
    protected void writeAllFoods(List<FoodItem> foods) {
        List<String> lines = new ArrayList<>();
        for (FoodItem food : foods) {
            lines.add(String.join(",",
                    food.getFoodId(),
                    food.getName(),
                    String.valueOf(food.getCaloriesPer100g()),
                    String.valueOf(food.getProteinPer100g()),
                    String.valueOf(food.getCarbohydratesPer100g()),
                    String.valueOf(food.getFatPer100g())));
        }
        try {
            Files.write(STORAGE, lines);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to write " + STORAGE, e);
        }
    }
}
