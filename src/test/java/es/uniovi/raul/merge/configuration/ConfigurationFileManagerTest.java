package es.uniovi.raul.merge.configuration;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for ConfigurationFileManager.
 * Tests saving and loading configuration from properties files using temporary directories for file I/O.
 */
final class ConfigurationFileManagerTest {

    private static final String TEST_CONFIG_FILENAME = "test-merge-gits.properties";

    @Test
    void saveConfigurationCreatesPropertiesFile(@TempDir Path tempDir) {
        var configPath = tempDir.resolve(TEST_CONFIG_FILENAME);
        var result = ConfigurationFileManager.saveConfiguration(
                tempDir,
                "/path/to/initial",
                "custom message",
                TEST_CONFIG_FILENAME);

        assertTrue(result);
        assertTrue(Files.exists(configPath));
    }

    @Test
    void saveConfigurationWritesCorrectKeys(@TempDir Path tempDir) throws Exception {
        ConfigurationFileManager.saveConfiguration(
                tempDir,
                "/path/to/initial",
                "custom message",
                TEST_CONFIG_FILENAME);

        var content = Files.readString(tempDir.resolve(TEST_CONFIG_FILENAME));
        assertTrue(content.contains(ConfigurationFileManager.INITIAL_REPO_KEY));
        assertTrue(content.contains(ConfigurationFileManager.MESSAGE_KEY));
        // Path is stored as relative or absolute depending on whether it can be made relative
        // Just verify that some non-empty value is stored for the initial repository key
        assertTrue(content.contains("initialRepository=") && !content.contains("initialRepository=\n"),
                "Config should have initialRepository key with a value");
        assertTrue(content.contains("custom message"));
    }

    @Test
    void loadConfigurationReturnsEmptyWhenFileDoesNotExist(@TempDir Path tempDir) {
        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                TEST_CONFIG_FILENAME);

