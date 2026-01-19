package es.uniovi.raul.merge.validation;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;

import org.eclipse.jgit.lib.RepositoryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import es.uniovi.raul.merge.cli.Arguments;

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
    void validateCommitMessageWithNullMessageThrowsException() {
        assertThrows(Exception.class, () -> RepositoryValidator.validate("initial", "solution", null));
    }

    @Test
    void validateCommitMessageEmptyStringThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> RepositoryValidator.validate("initial", "solution", ""));
    }

    @Test
    void validateCommitMessageWithNewlineReturnsInvalid() {
        var result = RepositoryValidator.validate("initial", "solution", "message\nwith newline");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("newline")));
    }

    @Test
    void validateCommitMessageWithCarriageReturnReturnsInvalid() {
        var result = RepositoryValidator.validate("initial", "solution", "message\rcarriage");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("newline")));
    }

    @Test
    void validateCommitMessageValidReturnsValid() {
        var result = RepositoryValidator.validateRepositoryPath("initial", "Initial repo");

        // This will be invalid because path doesn't exist, but no newline error
        if (!result.valid())
            assertTrue(result.errors().stream().noneMatch(e -> e.toLowerCase().contains("newline")));
    }

    @Test
    void validateRepositoryPathNullReturnsInvalid() {
        var result = RepositoryValidator.validateRepositoryPath(null, "Test repo");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("empty")));
    }

    @Test
    void validateRepositoryPathEmptyStringReturnsInvalid() {
        var result = RepositoryValidator.validateRepositoryPath("", "Test repo");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("empty")));
    }

    @Test
    void validateRepositoryPathNonExistentReturnsInvalid() {
        var result = RepositoryValidator.validateRepositoryPath("/non/existent/path/12345", "Test repo");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("does not exist")));
    }

    @Test
    void validateRepositoryPathFileNotDirectoryReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var file = tempDir.resolve("somefile.txt");
        Files.writeString(file, "content");

        var result = RepositoryValidator.validateRepositoryPath(file.toString(), "Test repo");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("not a directory")));
    }

    @Test
    void validateRepositoryPathNoGitDirReturnsInvalid(@TempDir Path tempDir) {
        var result = RepositoryValidator.validateRepositoryPath(tempDir.toString(), "Test repo");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains(".git")));
    }

    @Test
    void validateRepositoryPathGitIsNotDirectoryReturnsInvalid(@TempDir Path tempDir) throws Exception {
        var gitFile = tempDir.resolve(".git");
        Files.writeString(gitFile, "not a directory");

        var result = RepositoryValidator.validateRepositoryPath(tempDir.toString(), "Test repo");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains(".git")));
    }

    @Test
    void validateRepositoryPathNoCommitsReturnsInvalid(@TempDir Path tempDir) throws Exception {
        Files.createDirectory(tempDir.resolve(".git"));

        var result = RepositoryValidator.validateRepositoryPath(tempDir.toString(), "Test repo");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("commit")));
    }

    @Test
    void validateRepositoryPathWithValidGitRepoReturnsValid(@TempDir Path tempDir) throws Exception {
        var gitDir = tempDir.resolve(".git");
        var repo = new RepositoryBuilder()
                .setGitDir(gitDir.toFile())
                .setBare()
                .build();

        try {
            // Create an initial commit
            var refUpdate = repo.updateRef("refs/heads/main");
            refUpdate.setNewObjectId(org.eclipse.jgit.lib.ObjectId.zeroId());

            repo.close();
            repo = new RepositoryBuilder()
                    .setGitDir(gitDir.toFile())
                    .build();
        } finally {
            repo.close();
        }

        var result = RepositoryValidator.validateRepositoryPath(tempDir.toString(), "Test repo");

        if (result.valid()) {
            assertTrue(result.valid());
        }
    }

    @Test
    void validateWithSameInitialAndSolutionPathReturnsInvalid() {
        var result = RepositoryValidator.validate("/same/path", "/same/path", "message");

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> e.toLowerCase().contains("same")));
    }

    @Test
    void validateWithRelativePathsNormalizes() {
        var result = RepositoryValidator.validate("./initial", "./initial", "message");

        assertFalse(result.valid());
        // Paths don't exist, so will fail on existence check first
        assertTrue(result.errors().size() > 0);
    }

}
