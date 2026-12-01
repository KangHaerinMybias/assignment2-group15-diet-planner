package com.cjlu.dietplan.ui;

import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import static com.cjlu.dietplan.ui.Widgets.*;

final class FoodLibrary extends JPanel {
    private final Planner planner;
    private final JTable table=table("Food","kcal","Protein (g)","Carb (g)","Fat (g)");
    private final JSpinner grams=new JSpinner(new SpinnerNumberModel(100.0,0.1,10000.0,10.0));
    private final JLabel portion=new JLabel();
    private List<FoodItem> foods=List.of();

    FoodLibrary(Planner planner,Forms forms,Runnable changed) {
        super(new BorderLayout(0,8)); this.planner=planner; setBorder(pad(12,12));
        add(row(heading("Food catalogue",18),new JLabel("Values per 100 g"),
            button("Add food",() -> { if(forms.food()) changed.run(); }),
            button("Create recipe",() -> { if(forms.recipe()) changed.run(); })),BorderLayout.NORTH);
        add(new JScrollPane(table));
        add(row(new JLabel("Portion (g)"),grams,portion),BorderLayout.SOUTH);
        grams.addChangeListener(e -> updatePortion());
        table.getSelectionModel().addListSelectionListener(e -> updatePortion());
    }
    void refresh() {
        foods=planner.foods();
        DefaultTableModel m=(DefaultTableModel)table.getModel(); m.setRowCount(0);
        for (FoodItem f:foods) m.addRow(new Object[]{f.getName(),f.getCaloriesPer100g(),f.getProteinPer100g(),f.getCarbohydratesPer100g(),f.getFatPer100g()});
        if(!foods.isEmpty()) table.setRowSelectionInterval(0,0);
    }
    private void updatePortion() {
        int i=table.getSelectedRow();
        if(i<0 || i>=foods.size()) { portion.setText(""); return; }
        NutritionInfo n=new NutritionCalculator().calculateFoodNutrition(foods.get(i),((Number)grams.getValue()).doubleValue());
        portion.setText(n.toString());
    }
}
