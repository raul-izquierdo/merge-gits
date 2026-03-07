package es.uniovi.raul.merge.core;

import static es.uniovi.raul.merge.git.GitManager.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;

import es.uniovi.raul.merge.debug.Debug;
import es.uniovi.raul.merge.git.GitManager;

/**
 * Merges two Git repositories: an initial repository and a solution repository.
 * Preserves the .git folder and solution files, creating only the initial commit.
 */
public class RepositoriesMerger {

    /**
     * Merges the initial and solution repositories.
     * Preserves the .git folder and solution files, creates only the initial commit.
     * Solution files remain untouched in the working directory and will appear as unstaged changes.
     *
     * @param initialPath          the path to the initial repository
     * @param solutionPath         the path to the solution repository
     * @param initialMessage       the commit message for the initial code
     * @param progressReporter     consumer for progress messages (can't be null)
     * @throws IOException if an error occurs during the merge
     */
    public static void merge(
            Path initialPath,
            Path solutionPath,
            String initialMessage,
            Consumer<String> progressReporter) throws IOException {

        Debug.notNull(initialPath, solutionPath, initialMessage, progressReporter);

        progressReporter.accept("Reading solution repository branch name...");
        final var branchName = GitManager.getCurrentBranchName(solutionPath);

        progressReporter.accept("Reading initial repository files...");
        final var initialFiles = GitManager.readFilesFromHead(initialPath);

        progressReporter.accept("Resetting repository and creating initial commit...");
        resetAndCreateInitialCommit(
                solutionPath,
                initialFiles,
                initialMessage,
                branchName,
                progressReporter);

        resetIndexToHead(solutionPath);

        progressReporter.accept("Merge completed. Solution files are unstaged and ready to commit.");
    }

}
