package es.uniovi.raul.merge.configuration;

import static java.nio.file.StandardOpenOption.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import javax.swing.JOptionPane;

import es.uniovi.raul.merge.cli.Arguments;
import es.uniovi.raul.merge.validation.*;

/**
 * Handles configuration files.
 */
public class ConfigurationFileManager {
    public static final String INITIAL_REPO_KEY = "initialRepository";
    public static final String MESSAGE_KEY = "initialMessage";

    /**
     * Saves configuration in the specified directory.
     *
    * @param workingDirectory the directory where the properties file should be saved (solution repository)
    * @param initialRepository path to the initial repository (absolute path)
    * @param initialMessage commit message
    * @return true if configuration was saved successfully
     */
    public static boolean saveConfiguration(Path workingDirectory, String initialRepository,
            String initialMessage, String configFilename) {
        try {
            Path configPath = workingDirectory.resolve(configFilename);
            Properties properties = new Properties();

            // Convert absolute path to relative (or fallback to absolute if on different drives)
            properties.setProperty(INITIAL_REPO_KEY, makeRelative(workingDirectory, Paths.get(initialRepository)));
            properties.setProperty(MESSAGE_KEY, initialMessage);

            try (var output = Files.newOutputStream(configPath, CREATE, TRUNCATE_EXISTING)) {
                properties.store(output, "Configuration for merge-gits application");
            }

            return true;
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null,
                    "Error saving configuration: " + e.getMessage(),
                    "Configuration Error",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    /**
    * Loads configuration from the specified directory.
    *
    * @param workingDirectory the directory where the properties file should be loaded from (solution repository)
    * @return Optional containing Arguments if configuration exists and is valid, empty otherwise
    */
    public static Optional<Arguments> loadConfiguration(Path workingDirectory, String configFilename) {
        try {
            Path configPath = workingDirectory.resolve(configFilename);
            if (!Files.exists(configPath)) {
                System.err.printf("%n[Configuration file %s not found in %s]%n", configFilename, workingDirectory);
                return Optional.empty();
            }

            Properties properties = new Properties();
            try (var input = Files.newInputStream(configPath)) {
                properties.load(input);
            }

            String initialRepo = properties.getProperty(INITIAL_REPO_KEY);
            String message = properties.getProperty(MESSAGE_KEY);

            if (initialRepo == null || message == null) {
                System.err.printf("%n[Configuration file %s is missing required keys. Expected keys: '%s', '%s']%n",
                        configFilename, INITIAL_REPO_KEY, MESSAGE_KEY);
                return Optional.empty();
            }

            // Resolve relative path to absolute path
            String resolvedInitialRepo = resolveIfRelative(workingDirectory, initialRepo);
            var arguments = new Arguments(resolvedInitialRepo, workingDirectory.toString(), message);

            var errors = RepositoryValidator.validate(arguments);
            if (!errors.isEmpty()) {
                System.err.println("\n[Errors in configuration file " + configFilename + ":]");
                for (var error : errors)
                    System.err.println("  - " + error);
                System.err.println();
                return Optional.empty();
            }

            return Optional.of(arguments);

        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /**
    * Converts the initialRepository absolute path to a path relative to the solution repository directory.
    * If the paths are on different drives/partitions, returns the absolute path as a fallback.
    * <p>
    * Example:
    * - solutionRepoPath: /home/user/solution-repo
    * - initialRepoPath: /home/user/initial-repo
    * Result: ../initial-repo
    *
    * @param solutionRepoPath the solution repository directory path
    * @param initialRepoPath the initial repository directory path
    * @return the relative path from solutionRepoPath to initialRepoPath, or the absolute path as fallback
    */
    private static String makeRelative(Path solutionRepoPath, Path initialRepoPath) {
        try {
            return solutionRepoPath.relativize(initialRepoPath).toString();
        } catch (IllegalArgumentException e) {
            // Paths are on different drives/partitions on Windows, fall back to absolute path
            return initialRepoPath.toString();
        }
    }

    /**
     * Resolves a path that might be relative to the solution repository directory.
     * If the path is relative, it is resolved against the solutionRepoPath.
     * If the path is absolute, it is returned as-is.
     * <p>
     * Example:
     * - solutionRepoPath: /home/user/solution-repo
     * - pathString: ../initial-repo
     * Result: /home/user/initial-repo
     *
     * @param solutionRepoPath the solution repository directory path
     * @param pathString the path string (may be relative or absolute)
     * @return an absolute path
     */
    private static String resolveIfRelative(Path solutionRepoPath, String pathString) {
        Path path = Paths.get(pathString);
        if (path.isAbsolute())
            return pathString;

        // Path is relative; resolve it against the solution repository directory
        Path resolvedPath = solutionRepoPath.resolve(path);
        return resolvedPath.toString();
    }
}
