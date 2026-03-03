package es.uniovi.raul.merge.validation;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import org.eclipse.jgit.storage.file.FileRepositoryBuilder;

import es.uniovi.raul.merge.cli.Arguments;
import es.uniovi.raul.merge.debug.Debug;

/**
 * Validates inputs used by the merge process.
 */
public final class RepositoryValidator {

    /**
     * Validates CLI arguments by checking both repository paths and the initial commit message.
     *
     * It is a shorthand for {@link #validateArguments(String, String, String)} that extracts the relevant fields from the arguments object.
     *
     * @param arguments the arguments to validate
     * @return a list of error messages (empty if valid)
     */
    public static List<String> validate(Arguments arguments) {
        Debug.notNull(arguments, "arguments");

        return validateArguments(arguments.initialRepositoryPath,
                arguments.solutionRepositoryPath,
                arguments.initialCommitMessage);
    }

    /**
     * Validates CLI arguments by checking both repository paths and the initial commit message.
     * <p>
     * The repository paths are validated by checking they exist, contain a .git directory, and have at least one commit. It also checks the paths are different.
     * <p>
     * The commit message is validated by checking it is non-empty and single-line.
     *
     * @param initialPath    the path to the initial repository
     * @param solutionPath   the path to the solution repository
     * @param initialMessage the initial commit message
     * @return a list of error messages (empty if valid)
     */
    public static List<String> validateArguments(String initialPath, String solutionPath, String initialMessage) {

        var errors = new ArrayList<String>();

        errors.addAll(validateRepository(initialPath, "Initial repository"));
        errors.addAll(validateRepository(solutionPath, "Solution repository"));
        if (!errors.isEmpty())
            return errors;

        var initialNormalized = Path.of(initialPath).toAbsolutePath().normalize();
        var solutionNormalized = Path.of(solutionPath).toAbsolutePath().normalize();
        if (initialNormalized.equals(solutionNormalized))
            errors.add("Initial and solution repositories must be different paths");

        errors.addAll(validateCommitMessage(initialMessage));

        return errors;
    }

    /**
     * Checks the path exists, is a directory, contains a '.git' directory, and has at least one commit.
     *
     * @param repositoryPath the path to validate
     * @param repositoryLabel      a label for error messages
     * @return a list of error messages (empty if valid)
     */
    public static List<String> validateRepository(String repositoryPath, String repositoryLabel) {
        List<String> errors = new ArrayList<>();

        if (repositoryPath == null || repositoryPath.isBlank()) {
            errors.add(repositoryLabel + " path cannot be empty");
            return errors;
        }

        var path = Path.of(repositoryPath);

        if (!Files.exists(path)) {
            errors.add(repositoryLabel + " path does not exist: " + repositoryPath);
            return errors;
        }

        if (!Files.isDirectory(path)) {
            errors.add(repositoryLabel + " path is not a directory: " + repositoryPath);
            return errors;
        }

        var gitDir = path.resolve(".git");
        if (!Files.exists(gitDir)) {
            errors.add(repositoryLabel + " does not contain a .git directory: " + repositoryPath);
            return errors;
        }

        if (!Files.isDirectory(gitDir)) {
            errors.add(repositoryLabel + " .git is not a directory: " + repositoryPath);
            return errors;
        }

        if (!hasCommits(path))
            errors.add(repositoryLabel + " has no commits (HEAD is undefined): " + repositoryPath);

        return errors;
    }

    // Validates a commit message by checking it is non-empty and does not contain newlines.
    // Returns a list of error messages (empty if valid).
    private static List<String> validateCommitMessage(String message) {

        var errors = new ArrayList<String>();

        if (message == null || message.isBlank()) {
            errors.add("Commit message cannot be blank");
            return errors;
        }

        if (message.contains("\n") || message.contains("\r"))
            errors.add("Commit message cannot contain newlines");

        return errors;

    }

    // Checks whether the repository has at least one commit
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
