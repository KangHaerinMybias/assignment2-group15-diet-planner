package com.cjlu.dietplan.ui;

import com.cjlu.dietplan.model.*;
import com.cjlu.dietplan.service.Planner;
import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;
import static com.cjlu.dietplan.ui.Widgets.*;

final class Forms {
    private final Component parent;
    private final Planner planner;
    Forms(Component parent,Planner planner) { this.parent=parent; this.planner=planner; }

    private <T> T edit(String title,JComponent panel,Supplier<T> submit) {
        while (JOptionPane.showConfirmDialog(parent,panel,title,JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION) {
            try { return submit.get(); }
            catch (IllegalArgumentException ex) { JOptionPane.showMessageDialog(parent,ex.getMessage(),"Check your entry",JOptionPane.WARNING_MESSAGE); }
        }
        return null;
    }
    private JPanel fields(String[] labels,JComponent... inputs) {
        JPanel p=new JPanel(new GridLayout(0,2,10,7));
        for (int i=0;i<labels.length;i++) { p.add(new JLabel(labels[i])); p.add(inputs[i]); }
        return p;
    }
    private static double number(JTextField field,String label) {
        try { return Double.parseDouble(field.getText().strip()); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Enter a number for "+label+"."); }
    }
    Integer profile(Profile base) {
        JTextField name=new JTextField(base==null?"":base.name(),20);
        JSpinner age=new JSpinner(new SpinnerNumberModel(base==null?25:base.age(),18,100,1));
        JTextField height=new JTextField(base==null?"170":String.valueOf(base.height()));
        JTextField weight=new JTextField(base==null?"65":String.valueOf(base.weight()));
        JTextField preferred=new JTextField(base==null?"":base.preferred()), avoided=new JTextField(base==null?"":base.avoided()),
                allergens=new JTextField(base==null?"":base.allergens());
        JPanel form=fields(new String[]{"Name","Age (years)","Height (cm)","Weight (kg)","Preferred ingredients","Avoided ingredients","Allergen keywords"},
                name,age,height,weight,preferred,avoided,allergens);
        JPanel panel=new JPanel(new BorderLayout(0,10)); panel.add(form);
        panel.add(new JLabel("Separate keywords with commas. Filters match text in ingredient names."),BorderLayout.SOUTH);
        return edit(base==null?"New member":"Edit member",panel,() -> {
            try { age.commitEdit(); } catch(java.text.ParseException ex) { throw new IllegalArgumentException("Enter an age from 18 to 100."); }
            return planner.saveProfile(new Profile(base==null?0:base.id(),name.getText(),(Integer)age.getValue(),
                    number(height,"height"),number(weight,"weight"),preferred.getText(),avoided.getText(),allergens.getText()));
        });
    }
    boolean pantry(Profile member) {
        Map<String,JCheckBox> options=new LinkedHashMap<>();
        Set<String> saved=planner.pantry(member.id());
        JPanel choices=new JPanel(new GridLayout(0,2,6,6));
        for(FoodItem f:planner.foods()) {
            JCheckBox box=new JCheckBox(f.getName(),saved.contains(f.getFoodId()));
            choices.add(box); options.put(f.getFoodId(),box);
        }
        return Boolean.TRUE.equals(edit("Available ingredients · "+member.name(),scroll(choices,360,220),() -> {
            Set<String> ids=new HashSet<>();
            options.forEach((id,box) -> { if(box.isSelected()) ids.add(id); });
            planner.savePantry(member.id(),ids); return true;
        }));
    }
    boolean food() {
        JTextField name=new JTextField(18), kcal=new JTextField(),p=new JTextField(),c=new JTextField(),f=new JTextField();
        JPanel form=fields(new String[]{"Food name","Energy (kcal)","Protein (g)","Carbohydrate (g)","Fat (g)"},name,kcal,p,c,f);
        return Boolean.TRUE.equals(edit("Add food · values per 100 g",form,() -> {
            planner.addFood(name.getText(),number(kcal,"energy"),number(p,"protein"),number(c,"carbohydrate"),number(f,"fat")); return true;
        }));
    }
    String recipe(Recipe original) {
        JTextField name=new JTextField(original==null ? "" : original.getName(),18);
        JTextField directions=new JTextField(original==null ? "" : original.getInstructions());
        Map<String,Double> quantities=new HashMap<>();
        if (original!=null) {
            for (RecipeIngredient part:original.getIngredients())
                quantities.put(part.getFoodItem().getFoodId(),part.getQuantityGrams());
        }
        JPanel amounts=new JPanel(new GridLayout(0,2,6,4));
        List<FoodItem> foods=planner.foods();
        Map<FoodItem,JTextField> inputs=new LinkedHashMap<>();
        for(FoodItem food:foods) {
            Double amount=quantities.get(food.getFoodId());
            JTextField qty=new JTextField(amount==null ? "" : amount.toString()); inputs.put(food,qty);
            amounts.add(new JLabel(food.getName()+" (g)")); amounts.add(qty);
        }
        JPanel panel=new JPanel(new BorderLayout(0,10));
        panel.add(fields(new String[]{"Recipe name","Cooking directions"},name,directions),BorderLayout.NORTH);
        panel.add(scroll(amounts,370,220)); panel.add(new JLabel("Enter grams for one serving. Leave unused ingredients blank."),BorderLayout.SOUTH);
        return edit(original==null ? "Create recipe" : "Edit recipe",panel,() -> {
            Map<String,Double> grams=new LinkedHashMap<>();
            inputs.forEach((food,field) -> { if (!field.getText().isBlank()) grams.put(food.getFoodId(),number(field,food.getName())); });
            return planner.saveRecipe(original==null ? null : original.getRecipeId(),name.getText(),directions.getText(),grams);
        });
    }
}
