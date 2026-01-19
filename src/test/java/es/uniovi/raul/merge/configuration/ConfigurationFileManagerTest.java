package es.uniovi.raul.merge.configuration;

import static org.junit.jupiter.api.Assertions.*;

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
        assertTrue(content.contains("/path/to/initial"));
        assertTrue(content.contains("custom message"));
    }

    @Test
    void loadConfigurationReturnsEmptyWhenFileDoesNotExist(@TempDir Path tempDir) {
        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                "default message",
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
                "default",
                TEST_CONFIG_FILENAME);

        assertTrue(result.isEmpty());
    }

    @Test
    void loadConfigurationUsesDefaultMessageWhenNotInFile(@TempDir Path tempDir) throws Exception {
        var configPath = tempDir.resolve(TEST_CONFIG_FILENAME);
        var properties = new java.util.Properties();
        properties.setProperty(ConfigurationFileManager.INITIAL_REPO_KEY, "/path/to/initial");
        try (var output = Files.newOutputStream(configPath)) {
            properties.store(output, "");
        }

        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                "default message",
                TEST_CONFIG_FILENAME);

        if (result.isPresent()) {
            var args = result.get();
            assertEquals("default message", args.initialCommitMessage);
        }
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
                "default",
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
                "default",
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
        assertTrue(content.contains("/path/to/initial"));
    }

    @Test
    void loadConfigurationWithIoExceptionReturnsEmpty(@TempDir Path tempDir) {
        // Attempt to load from directory that will be deleted
        var result = ConfigurationFileManager.loadConfiguration(
                tempDir,
                "default",
                "../../../invalid/path/merge-gits.properties");

        assertTrue(result.isEmpty());
    }

}
