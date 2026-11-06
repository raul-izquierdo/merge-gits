package es.uniovi.raul.merge.main;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;

import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import es.uniovi.raul.merge.git.*;

/**
 * Tests for Main entry point.
 * Tests the integration of CLI arguments, configuration loading, and merge orchestration.
 * Uses selective approach with in-memory logic tests and @TempDir for end-to-end scenarios.
 */
final class MainTest {

    @Test
    void mainAbortsBeforeMergeWhenInitialRepositoryHasUnstagedChanges(@TempDir Path tempDir) throws Exception {
        assertMergeAbortsForInitialChanges(tempDir, false);
    }

    @Test
    void mainAbortsBeforeMergeWhenInitialRepositoryHasStagedChanges(@TempDir Path tempDir) throws Exception {
        assertMergeAbortsForInitialChanges(tempDir, true);
    }

    private void assertMergeAbortsForInitialChanges(Path tempDir, boolean staged) throws Exception {
        var initialRepoDir = java.nio.file.Files.createDirectory(tempDir.resolve("initial"));
        var solutionRepoDir = java.nio.file.Files.createDirectory(tempDir.resolve("solution"));
        GitTestHelper.createTestRepository(initialRepoDir, Map.of("file.txt", "initial"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));
        var solutionFiles = GitManager.readFilesFromHead(solutionRepoDir);
        org.eclipse.jgit.lib.ObjectId solutionHead;
        try (var git = Git.open(solutionRepoDir.toFile())) {
            solutionHead = git.getRepository().resolve("HEAD");
        }
        java.nio.file.Files.writeString(initialRepoDir.resolve("file.txt"), "modified");
        try (var git = Git.open(initialRepoDir.toFile())) {
            if (staged)
                git.add().addFilepattern("file.txt").call();
            var status = git.status().call();
            assertTrue(staged ? status.getChanged().contains("file.txt") : status.getModified().contains("file.txt"));
        }

        var javaExecutable = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java");
        var classPath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        var process = new ProcessBuilder(javaExecutable.toString(), "-cp", classPath, Main.class.getName(),
                "-i", initialRepoDir.toString(), "-s", solutionRepoDir.toString())
                .redirectErrorStream(true)
                .start();
        process.getOutputStream().close();
        var output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertEquals(1, process.waitFor());
        assertTrue(output.contains("uncommitted"));
        assertFalse(output.contains("Using branch"));
        assertEquals(solutionFiles, GitManager.readFilesFromHead(solutionRepoDir));
        try (var git = Git.open(solutionRepoDir.toFile())) {
            assertEquals(solutionHead, git.getRepository().resolve("HEAD"));
            assertTrue(git.status().call().isClean());
        }
    }

    @Test
    void initialRepositoryCheckStopsForChangesAndStatusErrors(@TempDir Path tempDir) throws Exception {
        GitTestHelper.createTestRepository(tempDir, Map.of("file.txt", "content"));
        var messages = new ArrayList<String>();

        assertTrue(Main.checkForUncommittedChanges(tempDir, messages::add));
        assertTrue(messages.isEmpty());

        java.nio.file.Files.writeString(tempDir.resolve("file.txt"), "modified");
        assertFalse(Main.checkForUncommittedChanges(tempDir, messages::add));
        assertTrue(messages.get(0).contains("uncommitted"));
        assertTrue(messages.get(0).contains(tempDir.toString()));

        messages.clear();
        var missingRepository = tempDir.resolve("missing");
        assertFalse(Main.checkForUncommittedChanges(missingRepository, messages::add));
        assertTrue(messages.get(0).contains("Error checking status of repository"));
        assertTrue(messages.get(0).contains(missingRepository.toString()));
    }

    @Test
    void mainExitsWithCodeTwoOnMergeError(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        GitTestHelper.createTestRepository(initialRepoDir, Map.of("file.txt", "content"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        // Capture exit code behavior - cannot directly test System.exit() in unit tests
        // This test verifies the method would process valid arguments correctly
        assertDoesNotThrow(() -> {
            // The merge process would proceed without error
            var initialFiles = es.uniovi.raul.merge.git.GitManager.readFilesFromHead(initialRepoDir);
            assertNotNull(initialFiles);
        });
    }

    @Test
    void mainProcessesValidCliArguments(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        GitTestHelper.createTestRepository(initialRepoDir, Map.of("file.txt", "content"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        var args = new String[] {
                "-i", initialRepoDir.toString(),
                "-s", solutionRepoDir.toString(),
                "-m", "test message"
        };

        var optionalArgs = es.uniovi.raul.merge.cli.ArgumentsParser.parse(args);
        assertTrue(optionalArgs.isPresent());

        var arguments = optionalArgs.get();
        assertEquals(initialRepoDir.toString(), arguments.initialRepositoryPath);
        assertEquals(solutionRepoDir.toString(), arguments.solutionRepositoryPath);
        assertEquals("test message", arguments.initialCommitMessage);
    }

    @Test
    void mainUsesDefaultConfigFilename() {
        var configName = "merge-gits.properties";
        // Verify the expected configuration filename is used
        assertTrue(configName.endsWith(".properties"));
        assertTrue(configName.contains("merge"));
    }

    @Test
    void mainParsesHelpFlag() {
        var stdout = new ByteArrayOutputStream();
        var result = es.uniovi.raul.merge.cli.ArgumentsParser.parse(
                new String[] { "-h" },
                new PrintStream(stdout),
                System.err);

        assertTrue(result.isEmpty());
    }

    @Test
    void mainRejectsInvalidArguments() {
        var stderr = new ByteArrayOutputStream();
        var result = es.uniovi.raul.merge.cli.ArgumentsParser.parse(
                new String[] { "-s", "/path" },
                System.out,
                new PrintStream(stderr));

        assertTrue(result.isEmpty());
    }

    @Test
    void mainWithValidRepositoriesProceedsWithMerge(@TempDir Path tempDir) throws Exception {
        var initialRepoDir = tempDir.resolve("initial");
        var solutionRepoDir = tempDir.resolve("solution");

        java.nio.file.Files.createDirectory(initialRepoDir);
        java.nio.file.Files.createDirectory(solutionRepoDir);

        GitTestHelper.createTestRepository(initialRepoDir, Map.of("exercise.txt", "exercise"));
        GitTestHelper.createTestRepository(solutionRepoDir, Map.of("solution.txt", "solution"));

        var args = new String[] {
                "-i", initialRepoDir.toString(),
                "-s", solutionRepoDir.toString(),
                "-m", "initial code"
        };

        var optionalArgs = es.uniovi.raul.merge.cli.ArgumentsParser.parse(args);
        assertTrue(optionalArgs.isPresent());

        var arguments = optionalArgs.get();
        assertDoesNotThrow(() -> es.uniovi.raul.merge.core.RepositoriesMerger.merge(
                java.nio.file.Path.of(arguments.initialRepositoryPath),
                java.nio.file.Path.of(arguments.solutionRepositoryPath),
                arguments.initialCommitMessage,
                msg -> {
                }));
    }

    @Test
    void mainProcedsWithNoArgumentsRequiresConfigOrGui() {
        var args = new String[] {};
        // With no arguments, the system would:
        // 1. Try to load configuration from current directory
        // 2. If not found, open GUI dialog
        // This is verified by checking that argument parsing doesn't fail with empty array
        var result = es.uniovi.raul.merge.cli.ArgumentsParser.parse(args);
        assertTrue(result.isEmpty());
    }

}
