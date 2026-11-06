package es.uniovi.raul.merge.git;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.*;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.treewalk.TreeWalk;

import es.uniovi.raul.merge.debug.Debug;

/**
 * Writes commits to a Git repository using JGit.
 * Provides functionality to reset and create commits from file content.
 */
public final class GitManager {

    /**
     * Represents a file with its content and mode.
     *
     * @param content the file content as bytes
     * @param mode the Git file mode (permissions)
     */
    public record FileEntry(byte[] content, FileMode mode) {
        @Override
        public boolean equals(Object obj) {
            if (this == obj)
                return true;
            if (!(obj instanceof FileEntry(byte[] otherContent, FileMode otherMode)))
                return false;
            return Arrays.equals(content, otherContent) && Objects.equals(mode, otherMode);
        }

        @Override
        public int hashCode() {
            return Objects.hash(Arrays.hashCode(content), mode);
        }

        @Override
        public String toString() {
            return "FileEntry[content=" + Arrays.toString(content) + ", mode=" + mode + "]";
        }
    }

    /**
     * Reads all files from the HEAD commit of the specified repository.
     *
     * @param repositoryPath the path to the git repository
     * @return a map of file paths to their content and mode
     * @throws IOException if an error occurs reading the repository
     */
    public static Map<String, FileEntry> readFilesFromHead(Path repositoryPath) throws IOException {
        Debug.notNull(repositoryPath, "repositoryPath");

        var gitDir = repositoryPath.resolve(".git").toFile();
        var repository = new FileRepositoryBuilder()
                .setGitDir(gitDir)
                .build();

        try {
            var head = repository.resolve("HEAD");
            if (head == null)
                throw new IOException("Repository has no HEAD commit");

            var files = new HashMap<String, FileEntry>();

            try (var revWalk = new RevWalk(repository)) {
                var commit = revWalk.parseCommit(head);
                var tree = commit.getTree();

                try (var treeWalk = new TreeWalk(repository)) {
                    treeWalk.addTree(tree);
                    treeWalk.setRecursive(true);

                    while (treeWalk.next()) {
                        var path = treeWalk.getPathString();
                        var objectId = treeWalk.getObjectId(0);
                        var loader = repository.open(objectId);
                        var content = loader.getBytes();
                        var mode = treeWalk.getFileMode(0);

                        files.put(path, new FileEntry(content, mode));
                    }
                }
            }

            return files;
        } finally {
            repository.close();
        }
    }

    /**
     * Reads the current branch name from the repository.
     *
     * @param repositoryPath the path to the repository
     * @return the branch name
     * @throws IOException if an error occurs or repository has no branch
     */
    public static String getCurrentBranchName(Path repositoryPath) throws IOException {
        var gitDir = repositoryPath.resolve(".git").toFile();
        var repository = new FileRepositoryBuilder()
                .setGitDir(gitDir)
                .build();

        try {
            var branch = repository.getBranch();
            if (branch == null || branch.isBlank())
                throw new IOException("Repository has no branch");
            return branch;
        } finally {
            repository.close();
        }
    }

    /**
     * Checks whether the repository has uncommitted or untracked changes.
     *
     * @param repositoryPath the path to the repository
     * @return true if the repository has changes not present in HEAD
     * @throws IOException if the repository status cannot be read
     */
    public static boolean hasUncommittedChanges(Path repositoryPath) throws IOException {
        try (var git = org.eclipse.jgit.api.Git.open(repositoryPath.toFile())) {
            return !git.status().call().isClean();
        } catch (GitAPIException exception) {
            throw new IOException("Failed to check repository status", exception);
        }
    }

    /**
     * Lists all branch names in the repository.
     *
     * @param repositoryPath the path to the repository
     * @return list of branch names, or empty list if error occurs
     */
    public static List<String> listBranches(Path repositoryPath) {
        var gitDir = repositoryPath.resolve(".git").toFile();
        if (!gitDir.exists() || !gitDir.isDirectory())
            return List.of();

        try {
            var repository = new FileRepositoryBuilder()
                    .setGitDir(gitDir)
                    .build();

            try {
                var refs = repository.getRefDatabase().getRefsByPrefix("refs/heads/");
                return refs.stream()
                        .map(ref -> ref.getName().replace("refs/heads/", ""))
                        .sorted()
                        .toList();
            } finally {
                repository.close();
            }
        } catch (IOException exception) {
            return List.of();
        }
    }

    /**
     * Resets an existing repository and creates a single initial commit.
     * The repository is reset to an orphan state, removing all previous history.
     *
     * @param repositoryPath       the path where the repository exists
     * @param initialFiles         the files for the initial commit (with modes)
     * @param initialMessage       the commit message for the initial commit
     * @param branchName           the branch name to use
     * @param progressReporter     consumer to report progress (can't be null)
     * @throws IOException if an error occurs resetting the repository
     */
    public static void resetAndCreateInitialCommit(
            Path repositoryPath,
            Map<String, FileEntry> initialFiles,
            String initialMessage,
            String branchName,
            Consumer<String> progressReporter) throws IOException {
        Debug.notNull(repositoryPath, initialFiles, initialMessage, branchName, progressReporter);

        var gitDir = repositoryPath.resolve(".git").toFile();
        var repository = new FileRepositoryBuilder()
                .setGitDir(gitDir)
                .build();

        try {
            progressReporter.accept("Creating initial commit...");
            var initialCommit = createCommit(repository, initialFiles, initialMessage, null);

            progressReporter.accept("Updating branch " + branchName + "...");
            var refUpdate = repository.updateRef("refs/heads/" + branchName);
            refUpdate.setNewObjectId(initialCommit);
            refUpdate.setForceUpdate(true);
            refUpdate.update();

            // Update HEAD to point to the branch
            var headUpdate = repository.updateRef("HEAD");
            headUpdate.link("refs/heads/" + branchName);

        } finally {
            repository.close();
        }
    }

