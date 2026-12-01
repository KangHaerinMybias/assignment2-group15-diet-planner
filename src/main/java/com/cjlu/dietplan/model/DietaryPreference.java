package com.cjlu.dietplan.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * A user's preferred foods, restricted foods and allergens (FR-2, FR-11).
 */
public class DietaryPreference {

    private final List<String> preferredFoods = new ArrayList<>();
    private final List<String> restrictedFoods = new ArrayList<>();
    private final List<String> allergens = new ArrayList<>();

    /** Replace all three lists at once (FR-2 / FR-11). */
    public void updatePreferences(List<String> preferred, List<String> restricted, List<String> allergens) {
        preferredFoods.clear();
        restrictedFoods.clear();
        this.allergens.clear();
        if (preferred != null) {
            preferredFoods.addAll(preferred);
        }
        if (restricted != null) {
            restrictedFoods.addAll(restricted);
        }
        if (allergens != null) {
            this.allergens.addAll(allergens);
        }
    }

    /** True if the recipe contains no restricted food and no declared allergen. */
    public boolean isSuitable(Recipe recipe) {
        return isSuitable(recipe.getIngredientNames());
    }

    private boolean isSuitable(Collection<String> ingredientNames) {
        for (String name : ingredientNames) {
            String n = name.toLowerCase(Locale.ROOT);
            for (String allergen : allergens) {
                if (n.contains(allergen.toLowerCase(Locale.ROOT))) {
                    return false;
                }
            }
            for (String restricted : restrictedFoods) {
                if (n.contains(restricted.toLowerCase(Locale.ROOT))) {
                    return false;
                }
            }
        }
        return true;
    }

    public List<String> getPreferredFoods() {
        return Collections.unmodifiableList(preferredFoods);
    }

    public List<String> getRestrictedFoods() {
        return Collections.unmodifiableList(restrictedFoods);
    }

    public List<String> getAllergens() {
        return Collections.unmodifiableList(allergens);
    }

    @Override
    public String toString() {
        return "Preferred=" + preferredFoods + ", Restricted=" + restrictedFoods + ", Allergens=" + allergens;
    }
}
