package io.quarkus.qtestrunner;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class Logger {
    private BufferedWriter fileWriter;
    private final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public Logger() {
        fileWriter = null;
    }

    public Logger(String logFileName) {
        try {
            fileWriter = new BufferedWriter(new FileWriter(logFileName, true));
        } catch (IOException e) {
            System.err.println("ERROR: Failed to open log file: " + logFileName);
            fileWriter = null;
        }
    }

    public void log(String className, String text) {
        System.err.print("\033[1m[" + className + "]\033[0m ");
        System.err.println(text);
        logToFile(className, text);
    }

    public void logImportant(String className, String text) {
        System.err.print("\033[1;36m[" + className + "]\033[0m ");
        System.err.println("\033[0;36m" + text + "\033[0m");
        logToFile(className, text);
    }

    public void logError(String className, String text) {
        System.err.print("\033[1;31m[" + className + "]\033[0m ");
        System.err.println("\033[0;31m" + "ERROR: " + text + "\033[0m");
        logToFile(className, "ERROR: " + text);
    }

    private void logToFile(String className, String text) {
        if (fileWriter != null) {
            String timestamp = LocalTime.now().format(TIME_FORMAT);
            try {
                fileWriter.write("[" + timestamp + " " + className + "] " + text);
                fileWriter.newLine();
                fileWriter.flush();
            } catch (IOException e) {
                System.err.println("ERROR: Failed to write to log file.");
            }
        }
    }
}
