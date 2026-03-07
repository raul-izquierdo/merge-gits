package es.uniovi.raul.merge.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.eclipse.jgit.api.Git;

import es.uniovi.raul.merge.git.GitManager;
import es.uniovi.raul.merge.git.GitTestHelper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for RepositoriesMerger.
 * Tests the complete merge workflow using temporary Git repositories.
 */
final class RepositoriesMergerTest {

    @Test
    void mergeWithSimpleRepositories(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        var initialFiles = Map.of("exercise.txt", "exercise code");
        GitTestHelper.createTestRepository(initialRepoDir, initialFiles);

        var solutionFiles = Map.of("solution.txt", "solution code");
        GitTestHelper.createTestRepository(solutionRepoDir, solutionFiles);

        assertDoesNotThrow(() -> RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "initial code",
                msg -> {
                }));
    }

    @Test
    void mergeCreatesInitialCommit(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        var initialFiles = Map.of("file.txt", "initial content");
        GitTestHelper.createTestRepository(initialRepoDir, initialFiles);
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "custom message",
                msg -> {
                });

        var result = GitManager.readFilesFromHead(solutionRepoDir);
        assertTrue(result.containsKey("file.txt"));
    }

    @Test
    void mergeLeavesSolutionCodeUnstaged(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        Files.createDirectory(initialRepoDir);
        Files.createDirectory(solutionRepoDir);

        GitTestHelper.createTestRepository(initialRepoDir, Map.of("exercise.txt", "exercise code"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution code"));

        RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "initial code",
                msg -> {
                });

        try (var git = Git.open(solutionRepoDir.toFile())) {
            var status = git.status().call();

            assertTrue(status.getAdded().isEmpty());
            assertTrue(status.getChanged().isEmpty());
            assertTrue(status.getRemoved().isEmpty());
            assertTrue(status.getUntracked().contains("solution.txt"));
            assertTrue(Files.exists(solutionRepoDir.resolve("solution.txt")));
        }
    }

    @Test
    void mergeReportsProgress(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        GitTestHelper.createTestRepository(initialRepoDir, Map.of("file.txt", "content"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        var progressMessages = new ArrayList<String>();
        RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "message",
                progressMessages::add);

        assertTrue(progressMessages.size() > 0);
        assertTrue(progressMessages.stream().anyMatch(msg -> msg.toLowerCase().contains("merge")));
    }

    @Test
    void mergeWithMultipleFilesInInitialRepo(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        var initialFiles = Map.of(
                "file1.txt", "content1",
                "dir/file2.txt", "content2");
        GitTestHelper.createTestRepository(initialRepoDir, initialFiles);
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("old.txt", "old"));

        RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "initial",
                msg -> {
                });

        var result = GitManager.readFilesFromHead(solutionRepoDir);
        assertEquals(2, result.size());
        assertTrue(result.containsKey("file1.txt"));
        assertTrue(result.containsKey("dir/file2.txt"));
    }

    @Test
    void mergeWithCustomCommitMessage(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        GitTestHelper.createTestRepository(initialRepoDir, Map.of("file.txt", "content"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        assertDoesNotThrow(() -> RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "custom initial message",
                msg -> {
                }));
    }

    @Test
    void mergeWithNullProgressReporterThrowsException(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        GitTestHelper.createTestRepository(initialRepoDir, Map.of("file.txt", "content"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        assertThrows(Exception.class, () -> RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "message",
                null));
    }

    @Test
    void mergePreservesInitialRepositoryContent(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        var initialContent = Map.of("exercise.txt", "exercise");
        GitTestHelper.createTestRepository(initialRepoDir, initialContent);
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        RepositoriesMerger.merge(
                initialRepoDir,
                solutionRepoDir,
                "initial",
                msg -> {
                });

        var result = GitManager.readFilesFromHead(initialRepoDir);
        assertTrue(result.containsKey("exercise.txt"));
    }

}
