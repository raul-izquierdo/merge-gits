package es.uniovi.raul.merge.validation;

import es.uniovi.raul.merge.cli.Arguments;
import es.uniovi.raul.merge.debug.Debug;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Validates repository paths and commit messages.
 * Checks that paths exist, contain valid Git repositories, and have commits.
 */
public final class RepositoryValidator {

    /**
     * Validates the arguments.
     *
     * @param arguments the arguments to validate
     * @return a validation result
     */
    public static ValidationResult validate(Arguments arguments) {
        Debug.notNull(arguments, "arguments");

        return validate(arguments.initialRepositoryPath, arguments.solutionRepositoryPath,
                arguments.initialCommitMessage);
    }

    /**
     * Validates the initial and solution repository paths along with commit message.
     *
     * @param initialPath          the path to the initial repository
     * @param solutionPath         the path to the solution repository
     * @param initialMessage       the initial commit message
     * @return a validation result
     */
    public static ValidationResult validate(String initialPath, String solutionPath, String initialMessage) {

        Debug.notNull(initialPath, solutionPath, initialMessage);

        var errors = new ArrayList<String>();

        validateRepositoryPath(initialPath, "Initial repository", errors);
        validateRepositoryPath(solutionPath, "Solution repository", errors);

        var initialNormalized = Path.of(initialPath).toAbsolutePath().normalize();
        var solutionNormalized = Path.of(solutionPath).toAbsolutePath().normalize();
        if (initialNormalized.equals(solutionNormalized))
            errors.add("Initial and solution repositories must be different paths");

        validateCommitMessage(initialMessage, "Commit message", errors);

        if (errors.isEmpty())
            return new ValidationResult(true, List.of());

        return new ValidationResult(false, errors);
    }

    /**
     * Validates a single repository path.
     *
     * @param pathString the path to validate
     * @param label      a label for error messages
     * @return a validation result
     */
    public static ValidationResult validateRepositoryPath(String pathString, String label) {
        var errors = new ArrayList<String>();
        validateRepositoryPath(pathString, label, errors);
        if (errors.isEmpty())
            return new ValidationResult(true, List.of());
        return new ValidationResult(false, errors);
    }

    /**
     * Validates a single repository path.
     *
     * @param pathString the path to validate
     * @param label      a label for error messages
     * @param errors     list to accumulate errors
     */
    private static void validateRepositoryPath(String pathString, String label, ArrayList<String> errors) {

        if (pathString == null || pathString.isBlank()) {
            errors.add(label + " path cannot be empty");
            return;
        }

        var path = Path.of(pathString);

        if (!Files.exists(path)) {
            errors.add(label + " path does not exist: " + pathString);
            return;
        }

        if (!Files.isDirectory(path)) {
            errors.add(label + " path is not a directory: " + pathString);
            return;
        }

        var gitDir = path.resolve(".git");
        if (!Files.exists(gitDir)) {
            errors.add(label + " does not contain a .git directory: " + pathString);
            return;
        }

        if (!Files.isDirectory(gitDir)) {
            errors.add(label + " .git is not a directory: " + pathString);
            return;
        }

        if (!hasCommits(path))
            errors.add(label + " has no commits (HEAD is undefined): " + pathString);

        var branchCount = countBranches(path);
        if (branchCount > 1)
            errors.add(label + " has " + branchCount + " branches. Only repositories with a single branch are allowed");
    }

    private static void validateCommitMessage(String message, String label, ArrayList<String> errors) {
        if (message == null || message.isBlank()) {
            errors.add(label + " cannot be empty");
            return;
        }

        if (message.contains("\n") || message.contains("\r"))
            errors.add(label + " cannot contain newlines");
    }

    /**
     * Checks if the specified path contains a valid Git repository with at least one commit.
     *
     * @param repositoryPath the path to check
     * @return true if the path contains a valid repository with commits
     */
    private static boolean hasCommits(Path repositoryPath) {
        var gitDir = repositoryPath.resolve(".git").toFile();
        if (!gitDir.exists() || !gitDir.isDirectory())
            return false;

        try {
            var repository = new FileRepositoryBuilder()
                    .setGitDir(gitDir)
                    .build();

            try {
                var head = repository.resolve("HEAD");
                return head != null;
            } finally {
                repository.close();
            }
        } catch (IOException exception) {
            return false;
        }
    }

    /**
     * Counts the number of branches in the repository.
     *
     * @param repositoryPath the path to check
     * @return the number of branches, or 0 if an error occurs
     */
    private static int countBranches(Path repositoryPath) {
        var gitDir = repositoryPath.resolve(".git").toFile();
        if (!gitDir.exists() || !gitDir.isDirectory())
            return 0;

        try {
            var repository = new FileRepositoryBuilder()
                    .setGitDir(gitDir)
                    .build();

            try {
                var refs = repository.getRefDatabase().getRefsByPrefix("refs/heads/");
                return refs.size();
            } finally {
                repository.close();
            }
        } catch (IOException exception) {
            return 0;
        }
    }

}
