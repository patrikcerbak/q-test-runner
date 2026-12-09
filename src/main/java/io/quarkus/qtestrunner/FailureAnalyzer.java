package io.quarkus.qtestrunner;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class FailureAnalyzer {
    private final String className = FailureAnalyzer.class.getSimpleName();
    private List<Path> reportFiles = new ArrayList<>();

    private void addPath(String path) {
        if (path.startsWith("./")) {
            // strip the "./" prefix from the find command output, if present
            path = path.substring(2);
        }
        reportFiles.add(Path.of(path));
    }

    public FailureAnalyzer(List<String> paths) {
        for (String p : paths) {
            addPath(p);
        }
    }

    public FailureAnalyzer(Path pathToPathsFile) {
        try {
            Files.lines(pathToPathsFile).forEach(l -> addPath(l));
        } catch (Exception e) {
            Options.LOGGER.logError(className, "Exception caught while analyzing the file with paths to test reports.");
            System.err.println(e.getMessage());
            System.exit(Options.ANALYZER_ERROR_CODE);
        }
    }

    public void run() {
        Options.LOGGER.logImportant(className, "Analyzing and filtering test failures.");
        int totalSkipped = 0;
        for (Path report : reportFiles) {
            try {
                totalSkipped += process(report);
            } catch (Exception e) {
                Options.LOGGER.logError(className, "Exception caught while analyzing tests failures.");
                System.err.println(e.getMessage());
                System.exit(Options.ANALYZER_ERROR_CODE);
            }
        }
        Options.LOGGER.logImportant(className, "Converted a total of " + totalSkipped + " test failures/errors to skipped.");
    }

    private int process(Path report) throws Exception {
        Document doc = parse(report);
        Element suite = doc.getDocumentElement();

        int errors = 0;
        int failures = 0;
        for (Element testcase : children(suite, "testcase")) {
            Element problem = firstChild(testcase, "error");
            boolean isError = problem != null;
            if (problem == null) {
                problem = firstChild(testcase, "failure");
            }
            if (problem == null) {
                continue; // the test passed
            }

            // only reached for tests that failed/errored
            Optional<String> pattern = findAllowedPatternInMessage(problem);
            if (pattern.isEmpty()) {
                pattern = findAllowedPatternInStdout(testcase);
            }
            if (pattern.isEmpty()) {
                pattern = findAllowedPatternInStderr(testcase);
            }
            if (pattern.isEmpty()) {
                continue; // real test failure, no allowed pattern was matched
            }
            convertToSkipped(doc, testcase, problem, pattern.get());

            if (isError) {
                errors++;
            } else {
                failures++;
            }
        }

        // adjust the test count
        int converted = errors + failures;
        if (converted > 0) {
            adjustCounter(suite, "errors", -errors);
            adjustCounter(suite, "failures", -failures);
            adjustCounter(suite, "skipped", converted);
            write(doc, report);
        }
        return converted;
    }

    private Document parse(Path file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setExpandEntityReferences(false);
        factory.setCoalescing(false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        try (var in = Files.newInputStream(file)) {
            return builder.parse(in);
        }
    }

    private List<Element> children(Element parent, String name) {
        List<Element> result = new ArrayList<>();
        NodeList nodes = parent.getChildNodes();
        for (int i = 0; i < nodes.getLength(); i++) {
            Node n = nodes.item(i);
            if (n instanceof Element e && e.getTagName().equals(name)) {
                result.add(e);
            }
        }
        return result;
    }

    private Element firstChild(Element parent, String name) {
        List<Element> list = children(parent, name);
        return list.isEmpty() ? null : list.get(0);
    }

    private Optional<String> findAllowedPatternInMessage(Element problem) {
        return AllowList.findMatch(problem.getAttribute("message") + "\n" + problem.getTextContent());
    }

    private Optional<String> findAllowedPatternInStdout(Element testcase) {
        Element systemOut = firstChild(testcase, "system-out");
        return systemOut == null ? Optional.empty() : AllowList.findStdoutMatch(systemOut.getTextContent());
    }

    private Optional<String> findAllowedPatternInStderr(Element testcase) {
        Element systemErr = firstChild(testcase, "system-err");
        return systemErr == null ? Optional.empty() : AllowList.findStderrMatch(systemErr.getTextContent());
    }

    private void convertToSkipped(Document doc, Element testcase, Element problem, String pattern) {
        Options.LOGGER.log(className, "Skipping a test failure in " + testcase.getAttribute("classname") +
            ", because it matches this allowed pattern: " + pattern);

        StringBuilder text = new StringBuilder(note(pattern));
        text.append("\n[ERROR/FAILURE MESSAGE]\n");
        if (problem.hasAttribute("message")) {
            text.append(problem.getAttribute("message")).append("\n");
        }
        text.append(problem.getTextContent());
        Element systemOut = firstChild(testcase, "system-out");
        if (systemOut != null) {
            text.append("\n[STDOUT]\n").append(systemOut.getTextContent());
        }
        Element systemErr = firstChild(testcase, "system-err");
        if (systemErr != null) {
            text.append("\n[STDERR]\n").append(systemErr.getTextContent());
        }

        Element skipped = doc.createElement("skipped");
        
        if (problem.hasAttribute("type")) {
            skipped.setAttribute("type", problem.getAttribute("type"));
        }
        skipped.appendChild(doc.createCDATASection(text.toString()));

        testcase.replaceChild(skipped, problem);
        // all content now lives inside <skipped>, avoid duplication
        if (systemOut != null) {
            testcase.removeChild(systemOut);
        }
        if (systemErr != null) {
            testcase.removeChild(systemErr);
        }
    }

    private String note(String pattern) {
        return "[THIS TEST ORIGINALLY FAILED, BUT IT WAS CONVERTED TO SKIPPED, BECAUSE THE ERROR/STDOUT/STDERR MATCHED THIS ALLOWED PATTERN: " +
            pattern + "]\n";
    }

    private void adjustCounter(Element suite, String attribute, int delta) {
        if (delta == 0 || !suite.hasAttribute(attribute)) {
            return;
        }
        suite.setAttribute(attribute, String.valueOf(Integer.parseInt(suite.getAttribute(attribute)) + delta));
    }

    private void write(Document doc, Path file) throws Exception {
        doc.setXmlStandalone(true);
        TransformerFactory tf = TransformerFactory.newInstance();
        tf.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        tf.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
        Transformer t = tf.newTransformer();
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        t.setOutputProperty(OutputKeys.INDENT, "no"); // keep original whitespace
        try (OutputStream out = Files.newOutputStream(file)) {
            t.transform(new DOMSource(doc), new StreamResult(out));
        }
    }
}
