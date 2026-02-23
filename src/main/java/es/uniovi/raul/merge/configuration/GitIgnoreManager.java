package es.uniovi.raul.merge.configuration;

import java.io.IOException;
import java.nio.file.*;

import javax.swing.JOptionPane;

/**
 * Manages .gitignore file operations.
 */
public class GitIgnoreManager {

    /**
     * Checks if the configuration file is already in .gitignore.
     *
     * @param solutionDirectory the solution directory to check
     * @return true if configuration filename is in .gitignore
     */
    public static boolean isInGitignore(Path solutionDirectory, String configFilename) {
        try {
            Path gitignorePath = solutionDirectory.resolve(".gitignore");
            if (!Files.exists(gitignorePath))
                return false;

            String content = Files.readString(gitignorePath);
            return content.contains(configFilename);
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * Adds the configuration file to .gitignore file in the solution directory.
     * Creates .gitignore if it doesn't exist.
     * Ensures proper newline handling.
     *
     * @param solutionDirectory the solution directory containing .gitignore
     * @return true if successfully added or already present
     */
    public static boolean addToGitignore(Path solutionDirectory, String configFilename) {
        try {
            Path gitignorePath = solutionDirectory.resolve(".gitignore");

            if (Files.exists(gitignorePath)) {
                String content = Files.readString(gitignorePath);
                if (content.contains(configFilename))
                    return true;

                String newContent = configFilename + "\n\n" + content;
                Files.writeString(gitignorePath, newContent);
            } else {
                Files.writeString(gitignorePath, configFilename + "\n\n");
            }

            return true;

        } catch (IOException e) {
            JOptionPane.showMessageDialog(null,
                    "Error updating .gitignore: " + e.getMessage(),
                    "Gitignore Error",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

}
