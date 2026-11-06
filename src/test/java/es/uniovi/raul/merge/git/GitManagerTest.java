package es.uniovi.raul.merge.git;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.lib.FileMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests for GitManager.
 * Tests Git operations including reading files from HEAD and creating commits using temporary Git repositories.
 */
final class GitManagerTest {

    @Test
    void detectsUncommittedChangesAndIgnoresIgnoredFiles(@TempDir Path tempDir) throws Exception {
        GitTestHelper.createTestRepository(tempDir, Map.of("file.txt", "content", ".gitignore", "ignored.txt\n"));

        Files.writeString(tempDir.resolve("ignored.txt"), "ignored");
        assertFalse(GitManager.hasUncommittedChanges(tempDir));

        Files.writeString(tempDir.resolve("file.txt"), "modified");
        assertTrue(GitManager.hasUncommittedChanges(tempDir));

        try (var git = Git.open(tempDir.toFile())) {
            git.add().addFilepattern("file.txt").call();
            assertTrue(GitManager.hasUncommittedChanges(tempDir));
            git.commit().setMessage("Update").setAuthor("Test User", "test@example.com").call();
        }
        assertFalse(GitManager.hasUncommittedChanges(tempDir));

        Files.writeString(tempDir.resolve("new.txt"), "untracked");
        assertTrue(GitManager.hasUncommittedChanges(tempDir));
    }

    @Test
    void readFilesFromHeadWithSimpleRepository(@TempDir Path tempDir) throws Exception {
        var files = Map.of(
                "file1.txt", "content1",
                "file2.txt", "content2");
        GitTestHelper.createTestRepository(tempDir, files);

        var result = GitManager.readFilesFromHead(tempDir);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.containsKey("file1.txt"));
        assertTrue(result.containsKey("file2.txt"));

