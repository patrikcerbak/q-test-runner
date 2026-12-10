package io.quarkus.qtestrunner;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class ReportFinder {
    private final String className = ReportFinder.class.getSimpleName();
    private Path integrationTestsDir = null;

    public ReportFinder(Path integrationTestsDir) {
        this.integrationTestsDir = integrationTestsDir;
    }

    public List<String> findReports() {
        List<String> reports = new ArrayList<>();
        if (integrationTestsDir == null || !Files.isDirectory(integrationTestsDir)) {
            return reports;
        }
        try (DirectoryStream<Path> modules = Files.newDirectoryStream(integrationTestsDir, Files::isDirectory)) {
            for (Path module : modules) {
                Path target = module.resolve("target");
                if (!Files.isDirectory(target)) {
                    continue;
                }
                try (DirectoryStream<Path> reportDirs = Files.newDirectoryStream(target, "*-reports")) {
                    for (Path reportDir : reportDirs) {
                        if (!Files.isDirectory(reportDir)) {
                            continue;
                        }
                        try (Stream<Path> files = Files.walk(reportDir)) {
                            files.filter(f -> Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS))
                                    .filter(f -> f.getFileName().toString().endsWith(".xml"))
                                    .forEach(f -> reports.add(f.toString()));
                        }
                    }
                }
            }
        } catch (Exception e) {
            Options.LOGGER.logError(className, "Exception caught while collecting test reports.");
            System.err.println(e.getMessage());
            System.exit(Options.FINDER_ERROR_CODE);
        }

        return reports;
    }
}
