package com.cjlu.dietplan;

import com.cjlu.dietplan.data.Database;
import com.cjlu.dietplan.service.Planner;
import com.cjlu.dietplan.ui.PlannerFrame;
import javax.swing.*;
import java.util.Locale;

public final class DesktopApp {
    public static void main(String[] args) {
        try {
            configureAppearance();
            Database db=new Database("jdbc:derby:data/meal-planner;create=true");
            db.initialize();
            SwingUtilities.invokeLater(() -> {
                try { new PlannerFrame(new Planner(db)).setVisible(true); }
                catch (RuntimeException ex) { error(ex); }
            });
        } catch (Exception ex) { error(ex); }
    }
    public static void configureAppearance() throws Exception {
        Locale.setDefault(Locale.ENGLISH);
        JComponent.setDefaultLocale(Locale.ENGLISH);
        UIManager.put("control",new java.awt.Color(246,248,245));
        UIManager.put("nimbusBase",new java.awt.Color(65,95,81));
        UIManager.put("nimbusSelectionBackground",new java.awt.Color(52,100,78));
        UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        UIManager.put("defaultFont",new javax.swing.plaf.FontUIResource("Segoe UI",java.awt.Font.PLAIN,13));
    }
    private static void error(Exception ex) {
        JOptionPane.showMessageDialog(null,ex.getMessage() + "\nOpen the app once, in a writable folder.","Startup problem",JOptionPane.ERROR_MESSAGE);
    }
}
