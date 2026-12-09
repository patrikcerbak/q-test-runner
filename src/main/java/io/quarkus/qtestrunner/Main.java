package io.quarkus.qtestrunner;

import java.nio.file.Path;
import java.util.List;

class Main {
    public static void main(String[] args) {
        Options.setupVariables(args);

        Runner sr = new Runner(Commands.SETUP_COMMANDS);
        sr.run();

        Runner pr = new Runner(Commands.PATCH_COMMANDS, "quarkus");
        pr.run();

        Runner br = new Runner(Commands.BUILD_COMMANDS, "quarkus");
        br.run();

        List<String> testCommands = Modules.getModules(Options.Q_VERSION)
                .stream()
                .map(module -> Commands.TEST_COMMAND + module)
                .toList();
        Runner tr = new Runner(testCommands, "quarkus", true);
        tr.run();

        Runner atr = new Runner(Commands.AFTER_TEST_COMMANDS);
        atr.run();

        FailureAnalyzer fa = new FailureAnalyzer(Path.of("report-list.txt"));
        fa.run();
    }
}
