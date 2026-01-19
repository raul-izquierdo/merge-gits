package es.uniovi.raul.merge.main;

import static es.uniovi.raul.merge.cli.Arguments.*;
import static es.uniovi.raul.merge.configuration.ConfigurationFileManager.*;
import static es.uniovi.raul.merge.core.RepositoriesMerger.*;

import java.nio.file.Path;
import java.util.Optional;

import es.uniovi.raul.merge.cli.*;
import es.uniovi.raul.merge.gui.ParametersWindow;

/**
 * Entry point for the application.
 * Orchestrates parameter collection (CLI or GUI) and the merge process.
 */
public class Main {
    private static final String CONFIG_FILENAME = "merge-gits.properties";

    public static void main(String[] args) {

        var optionalArguments = getArguments(args);

        if (optionalArguments.isEmpty())
            System.exit(1);

        Arguments arguments = optionalArguments.get();

        try {
            merge(Path.of(arguments.initialRepositoryPath),
                    Path.of(arguments.solutionRepositoryPath),
                    arguments.initialCommitMessage,
                    System.out::println);

            System.out.println("\nMerge completed successfully!");
            System.exit(0);

        } catch (Exception exception) {
            System.err.println("\nError during merge: " + exception.getMessage());
            System.exit(2);
        }
    }

    private static Optional<Arguments> getArguments(String[] args) {

        Arguments arguments;
        Optional<Arguments> empty = Optional.empty();
        if (args.length == 0) {
            var workingDir = Path.of(System.getProperty("user.dir"));
            var optionalConfig = loadConfiguration(workingDir, DEFAULT_COMMIT_MESSAGE, CONFIG_FILENAME);

            if (optionalConfig.isPresent()) {
                System.out.println("✓ Using configuration from " + CONFIG_FILENAME);
                arguments = optionalConfig.get();

            } else {
                // Fall back to GUI if no config file found
                arguments = openWindow(DEFAULT_COMMIT_MESSAGE, CONFIG_FILENAME);
                if (arguments == null)
                    return empty;
            }

        } else {
            var optionalArguments = ArgumentsParser.parse(args);
            if (optionalArguments.isEmpty())
                return empty;
            arguments = optionalArguments.get();
        }
        return Optional.of(arguments);
    }

    private static Arguments openWindow(String defaultInitialMessage, String configFilename) {
        var dialog = new ParametersWindow(defaultInitialMessage, configFilename);
        dialog.setVisible(true); // Blocks until dispose() is called
        return dialog.getArguments();
    }
}
