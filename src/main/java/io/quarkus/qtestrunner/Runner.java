package io.quarkus.qtestrunner;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class Runner {
    private final String className = Runner.class.getSimpleName();
    private List<String> commands;
    private File directory;
    private boolean okayToFail;

    public Runner(List<String> commands) {
        this(commands, null, false);
    }

    public Runner(List<String> commands, String directory) {
        this(commands, directory, false);
    }

    public Runner(List<String> commands, boolean okayToFail) {
        this(commands, null, okayToFail);
    }

    public Runner(List<String> commands, String directory, boolean okayToFail) {
        this.commands = commands;
        if (directory != null) {
            this.directory = new File(System.getProperty("user.dir"), directory);
        } else {
            this.directory = new File(System.getProperty("user.dir"));
        }
        this.okayToFail = okayToFail;
    }

    private int runOneCommand(String command) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder("sh", "-c", command);
        pb.directory(this.directory);
        pb.inheritIO();
        Process process = pb.start();
        return process.waitFor();
    }

    public void run() {
        for (String cmd : commands) {
            Options.LOGGER.logImportant(className, "Running command: " + cmd);
            try {
                int exitCode = runOneCommand(cmd);
                Options.LOGGER.log(className, "Command " + cmd + " finished with exit code: " + exitCode);
                if (exitCode != 0 && !okayToFail) {
                    Options.LOGGER.logError(className, "The command finished with non-zero exit code.");
                    System.exit(Options.RUNNER_ERROR_CODE);
                }
            } catch (Exception e) {
                Options.LOGGER.logError(className, "Exception caught while running command: " + cmd);
                System.err.println(e.getMessage());
                System.exit(Options.RUNNER_ERROR_CODE);
            }
        }
    }
}
