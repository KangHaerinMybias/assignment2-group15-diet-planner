package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.FoodItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Template method: {@link #findFood}, {@link #searchFoodByName}, {@link #addFood},
 * {@link #updateFood} and {@link #save} are implemented once here, on top of the two
 * abstract hooks {@link #loadAllFoods()} and {@link #writeAllFoods(List)}. Subclasses
 * differ only in how the whole collection of food data is read and written, so the
 * storage choice stays open.
 */
public abstract class FoodDatabase implements FoodRepository {

    private final Map<String, FoodItem> foods = new LinkedHashMap<>();

    protected FoodDatabase() {
        for (FoodItem food : loadAllFoods()) {
            foods.put(food.getFoodId(), food);
        }
    }

    /** Storage hook: read the whole collection. */
    protected abstract List<FoodItem> loadAllFoods();

    /** Storage hook: write the whole collection. */
    protected abstract void writeAllFoods(List<FoodItem> foods);

    @Override
    public FoodItem findFood(String id) {
        return foods.get(id);
    }

    @Override
    public List<FoodItem> searchFoodByName(String name) {
        List<FoodItem> result = new ArrayList<>();
        String needle = name == null ? "" : name.toLowerCase(Locale.ROOT);
        for (FoodItem food : foods.values()) {
            if (food.getName().toLowerCase(Locale.ROOT).contains(needle)) {
                result.add(food);
            }
        }
        return result;
    }

    @Override
    public void addFood(FoodItem food) {
        foods.put(food.getFoodId(), food);
    }

    @Override
    public void updateFood(FoodItem food) {
        foods.put(food.getFoodId(), food);
    }

    @Override
    public void save(FoodItem food) {
        foods.put(food.getFoodId(), food);
        writeAllFoods(new ArrayList<>(foods.values()));
    }

    /** Helper used by the demo to show the whole database. */
    public List<FoodItem> listAllFoods() {
        return new ArrayList<>(foods.values());
    }
}
