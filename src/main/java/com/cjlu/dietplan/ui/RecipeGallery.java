package com.cjlu.dietplan.ui;

import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.Planner;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.util.List;
import java.util.function.Consumer;
import static com.cjlu.dietplan.ui.Widgets.*;

/** Browse every recipe in the catalogue and push one into the daily plan. */
final class RecipeGallery extends JPanel {
    private final Planner planner;
    private final Consumer<Recipe> useInPlan;
    private final JTable table=table("Recipe","Ingredients","Energy (kcal)","Protein (g)","Carb (g)","Fat (g)");
    private final JTextArea detail=new JTextArea(3,40);
    private List<Recipe> recipes=List.of();

    RecipeGallery(Planner planner,Consumer<Recipe> useInPlan) {
        super(new BorderLayout(0,8)); this.planner=planner; this.useInPlan=useInPlan; setBorder(pad(12,12));
        add(row(heading("Recipe gallery",18),new JLabel("Select a recipe, then send it to the daily plan."),
            button("Use in daily plan",() -> { Recipe r=selected(); if(r!=null) useInPlan.accept(r); })),BorderLayout.NORTH);
        add(new JScrollPane(table));
        detail.setLineWrap(true); detail.setWrapStyleWord(true); detail.setEditable(false); detail.setOpaque(false);
        detail.setFont(new Font("Segoe UI",Font.PLAIN,13)); detail.setForeground(INK); detail.setBorder(pad(5,10));
        add(detail,BorderLayout.SOUTH);
        table.getSelectionModel().addListSelectionListener(e -> showDetail());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if(e.getClickCount()==2) { Recipe r=selected(); if(r!=null) useInPlan.accept(r); }
            }
        });
    }

    void refresh() {
        recipes=planner.recipes();
        DefaultTableModel m=(DefaultTableModel)table.getModel(); m.setRowCount(0);
        for(Recipe r:recipes) {
            NutritionInfo n=r.calculateNutrition();
            m.addRow(new Object[]{r.getName(),String.join(", ",r.getIngredientNames()),
                    Math.round(n.getCalories()),Math.round(n.getProtein()),Math.round(n.getCarbohydrates()),Math.round(n.getFat())});
        }
        if(!recipes.isEmpty()) table.setRowSelectionInterval(0,0);
    }

    private Recipe selected() {
        int i=table.getSelectedRow();
        return i<0||i>=recipes.size()?null:recipes.get(i);
    }

    private void showDetail() {
        Recipe r=selected();
        detail.setText(r==null?"":"Per serving: "+String.join(", ",r.getIngredients().stream().map(Object::toString).toList())
                +"\n"+r.getInstructions());
    }
}