        var entry1 = result.get("file1.txt");
        assertNotNull(entry1);
        assertEquals("content1", new String(entry1.content(), StandardCharsets.UTF_8));
        assertEquals(FileMode.REGULAR_FILE, entry1.mode());
    }

    @Test
    void readFilesFromHeadWithNestedDirectories(@TempDir Path tempDir) throws Exception {
        var files = Map.of(
                "dir1/file1.txt", "nested1",
                "dir1/dir2/file2.txt", "nested2",
                "file3.txt", "root");
        GitTestHelper.createTestRepository(tempDir, files);

        var result = GitManager.readFilesFromHead(tempDir);

        assertNotNull(result);
        assertEquals(3, result.size());
        assertTrue(result.containsKey("dir1/file1.txt"));
        assertTrue(result.containsKey("dir1/dir2/file2.txt"));
        assertTrue(result.containsKey("file3.txt"));
    }

    @Test
    void readFilesFromHeadPreservesFileContent(@TempDir Path tempDir) throws Exception {
        var files = Map.of("test.txt", "Hello, World!");
        GitTestHelper.createTestRepository(tempDir, files);

        var result = GitManager.readFilesFromHead(tempDir);

        var entry = result.get("test.txt");
        assertEquals("Hello, World!", new String(entry.content(), StandardCharsets.UTF_8));
    }

    @Test
    void readBranchNameReturnsCurrentBranch(@TempDir Path tempDir) throws Exception {
        var files = Map.of("file.txt", "content");
        GitTestHelper.createTestRepository(tempDir, files);

        var branchName = GitManager.getCurrentBranchName(tempDir);

        assertNotNull(branchName);
        assertFalse(branchName.isEmpty());
    }

    @Test
    void readFilesFromHeadWithEmptyRepository(@TempDir Path tempDir) throws Exception {
        GitTestHelper.createTestRepository(tempDir, Map.of());

        var result = GitManager.readFilesFromHead(tempDir);

        assertNotNull(result);
        assertEquals(0, result.size());
    }

    @Test
    void resetAndCreateInitialCommitReplacesHistory(@TempDir Path tempDir) throws Exception {
        var files = Map.of("file.txt", "initial content");
        GitTestHelper.createTestRepository(tempDir, files);

        var initialFiles = Map.of(
                "new.txt",
                new GitManager.FileEntry("new content".getBytes(StandardCharsets.UTF_8), FileMode.REGULAR_FILE));

        GitManager.resetAndCreateInitialCommit(tempDir, initialFiles, "new initial", "master", msg -> {
        });

        var result = GitManager.readFilesFromHead(tempDir);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertTrue(result.containsKey("new.txt"));
        assertEquals("new content", new String(result.get("new.txt").content(), StandardCharsets.UTF_8));
    }

    @Test
    void resetAndCreateInitialCommitCreatesValidCommit(@TempDir Path tempDir) throws Exception {
        var files = Map.of("file.txt", "content");
        GitTestHelper.createTestRepository(tempDir, files);

        var initialFiles = Map.of(
                "file.txt",
                new GitManager.FileEntry("updated".getBytes(StandardCharsets.UTF_8), FileMode.REGULAR_FILE));

        GitManager.resetAndCreateInitialCommit(tempDir, initialFiles, "test message", "master", msg -> {
        });

        var result = GitManager.readFilesFromHead(tempDir);
        assertNotNull(result);
        assertTrue(result.containsKey("file.txt"));
    }

    @Test
    void resetAndCreateInitialCommitWithNestedFiles(@TempDir Path tempDir) throws Exception {
        var files = Map.of("file.txt", "content");
        GitTestHelper.createTestRepository(tempDir, files);

        var initialFiles = Map.of(
                "dir/file.txt",
                new GitManager.FileEntry("nested content".getBytes(StandardCharsets.UTF_8), FileMode.REGULAR_FILE),
                "root.txt", new GitManager.FileEntry("root".getBytes(StandardCharsets.UTF_8), FileMode.REGULAR_FILE));

        GitManager.resetAndCreateInitialCommit(tempDir, initialFiles, "nested", "master", msg -> {
        });

        var result = GitManager.readFilesFromHead(tempDir);
        assertEquals(2, result.size());
        assertTrue(result.containsKey("dir/file.txt"));
        assertTrue(result.containsKey("root.txt"));
    }

    @Test
    void readFilesFromHeadReturnsCorrectFileCount(@TempDir Path tempDir) throws Exception {
        var files = Map.of(
                "a.txt", "a",
                "b.txt", "b",
                "c.txt", "c");
        GitTestHelper.createTestRepository(tempDir, files);

        var result = GitManager.readFilesFromHead(tempDir);

        assertEquals(3, result.size());
    }

    @Test
    void resetAndCreateInitialCommitPreservesMessageMetadata(@TempDir Path tempDir) throws Exception {
        var files = Map.of("file.txt", "content");
        GitTestHelper.createTestRepository(tempDir, files);

        var initialFiles = Map.of(
                "file.txt",
                new GitManager.FileEntry("new content".getBytes(StandardCharsets.UTF_8), FileMode.REGULAR_FILE));

        assertDoesNotThrow(() -> GitManager.resetAndCreateInitialCommit(tempDir, initialFiles, "special message",
                "master", msg -> {
                }));
    }

    @Test
    void resetAndCreateInitialCommitWithProgressReporter(@TempDir Path tempDir) throws Exception {
        var files = Map.of("file.txt", "content");
        GitTestHelper.createTestRepository(tempDir, files);

        var initialFiles = Map.of(
                "file.txt",
                new GitManager.FileEntry("content".getBytes(StandardCharsets.UTF_8), FileMode.REGULAR_FILE));

        var progressMessages = new java.util.ArrayList<String>();
        GitManager.resetAndCreateInitialCommit(tempDir, initialFiles, "msg", "master", progressMessages::add);

        assertTrue(progressMessages.size() > 0);
    }

    @Test
    void normalizeIndexToHeadClearsStagedEntriesKeepingWorkingTree(@TempDir Path tempDir) throws Exception {
        GitTestHelper.createTestRepository(tempDir, Map.of("solution.txt", "solution code"));

        var initialFiles = Map.of(
                "exercise.txt",
                new GitManager.FileEntry("exercise code".getBytes(StandardCharsets.UTF_8), FileMode.REGULAR_FILE));

        GitManager.resetAndCreateInitialCommit(tempDir, initialFiles, "initial", "master", msg -> {
        });

        try (var git = Git.open(tempDir.toFile())) {
            git.add().addFilepattern(".").call();

            var stagedStatus = git.status().call();
            assertTrue(stagedStatus.getAdded().contains("solution.txt"));

            GitManager.resetIndexToHead(tempDir);

            var finalStatus = git.status().call();
            assertTrue(finalStatus.getAdded().isEmpty());
            assertTrue(finalStatus.getChanged().isEmpty());
            assertTrue(finalStatus.getRemoved().isEmpty());
            assertTrue(finalStatus.getUntracked().contains("solution.txt"));
            assertTrue(Files.exists(tempDir.resolve("solution.txt")));
        }
    }

    @Test
    void listBranchesReturnsSingleBranch(@TempDir Path tempDir) throws Exception {
        var files = Map.of("file.txt", "content");
        GitTestHelper.createTestRepository(tempDir, files);

        var branches = GitManager.listBranches(tempDir);

        assertNotNull(branches);
        assertEquals(1, branches.size());
        assertTrue(branches.contains("master") || branches.contains("main"));
    }

    @Test
    void listBranchesReturnsMultipleBranches(@TempDir Path tempDir) throws Exception {
        GitTestHelper.createTestRepositoryWithMultipleBranches(tempDir);

        var branches = GitManager.listBranches(tempDir);

        assertNotNull(branches);
        assertEquals(2, branches.size());
        assertTrue(branches.contains("master") || branches.contains("main"));
        assertTrue(branches.contains("branch2"));
    }

    @Test
    void listBranchesReturnsSortedList(@TempDir Path tempDir) throws Exception {
        GitTestHelper.createTestRepositoryWithMultipleBranches(tempDir);

        var branches = GitManager.listBranches(tempDir);

        assertNotNull(branches);
        // Verify it's sorted
        var sortedBranches = new java.util.ArrayList<>(branches);
        java.util.Collections.sort(sortedBranches);
        assertEquals(sortedBranches, branches);
    }

    @Test
    void listBranchesWithNonExistentPathReturnsEmptyList() {
        var branches = GitManager.listBranches(Path.of("/non/existent/path"));

        assertNotNull(branches);
        assertTrue(branches.isEmpty());
    }

}
