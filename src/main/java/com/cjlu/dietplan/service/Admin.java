package com.cjlu.dietplan.service;

import com.cjlu.dietplan.model.FoodItem;
import com.cjlu.dietplan.model.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * System administrator: registers members and maintains the food nutrition database
 * by delegating to a {@link FoodRepository} (DIP).
 */
public class Admin {

    private final FoodRepository foodDatabase;
    private final List<User> members = new ArrayList<>();
    private int nextId = 1;

    public Admin(FoodRepository foodDatabase) {
        this.foodDatabase = foodDatabase;
    }

    /** FR-1: register a member and assign a unique member id. */
    public void registerMember(User user) {
        user.setUserId(String.format("U%03d", nextId++));
        members.add(user);
    }

    /** "Maintain Food Nutrition Database" use case, delegated to the repository. */
    public void addFood(FoodItem food) {
        foodDatabase.addFood(food);
    }

    public void updateFood(FoodItem food) {
        foodDatabase.updateFood(food);
    }

    public List<User> getMembers() {
        return Collections.unmodifiableList(members);
    }
}
