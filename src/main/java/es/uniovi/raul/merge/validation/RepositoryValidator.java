package es.uniovi.raul.merge.validation;

import es.uniovi.raul.merge.cli.Arguments;
import es.uniovi.raul.merge.debug.Debug;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Validates repository inputs used by the merge process.
 * Ensures repository paths exist, point to directories with a .git folder,
 * contain at least one commit, and that the commit message is non-empty
 * and single-line.
 */
public final class RepositoryValidator {

    /**
     * Validates CLI arguments by checking both repository paths and the
     * initial commit message derived from the provided arguments.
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
     * Validates two repository paths and a commit message.
     * Checks each path is non-empty, exists, is a directory, contains a
     * .git directory, and has at least one commit; also checks the paths are
     * different, and that the commit message is non-empty and single-line.
     *
     * @param initialPath    the path to the initial repository
     * @param solutionPath   the path to the solution repository
     * @param initialMessage the initial commit message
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
     * Checks the path is non-empty, exists, is a directory, contains a
     * .git directory, and has at least one commit.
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
     * Validates a single repository path and appends any errors.
     * Checks the path is non-empty, exists, is a directory, contains a
     * .git directory, and has at least one commit.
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
     * Checks whether the repository has at least one commit by resolving HEAD
     * in the .git directory for the provided path.
     *
     * @param repositoryPath the path to check
     * @return true if HEAD can be resolved for the repository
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

}
