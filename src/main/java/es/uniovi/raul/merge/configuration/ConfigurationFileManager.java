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
    * @param initialRepository path to the initial repository
    * @param initialMessage commit message
    * @return true if configuration was saved successfully
     */
    public static boolean saveConfiguration(Path workingDirectory, String initialRepository,
            String initialMessage, String configFilename) {
        try {
            Path configPath = workingDirectory.resolve(configFilename);
            Properties properties = new Properties();
            properties.setProperty(INITIAL_REPO_KEY, initialRepository);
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

            var arguments = new Arguments(initialRepo, workingDirectory.toString(), message);

            ValidationResult validationResult = RepositoryValidator.validate(arguments);
            if (!validationResult.valid()) {
                System.err.println("\n[Errors in configuration file " + configFilename + ":]");
                for (var error : validationResult.errors())
                    System.err.println("  - " + error);
                System.err.println();
                return Optional.empty();
            }

            return Optional.of(arguments);

        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

}
