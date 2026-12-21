package com.college.timetable;

/**
 * Plain main class (does not extend Application) so the program also starts from a normal classpath.
 * Run with:  mvn javafx:run
 */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
