package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.FoodItem;

import java.util.List;

/**
 * Abstraction over the food nutrition database (DIP: depend on this interface,
 * not on a concrete storage implementation).
 */
public interface FoodRepository {

    FoodItem findFood(String id);

    List<FoodItem> searchFoodByName(String name);

    void addFood(FoodItem food);

    void updateFood(FoodItem food);

    void save(FoodItem food);
}
