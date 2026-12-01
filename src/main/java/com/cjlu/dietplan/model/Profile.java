package com.cjlu.dietplan.model;

import java.util.Arrays;
import java.util.List;

public record Profile(int id, String name, int age, double height, double weight,
                      String preferred, String avoided, String allergens) {
    public Profile {
        name = name.strip();
        if (name.isEmpty() || name.length() > 60) throw new IllegalArgumentException("Enter a member name of 1 to 60 characters.");
        if (age < 18 || age > 100) throw new IllegalArgumentException("The demo supports ages 18 to 100.");
        if (!(height >= 100 && height <= 250 && weight >= 30 && weight <= 300))
            throw new IllegalArgumentException("Use height 100–250 cm and weight 30–300 kg.");
        if (Math.max(preferred.length(),Math.max(avoided.length(),allergens.length())) > 240)
            throw new IllegalArgumentException("Each preference field accepts up to 240 characters.");
    }
    private static List<String> terms(String text) {
        return Arrays.stream(text.split(",")).map(String::strip).filter(s -> !s.isEmpty()).distinct().toList();
    }
    public User asUser() {
        User user = new User(name);
        user.setBody(age,height,weight);
        DietaryPreference prefs = new DietaryPreference();
        prefs.updatePreferences(terms(preferred),terms(avoided),terms(allergens));
        user.setPreferences(prefs);
        return user;
    }
    @Override public String toString() { return name + "  (#" + id + ")"; }
}
