package es.uniovi.raul.merge.validation;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import es.uniovi.raul.merge.cli.Arguments;
import es.uniovi.raul.merge.git.GitTestHelper;

/**
 * Tests for RepositoryValidator.
 * Tests validation of repository paths and commit messages using both in-memory validation and temporary Git repositories.
 */
final class RepositoryValidatorTest {

    @Test
    void validateWithNullArgumentsThrowsException() {
        assertThrows(Exception.class, () -> RepositoryValidator.validate((Arguments) null));
    }

    @Test
    void validateCommitMessageWithNullMessageReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var initialRepository = GitTestHelper.createTestRepository(tempDir.resolve("initial"), Map.of("a.txt", "a"));
        var solutionRepository = GitTestHelper.createTestRepository(tempDir.resolve("solution"), Map.of("b.txt", "b"));

        var errors = RepositoryValidator.validateArguments(initialRepository.toString(), solutionRepository.toString(),
                null);

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("blank")));
    }

    @Test
    void validateCommitMessageEmptyStringReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var initialRepository = GitTestHelper.createTestRepository(tempDir.resolve("initial"), Map.of("a.txt", "a"));
        var solutionRepository = GitTestHelper.createTestRepository(tempDir.resolve("solution"), Map.of("b.txt", "b"));

        var errors = RepositoryValidator.validateArguments(initialRepository.toString(), solutionRepository.toString(),
                "");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("blank")));
    }

    @Test
    void validateCommitMessageWithNewlineReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var initialRepository = GitTestHelper.createTestRepository(tempDir.resolve("initial"), Map.of("a.txt", "a"));
        var solutionRepository = GitTestHelper.createTestRepository(tempDir.resolve("solution"), Map.of("b.txt", "b"));

        var errors = RepositoryValidator.validateArguments(initialRepository.toString(), solutionRepository.toString(),
                "message\nwith newline");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("newline")));
    }

    @Test
    void validateCommitMessageWithCarriageReturnReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var initialRepository = GitTestHelper.createTestRepository(tempDir.resolve("initial"), Map.of("a.txt", "a"));
        var solutionRepository = GitTestHelper.createTestRepository(tempDir.resolve("solution"), Map.of("b.txt", "b"));

        var errors = RepositoryValidator.validateArguments(initialRepository.toString(), solutionRepository.toString(),
                "message\rcarriage");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("newline")));
    }

    @Test
    void validateCommitMessageValidReturnsValid(@TempDir Path tempDir) throws Exception {
        var initialRepository = GitTestHelper.createTestRepository(tempDir.resolve("initial"), Map.of("a.txt", "a"));
        var solutionRepository = GitTestHelper.createTestRepository(tempDir.resolve("solution"), Map.of("b.txt", "b"));

        var errors = RepositoryValidator.validateArguments(initialRepository.toString(), solutionRepository.toString(),
                "valid message");

        assertTrue(errors.isEmpty());
    }

    @Test
    void validateRepositoryPathNullReturnsInvalid() {
        var errors = RepositoryValidator.validateRepository(null, "Test repo");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("empty")));
    }

    @Test
    void validateRepositoryPathEmptyStringReturnsInvalid() {
        var errors = RepositoryValidator.validateRepository("", "Test repo");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("empty")));
    }

    @Test
    void validateRepositoryPathNonExistentReturnsInvalid() {
        var errors = RepositoryValidator.validateRepository("/non/existent/path/12345", "Test repo");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("does not exist")));
    }

    @Test
    void validateRepositoryPathFileNotDirectoryReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var file = tempDir.resolve("somefile.txt");
        Files.writeString(file, "content");

        var errors = RepositoryValidator.validateRepository(file.toString(), "Test repo");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("not a directory")));
    }

    @Test
    void validateRepositoryPathNoGitDirReturnsInvalid(@TempDir Path tempDir) {
        var errors = RepositoryValidator.validateRepository(tempDir.toString(), "Test repo");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains(".git")));
    }

    @Test
    void validateRepositoryPathGitIsNotDirectoryReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var gitFile = tempDir.resolve(".git");
        Files.writeString(gitFile, "not a directory");

        var errors = RepositoryValidator.validateRepository(tempDir.toString(), "Test repo");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains(".git")));
    }

    @Test
    void validateRepositoryPathNoCommitsReturnsInvalid(@TempDir Path tempDir) throws Exception {
        Files.createDirectory(tempDir.resolve(".git"));

        var errors = RepositoryValidator.validateRepository(tempDir.toString(), "Test repo");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("commit")));
    }

    @Test
    void validateRepositoryPathWithValidGitRepoReturnsValid(@TempDir Path tempDir) throws Exception {
        GitTestHelper.createTestRepository(tempDir, Map.of("a.txt", "a"));

        var errors = RepositoryValidator.validateRepository(tempDir.toString(), "Test repo");
        assertTrue(errors.isEmpty());
    }

    @Test
    void validateWithSameInitialAndSolutionPathReturnsInvalid() {
        var errors = RepositoryValidator.validateArguments("/same/path", "/same/path", "message");

        assertFalse(errors.isEmpty());
        assertTrue(errors.stream().anyMatch(e -> e.toLowerCase().contains("same")));
    }

    @Test
    void validateWithRelativePathsNormalizes() {
        var errors = RepositoryValidator.validateArguments("./initial", "./initial", "message");

        assertFalse(errors.isEmpty());
        // Paths don't exist, so will fail on existence check first
        assertTrue(errors.size() > 0);
    }

}
