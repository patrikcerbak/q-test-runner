package io.quarkus.qtestrunner;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

public class AllowList {
    private static final List<String> ALLOWED_PATTERNS = Arrays.asList(
        "Can't get Docker image:\\sRemoteDockerImage\\(imageName=docker\\.io/",
        "Can't get Docker image:\\sRemoteDockerImage\\(imageName=quay\\.io/",
        "Can't get Docker image:\\sRemoteDockerImage\\(imageName=consul:",
        "Can't get Docker image:\\sRemoteDockerImage\\(imageName=postgres:",
        "Can't get Docker image:\\sRemoteDockerImage\\(imageName=redis/redis-stack:",
        "Failed to verify that image '[a-zA-Z0-9/\\-\\.:]+' is a compatible substitute for '[a-zA-Z0-9/\\-\\.:]+'\\. This generally means that you are trying to use an image that Testcontainers has not been designed to use\\.",
        "Could not GET 'https://repo\\.maven\\.apache\\.org/maven2/[a-zA-Z0-9/\\-\\.]+'\\.\\sReceived status code 429 from server: Too Many Requests",
        "Could not HEAD 'https://repo\\.maven\\.apache\\.org/maven2/[a-zA-Z0-9/\\-\\.]+'\\.\\sReceived status code 429 from server: Too Many Requests"
    );

    private static final List<String> ALLOWED_STDOUT_PATTERNS = Arrays.asList(
        "Failed to get resource:\\sGET\\.\\s\\[HTTP HTTP/1\\.1 429 Too Many Requests: https://repo\\.maven\\.apache\\.org/maven2/",
        "Failed to get resource:\\sHEAD\\.\\s\\[HTTP HTTP/1\\.1 429 Too Many Requests: https://repo\\.maven\\.apache\\.org/maven2/",
        "Could not GET 'https://repo\\.maven\\.apache\\.org/maven2/[a-zA-Z0-9/\\-\\.]+'\\.\\sReceived status code 429 from server: Too Many Requests",
        "Could not HEAD 'https://repo\\.maven\\.apache\\.org/maven2/[a-zA-Z0-9/\\-\\.]+'\\.\\sReceived status code 429 from server: Too Many Requests"
    );

    private static final List<String> ALLOWED_STDERR_PATTERNS = Arrays.asList(
        // a place for STDERR allowed patterns
    );

    private static Optional<String> find(List<String> patterns, String text) {
        List<Pattern> compiledPatterns = patterns.stream().map(Pattern::compile).toList();
        for (Pattern p : compiledPatterns) {
            if (p.matcher(text).find()) {
                return Optional.of(p.pattern());
            }
        }
        return Optional.empty();
    }

    public static Optional<String> findMatch(String text) {
        List<String> ALL_PATTERNS = ALLOWED_PATTERNS;
        // a place for conditionally appending patterns to the base allowed patterns
        return find(ALL_PATTERNS, text);
    }

    public static Optional<String> findStdoutMatch(String text) {
        List<String> ALL_STDOUT_PATTERNS = ALLOWED_STDOUT_PATTERNS;
        // a place for conditionally appending patterns to the base allowed patterns
        return find(ALL_STDOUT_PATTERNS, text);
    }

    public static Optional<String> findStderrMatch(String text) {
        List<String> ALL_STDERR_PATTERNS = ALLOWED_STDERR_PATTERNS;
        // a place for conditionally appending patterns to the base allowed patterns
        return find(ALL_STDERR_PATTERNS, text);
    }
}