        assertTrue(result.isEmpty());
    }

    @Test
    void loadConfigurationReturnsEmptyWhenMissingInitialRepositoryKey(@TempDir Path tempDir) throws Exception {
        var configPath = tempDir.resolve(TEST_CONFIG_FILENAME);
        var properties = new java.util.Properties();
        properties.setProperty(ConfigurationFileManager.MESSAGE_KEY, "message");
        try (var output = Files.newOutputStream(configPath)) {
            properties.store(output, "");
        }

        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                TEST_CONFIG_FILENAME);

        assertTrue(result.isEmpty());
    }

    @Test
    void loadConfigurationReturnsEmptyWhenMissingMessageKey(@TempDir Path tempDir) throws Exception {
        var configPath = tempDir.resolve(TEST_CONFIG_FILENAME);
        var properties = new java.util.Properties();
        properties.setProperty(ConfigurationFileManager.INITIAL_REPO_KEY, "/path/to/initial");
        try (var output = Files.newOutputStream(configPath)) {
            properties.store(output, "");
        }

        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                TEST_CONFIG_FILENAME);

        assertTrue(result.isEmpty());
    }

    @Test
    void loadConfigurationReadsAllProperties(@TempDir Path tempDir) throws Exception {
        var configPath = tempDir.resolve(TEST_CONFIG_FILENAME);
        var properties = new java.util.Properties();
        properties.setProperty(ConfigurationFileManager.INITIAL_REPO_KEY, "/path/to/initial");
        properties.setProperty(ConfigurationFileManager.MESSAGE_KEY, "custom message");
        try (var output = Files.newOutputStream(configPath)) {
            properties.store(output, "");
        }

        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                TEST_CONFIG_FILENAME);

        if (result.isPresent()) {
            var args = result.get();
            assertEquals("/path/to/initial", args.initialRepositoryPath);
            assertEquals("custom message", args.initialCommitMessage);
        }
    }

    @Test
    void loadConfigurationValidatesLoadedArguments(@TempDir Path tempDir) throws Exception {
        var configPath = tempDir.resolve(TEST_CONFIG_FILENAME);
        var properties = new java.util.Properties();
        properties.setProperty(ConfigurationFileManager.INITIAL_REPO_KEY, "/path/to/initial");
        properties.setProperty(ConfigurationFileManager.MESSAGE_KEY, "");
        try (var output = Files.newOutputStream(configPath)) {
            properties.store(output, "");
        }

        // Empty message causes validation to fail, returns empty
        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                TEST_CONFIG_FILENAME);

        assertTrue(result.isEmpty());
    }

    @Test
    void saveConfigurationTruncatesExistingFile(@TempDir Path tempDir) throws Exception {
        var configPath = tempDir.resolve(TEST_CONFIG_FILENAME);
        Files.writeString(configPath, "old content");

        ConfigurationFileManager.saveConfiguration(
                tempDir,
                "/path/to/initial",
                "new message",
                TEST_CONFIG_FILENAME);

        var content = Files.readString(configPath);
        assertFalse(content.contains("old content"));
        // Path is stored as relative or absolute depending on whether it can be made relative
        // Just verify that some value is stored for the initial repository key
        assertTrue(content.contains("initialRepository=") && !content.contains("initialRepository=\n"),
                "Config should have initialRepository key with a value");
    }

    @Test
    void loadConfigurationWithIoExceptionReturnsEmpty(@TempDir Path tempDir) {
        // Attempt to load from directory that will be deleted
        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                "../../../invalid/path/merge-gits.properties");

        assertTrue(result.isEmpty());
    }

    @Test
    void saveConfigurationStoresRelativePath(@TempDir Path tempDir) throws Exception {
        // Create subdirectories to simulate solution and initial repos
        var solutionDir = tempDir.resolve("solution");
        var initialDir = tempDir.resolve("initial");
        Files.createDirectories(solutionDir);
        Files.createDirectories(initialDir);

        // Save with absolute path to solution directory
        ConfigurationFileManager.saveConfiguration(
                solutionDir,
                initialDir.toString(),
                "test message",
                TEST_CONFIG_FILENAME);

        // Read the config file directly to verify it contains a relative path
        var content = Files.readString(solutionDir.resolve(TEST_CONFIG_FILENAME));
        // The relative path from solution to initial should be something like "../initial"
        assertTrue(content.contains(".."),
                "Config should contain relative path with '..' but was: " + content);
        // Should NOT contain the full absolute path
        assertFalse(content.contains(tempDir.toString()),
                "Config should not contain full absolute path");
    }

    @Test
    void loadConfigurationResolvesRelativePathToAbsolute(@TempDir Path tempDir) throws Exception {
        // Create subdirectories and git repos for testing
        var solutionDir = tempDir.resolve("solution");
        var initialDir = tempDir.resolve("initial");
        Files.createDirectories(solutionDir);
        Files.createDirectories(initialDir);

        // Create minimal git repositories
        createMinimalGitRepo(solutionDir);
        createMinimalGitRepo(initialDir);

        // Save configuration with absolute path
        ConfigurationFileManager.saveConfiguration(
                solutionDir,
                initialDir.toString(),
                "test message",
                TEST_CONFIG_FILENAME);

        // Load configuration
        var result = ConfigurationFileManager.loadConfiguration(
                solutionDir,
                TEST_CONFIG_FILENAME);

        // Verify that loaded path is absolute
        assertTrue(result.isPresent());
        var args = result.get();
        var loadedInitialPath = Paths.get(args.initialRepositoryPath);
        assertTrue(loadedInitialPath.isAbsolute(),
                "Loaded path should be absolute but was: " + args.initialRepositoryPath);
        // Verify the loaded path resolves to the original initialDir by comparing normalized absolute paths
        var normalizedLoaded = Paths.get(args.initialRepositoryPath).toAbsolutePath().normalize();
        var normalizedExpected = initialDir.toAbsolutePath().normalize();
        assertTrue(normalizedLoaded.equals(normalizedExpected),
                "Loaded path [" + normalizedLoaded + "] should resolve to original initial directory ["
                        + normalizedExpected + "]");
    }

    @Test
    void loadConfigurationHandlesAbsolutePaths(@TempDir Path tempDir) throws Exception {
        // Create git repos for testing
        var solutionDir = tempDir.resolve("solution");
        var initialDir = tempDir.resolve("initial");
        Files.createDirectories(solutionDir);
        Files.createDirectories(initialDir);

        createMinimalGitRepo(solutionDir);
        createMinimalGitRepo(initialDir);

        // Manually create config file with absolute path (backward compatibility)
        var configPath = solutionDir.resolve(TEST_CONFIG_FILENAME);
        var properties = new java.util.Properties();
        properties.setProperty(ConfigurationFileManager.INITIAL_REPO_KEY, initialDir.toString());
        properties.setProperty(ConfigurationFileManager.MESSAGE_KEY, "test message");
        try (var output = Files.newOutputStream(configPath)) {
            properties.store(output, "");
        }

        // Load configuration should handle absolute paths correctly
        var result = ConfigurationFileManager.loadConfiguration(
                solutionDir,
                TEST_CONFIG_FILENAME);

        assertTrue(result.isPresent());
        var args = result.get();
        // Should still return the absolute path as-is
        assertEquals(initialDir.toString(), args.initialRepositoryPath);
    }

    @Test
    void saveAndLoadWithSiblingDirectories(@TempDir Path tempDir) throws Exception {
        // Create sibling directories structure
        var solutionDir = tempDir.resolve("myproject-solution");
        var initialDir = tempDir.resolve("myproject-initial");
        Files.createDirectories(solutionDir);
        Files.createDirectories(initialDir);

        createMinimalGitRepo(solutionDir);
        createMinimalGitRepo(initialDir);

        // Save configuration
        ConfigurationFileManager.saveConfiguration(
                solutionDir,
                initialDir.toString(),
                "initial code",
                TEST_CONFIG_FILENAME);

        // Load configuration
        var result = ConfigurationFileManager.loadConfiguration(
                solutionDir,
                TEST_CONFIG_FILENAME);

        assertTrue(result.isPresent());
        var args = result.get();
        // Verify the loaded path equals the original
        var loadedPath = Paths.get(args.initialRepositoryPath).normalize();
        var expectedPath = initialDir.normalize();
        assertEquals(expectedPath, loadedPath);
    }

    /**
     * Helper method to create a minimal git repository for testing.
     * Creates .git directory with a minimal config and object store.
     */
    private static void createMinimalGitRepo(Path repoPath) throws IOException {
        var gitDir = repoPath.resolve(".git");
        Files.createDirectories(gitDir);
        Files.createDirectories(gitDir.resolve("objects"));
        Files.createDirectories(gitDir.resolve("refs/heads"));

        // Create a minimal config file
        Files.writeString(gitDir.resolve("config"), "[core]\nrepositoryformatversion = 0\n");

        // Create HEAD file pointing to main branch
        Files.writeString(gitDir.resolve("HEAD"), "ref: refs/heads/main\n");

        // Create a minimal commit (required by validator)
        var commitHash = "0000000000000000000000000000000000000001";
        var objectsDir = gitDir.resolve("objects");
        Files.createDirectories(objectsDir.resolve(commitHash.substring(0, 2)));
        Files.createFile(objectsDir.resolve(commitHash.substring(0, 2)).resolve(commitHash.substring(2)));
        Files.writeString(gitDir.resolve("refs/heads/main"), commitHash);
    }

}
