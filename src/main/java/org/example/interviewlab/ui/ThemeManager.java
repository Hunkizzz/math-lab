package org.example.interviewlab.ui;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Scene;

/**
 * Global theme state so dialogs and popups stay consistent with the main window.
 */
public final class ThemeManager {

    private static final ObjectProperty<Theme> CURRENT = new SimpleObjectProperty<>(Theme.DARK);

    private ThemeManager() {
    }

    public static Theme current() {
        return CURRENT.get();
    }

    public static void set(Theme theme) {
        CURRENT.set(theme == null ? Theme.DARK : theme);
    }

    public static ObjectProperty<Theme> property() {
        return CURRENT;
    }

    public static void apply(Scene scene) {
        Ui.applyTheme(scene, current());
    }

    public static void toggle() {
        set(current().toggled());
    }
}
