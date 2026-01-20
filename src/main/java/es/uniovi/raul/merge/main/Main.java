package es.uniovi.raul.merge.main;

import static es.uniovi.raul.merge.cli.Arguments.*;
import static es.uniovi.raul.merge.configuration.ConfigurationFileManager.*;
import static es.uniovi.raul.merge.core.RepositoriesMerger.*;

import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

import es.uniovi.raul.merge.cli.*;
import es.uniovi.raul.merge.git.GitManager;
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

        if (!checkBranches(arguments, System.out::println))
            System.exit(1);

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

    /**
     * Checks and displays branch information for both repositories.
     * Warns user if multiple branches exist and asks for confirmation.
     *
     * @param arguments the arguments containing repository paths
     * @param reporter  consumer to report progress messages
     * @return true if should proceed, false if user chose to abort
     */
    private static boolean checkBranches(Arguments arguments, Consumer<String> reporter) {
        try {
            var initialPath = Path.of(arguments.initialRepositoryPath);
            var solutionPath = Path.of(arguments.solutionRepositoryPath);

            // Get current branches
            var initialBranch = GitManager.readBranchName(initialPath);
            var solutionBranch = GitManager.readBranchName(solutionPath);

            // Get folder names (not full path)
            var initialFolder = initialPath.getFileName().toString();
            var solutionFolder = solutionPath.getFileName().toString();

            reporter.accept(
                    "Using branch \"" + initialBranch + "\" in the initial repository \"" + initialFolder + "\"");
            reporter.accept(
                    "Using branch \"" + solutionBranch + "\" in the solution repository \"" + solutionFolder + "\"");

            boolean hasWarning = warnIfMultipleBranches(initialPath, initialFolder, "initial", reporter);
            hasWarning |= warnIfMultipleBranches(solutionPath, solutionFolder, "solution", reporter);

            if (hasWarning)
                return askUserToProceed();

            return true;

        } catch (Exception exception) {
            System.err.println("Error checking branches: " + exception.getMessage());
            return false;
        }
    }

    /**
     * Warns if the repository has multiple branches.
     *
     * @param repositoryPath the repository path
     * @param folderName     the folder name for display
     * @param repoType       the repository type ("initial" or "solution")
     * @param reporter       consumer to report messages
     * @return true if warning was issued, false otherwise
     */
    private static boolean warnIfMultipleBranches(Path repositoryPath, String folderName, String repoType,
            Consumer<String> reporter) {
        var branches = GitManager.listBranches(repositoryPath);
        if (branches.size() > 1) {
            reporter.accept("WARNING: The " + repoType + " repository \"" + folderName + "\" has "
                    + branches.size() + " branches: " + String.join(", ", branches));
            return true;
        }
        return false;
    }

    /**
     * Asks the user whether to proceed with current branches or abort.
     *
     * @return true if user wants to proceed, false if user wants to abort
     */
    private static boolean askUserToProceed() {
        System.out.print("""
                Do you want to proceed with the current branches?
                  [Y]es - Continue with the merge
                  [N]o  - Abort (you can checkout different branches and run the program again)
                Your choice: """);

        var input = new Scanner(System.in).nextLine().trim().toLowerCase();
        return input.equals("y") || input.equals("yes");
    }
}