    /**
     * Aligns the staging area with HEAD while preserving working tree files.
     * Useful after ref rewrites when previous staged entries must be cleared.
     *
     * @param repositoryPath the path to the repository
     * @throws IOException if an error occurs updating the index
     */
    public static void resetIndexToHead(Path repositoryPath) throws IOException {
        Debug.notNull(repositoryPath);

        var gitDir = repositoryPath.resolve(".git").toFile();
        var repository = new FileRepositoryBuilder()
                .setGitDir(gitDir)
                .build();

        try (var git = new org.eclipse.jgit.api.Git(repository)) {
            git.reset()
                    .setMode(org.eclipse.jgit.api.ResetCommand.ResetType.MIXED)
                    .setRef("HEAD")
                    .call();
        } catch (GitAPIException exception) {
            throw new IOException("Failed to normalize index to HEAD", exception);
        } finally {
            repository.close();
        }
    }

    /**
     * Creates a single commit with the specified files.
     *
     * @param repository    the repository to create the commit in
     * @param files         the files to include in the commit (with modes)
     * @param message       the commit message
     * @param parent        the parent commit ID (null for first commit)
     * @return the ObjectId of the created commit
     * @throws IOException if an error occurs
     */
    private static ObjectId createCommit(
            Repository repository,
            Map<String, FileEntry> files,
            String message,
            ObjectId parent) throws IOException {

        try (var inserter = repository.newObjectInserter()) {
            var treeId = createTree(inserter, files);

            var author = new PersonIdent("raul-izquierdo", "raul@uniovi.es");
            var commitBuilder = new CommitBuilder();
            commitBuilder.setTreeId(treeId);
            commitBuilder.setMessage(message);
            commitBuilder.setAuthor(author);
            commitBuilder.setCommitter(author);

            if (parent != null)
                commitBuilder.setParentId(parent);

            var commitId = inserter.insert(commitBuilder);
            inserter.flush();

            return commitId;
        }
    }

    /**
     * Creates a tree object from the given files.
     * Recursively builds directory trees for nested structures.
     *
     * @param inserter the object inserter to use
     * @param files    the files to include in the tree (with modes)
     * @return the ObjectId of the created tree
     * @throws IOException if an error occurs
     */
    @SuppressWarnings("unchecked")
    private static ObjectId createTree(ObjectInserter inserter, Map<String, FileEntry> files) throws IOException {
        // Group files by their parent directory
        var rootEntries = new TreeMap<String, Object>();

        for (var fileEntry : files.entrySet()) {
            var path = fileEntry.getKey();
            var file = fileEntry.getValue();
            var parts = path.split("/");
            var currentLevel = rootEntries;

            // Navigate/create directory structure
            for (int i = 0; i < parts.length - 1; i++) {
                var dirName = parts[i];
                currentLevel.putIfAbsent(dirName, new TreeMap<String, Object>());
                currentLevel = (TreeMap<String, Object>) currentLevel.get(dirName);
            }

            // Add the file at the correct level
            var fileName = parts[parts.length - 1];
            var blobId = inserter.insert(org.eclipse.jgit.lib.Constants.OBJ_BLOB, file.content());
            currentLevel.put(fileName, new FileRef(blobId, file.mode()));
        }

        return buildTreeRecursive(inserter, rootEntries);
    }

    /**
     * Recursively builds tree objects from a nested directory structure.
     *
     * @param inserter the object inserter to use
     * @param entries  the directory entries (files and subdirectories)
     * @return the ObjectId of the created tree
     * @throws IOException if an error occurs
     */
    @SuppressWarnings("unchecked")
    private static ObjectId buildTreeRecursive(ObjectInserter inserter, TreeMap<String, Object> entries)
            throws IOException {
        var formatter = new TreeFormatter();

        for (var entry : entries.entrySet()) {
            var name = entry.getKey();
            var value = entry.getValue();

            switch (value) {
                case FileRef(var blobId, var mode) ->
                    formatter.append(name, mode, blobId);
                case TreeMap<?, ?> tree -> {
                    var subTreeId = buildTreeRecursive(inserter, (TreeMap<String, Object>) tree);
                    formatter.append(name, FileMode.TREE, subTreeId);
                }
                default -> throw new IllegalArgumentException("Unknown entry type: " + value.getClass());
            }
        }

        return inserter.insert(formatter);
    }

    /**
     * Represents a file reference with its blob ID and mode.
     */
    private record FileRef(ObjectId blobId, FileMode mode) {
    }

    /**
     * Stages a file in the Git repository.
     *
     * @param repositoryDirectory the repository directory
     * @param filename           the filename to stage (relative to repository root)
     */
    public static void stageFile(Path repositoryDirectory, String filename) {
        try {
            var gitDir = repositoryDirectory.resolve(".git").toFile();
            var repository = new FileRepositoryBuilder()
                    .setGitDir(gitDir)
                    .build();

            try (var git = new org.eclipse.jgit.api.Git(repository)) {
                git.add()
                        .addFilepattern(filename)
                        .call();
            }
        } catch (org.eclipse.jgit.api.errors.GitAPIException | IOException e) {
            // Silently ignore errors staging the file - it's optional
        }
    }

}
