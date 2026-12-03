package org.example.interviewlab.navigation;

/**
 * Small service locator so content widgets (term popups) can navigate without owning a Navigator.
 */
public final class NavigationBus {

    private static volatile Navigator navigator;

    private NavigationBus() {
    }

    public static void set(Navigator value) {
        navigator = value;
    }

    public static void navigate(String route) {
        Navigator current = navigator;
        if (current != null && route != null) {
            current.navigate(route);
        }
    }
}
