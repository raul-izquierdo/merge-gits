package es.uniovi.raul.merge.git;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;

import org.eclipse.jgit.api.Git;

/**
 * Test utilities for creating test Git repositories.
 */
public final class GitTestHelper {

    /**
     * Creates a test Git repository with a single initial commit.
     *
     * @param tempDir the temporary directory for the repository
     * @param files   map of file paths to content
     * @return the path to the repository
     */
    public static Path createTestRepository(Path tempDir, Map<String, String> files) throws Exception {
        var git = Git.init().setDirectory(tempDir.toFile()).call();

        try {
            for (var fileEntry : files.entrySet()) {
                var filePath = tempDir.resolve(fileEntry.getKey());
                Files.createDirectories(filePath.getParent());
                Files.writeString(filePath, fileEntry.getValue(), StandardCharsets.UTF_8);
                git.add().addFilepattern(fileEntry.getKey()).call();
            }

            git.commit()
                    .setMessage("Initial commit")
                    .setAuthor("Test User", "test@example.com")
                    .call();

            return tempDir;
        } finally {
            git.close();
        }
    }

    /**
     * Creates an empty test Git repository with no commits.
     *
     * @param tempDir the temporary directory for the repository
     * @return the path to the repository
     */
    public static Path createEmptyTestRepository(Path tempDir) throws Exception {
        Git.init().setDirectory(tempDir.toFile()).call().close();
        return tempDir;
    }

    /**
     * Creates a test Git repository with multiple commits.
     *
     * @param tempDir the temporary directory for the repository
     * @param commits list of maps, each representing files for a commit
     * @return the path to the repository
     */
    public static Path createTestRepositoryWithMultipleCommits(Path tempDir,
            java.util.List<Map<String, String>> commits)
            throws Exception {
        var git = Git.init().setDirectory(tempDir.toFile()).call();

        try {
            for (var commitFiles : commits) {
                for (var fileEntry : commitFiles.entrySet()) {
                    var filePath = tempDir.resolve(fileEntry.getKey());
                    Files.createDirectories(filePath.getParent());
                    Files.writeString(filePath, fileEntry.getValue(), StandardCharsets.UTF_8);
                    git.add().addFilepattern(fileEntry.getKey()).call();
                }

                git.commit()
                        .setMessage("Commit")
                        .setAuthor("Test User", "test@example.com")
                        .call();
            }

            return tempDir;
        } finally {
            git.close();
        }
    }

    /**
     * Creates a test Git repository with multiple branches.
     *
     * @param tempDir the temporary directory for the repository
     * @return the path to the repository
     */
    public static Path createTestRepositoryWithMultipleBranches(Path tempDir) throws Exception {
        var git = Git.init().setDirectory(tempDir.toFile()).call();

        try {
            var filePath = tempDir.resolve("file.txt");
            Files.writeString(filePath, "content", StandardCharsets.UTF_8);
            git.add().addFilepattern("file.txt").call();
            git.commit()
                    .setMessage("Initial commit")
                    .setAuthor("Test User", "test@example.com")
                    .call();

            git.checkout().setCreateBranch(true).setName("branch2").call();

            return tempDir;
        } finally {
            git.close();
        }
    }

}
