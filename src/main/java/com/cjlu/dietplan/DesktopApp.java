package com.cjlu.dietplan;

import com.cjlu.dietplan.data.Database;
import com.cjlu.dietplan.service.Planner;
import com.cjlu.dietplan.ui.PlannerFrame;
import javax.swing.*;

public final class DesktopApp {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            Database db=new Database("jdbc:derby:data/meal-planner;create=true");
            db.initialize();
            SwingUtilities.invokeLater(() -> {
                try { new PlannerFrame(new Planner(db)).setVisible(true); }
                catch (RuntimeException ex) { error(ex); }
            });
        } catch (Exception ex) { error(ex); }
    }
    private static void error(Exception ex) {
        JOptionPane.showMessageDialog(null,ex.getMessage() + "\nOpen the app once, in a writable folder.","Startup problem",JOptionPane.ERROR_MESSAGE);
    }
}
