package es.uniovi.raul.merge.gui;

import static es.uniovi.raul.merge.configuration.GitIgnoreManager.*;
import static es.uniovi.raul.merge.git.GitManager.*;
import static javax.swing.JOptionPane.*;

import java.awt.*;
import java.nio.file.Path;
import java.util.Optional;

import javax.swing.*;
import javax.swing.event.HyperlinkEvent;

import es.uniovi.raul.merge.cli.Arguments;
import es.uniovi.raul.merge.configuration.*;
import es.uniovi.raul.merge.validation.RepositoryValidator;

/**
 * Modal dialog for collecting and validating repository parameters.
 * Blocks the caller until valid parameters are provided or dialog is closed.
 */
public final class ParametersWindow extends JDialog {

    private JTextField initialPathField;
    private JTextField solutionPathField;
    private JTextField initialMessageField;
    private String configFilename;

    private Arguments resultArguments;

    /**
     * Creates a modal parameters dialog.
     *
     * @param defaultInitialMessage the default commit message
     * @param configFilename       the configuration filename to save
     */
    public ParametersWindow(String defaultInitialMessage, String configFilename) {
        super((Frame) null, "Merge Git Repositories", true);
        this.configFilename = configFilename;

        createLayout(defaultInitialMessage);
    }

    /**
    * Returns the validated arguments collected from the dialog.
    *
    * @return an Optional containing the validated Arguments, or empty if dialog was closed without valid parameters
    */
    public Optional<Arguments> getArguments() {
        return Optional.ofNullable(resultArguments);
    }

    //# ------------------------------------------------------------------
    //# Event Handlers
    //# ------------------------------------------------------------------

    /**
     * Handles the start button click.
     */
    private void onStartMergeClicked() {
        var arguments = new Arguments(
                initialPathField.getText(),
                solutionPathField.getText(),
                initialMessageField.getText());

        var validationResult = RepositoryValidator.validate(arguments);

        if (!validationResult.valid()) {
            var errorMessage = String.join("\n", validationResult.errors());
            showMessageDialog(this, errorMessage, "Validation Error", ERROR_MESSAGE);
            return;
        }

        resultArguments = arguments;
        dispose();
    }

    /**
     * Handles the save command button click.
     */
    private void onSaveConfigurationClicked() {
        var solutionPath = solutionPathField.getText();

        // Validate solution repository path
        var solutionValidation = RepositoryValidator.validateRepositoryPath(solutionPath, "Solution repository");
        if (!solutionValidation.valid()) {
            var errorMessage = String.join("\n", solutionValidation.errors());
            showMessageDialog(this, errorMessage, "Validation Error", ERROR_MESSAGE);
            return;
        }

        var solutionDir = Path.of(solutionPath);

        // Handle gitignore operations
        if (!handleGitignore(solutionDir))
            return;

        if (!ConfigurationFileManager.saveConfiguration(solutionDir, initialPathField.getText(),
                initialMessageField.getText(), configFilename))
            return;

        var message = String.format("""
                Configuration saved successfully!

                Created "%s"
                Path: "%s"

                You can now run the application without the GUI by executing it
                from the solution directory. The configuration will be loaded automatically.""",
                configFilename,
                solutionDir.toAbsolutePath());

        showMessageDialog(this, message, "Success", INFORMATION_MESSAGE);
    }

    /**
     * Handles .gitignore operations: checks if needed, prompts user, and stages the file.
     *
     * @param solutionDir the solution directory
     * @return true if operations completed successfully, false if user cancelled or error occurred
     */
    private boolean handleGitignore(Path solutionDir) {
        if (isInGitignore(solutionDir, configFilename))
            return true;

        // Ask user if they want to add it
        int result = showGitignoreDialog(configFilename);
        if (result == JOptionPane.CANCEL_OPTION)
            return false; // User cancelled

        if (result == JOptionPane.NO_OPTION)
            return true;

        if (!addToGitignore(solutionDir, configFilename))
            return false; // Error adding to gitignore

        stageFile(solutionDir, ".gitignore");
        return true;
    }

    /**
     * Shows a dialog asking user to add configuration file to .gitignore.
     *
     * @return YES_OPTION, NO_OPTION, or CANCEL_OPTION
     */
    private static int showGitignoreDialog(String configFilename) {
        return JOptionPane.showOptionDialog(
                null,
                """
                        The configuration file '%s' contains repository paths.

                        Do you want to add it to .gitignore to avoid committing sensitive paths?"""
                        .formatted(configFilename),
                "Add to .gitignore?",
                JOptionPane.YES_NO_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                new String[] { "Yes", "No", "Cancel" },
                "Yes");
    }

    /**
    * Handles the browse button click.
    *
    * @param targetField the text field to update
    */
    private void onBrowseRepoFolderClicked(JTextField targetField) {
        var chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

        if (!targetField.getText().isBlank())
            chooser.setCurrentDirectory(new java.io.File(targetField.getText()));

        var result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION)
            targetField.setText(chooser.getSelectedFile().getAbsolutePath());
    }

    //# ------------------------------------------------------------------
    //# Layout methods
    //# ------------------------------------------------------------------
    private void createLayout(String defaultInitialMessage) {

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        var content = (JComponent) getContentPane();
        content.setLayout(new BorderLayout(15, 15));
        content.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        var helpText = new JEditorPane();
        helpText.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        helpText.setContentType("text/html");
        helpText.setText(
                """
                        <html><body style="margin:0 0 16px 0;">
                        Given two repositories (a programming exercise statement and its solution), modifies the solution git repository to create an initial commit containing the exercise statement code.<br>
                        <div style="margin-top:4px;">For more information, visit: <a href="https://github.com/raul-izquierdo/merge-gits">https://github.com/raul-izquierdo/merge-gits</a></div>
                        </body></html>
                                """);
        helpText.setEditable(false);
        helpText.setOpaque(false);
        helpText.setBorder(null);
        var baseFont = UIManager.getFont("Label.font");
        helpText.setFont(baseFont.deriveFont(Font.PLAIN, baseFont.getSize2D() + 2f));
        helpText.setFocusable(false);
        helpText.addHyperlinkListener(event -> {
            if (event.getEventType() != HyperlinkEvent.EventType.ACTIVATED)
                return;
            if (!Desktop.isDesktopSupported())
                return;
            try {
                Desktop.getDesktop().browse(event.getURL().toURI());
            } catch (Exception ignored) {
                showMessageDialog(this, "Failed to open link", "Error", ERROR_MESSAGE);
            }
        });

        // Help text panel at the top
        var helpPanel = new JPanel(new BorderLayout());
        helpPanel.add(helpText, BorderLayout.CENTER);
        var separator = new JSeparator();
        separator.setBorder(BorderFactory.createEmptyBorder(20, 0, 12, 0));
        helpPanel.add(separator, BorderLayout.SOUTH);

        // Main panel with padding and grid layout for form fields
        var mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));

        var currentDir = System.getProperty("user.dir");

        // Initial repository row
        initialPathField = new JTextField(currentDir);
        mainPanel.add(createPathRow("Initial Repository:", initialPathField));
        mainPanel.add(Box.createVerticalStrut(10));

        // Solution repository row
        solutionPathField = new JTextField(currentDir);
        mainPanel.add(createPathRow("Solution Repository:", solutionPathField));
        mainPanel.add(Box.createVerticalStrut(20));

        // Commit message row
        initialMessageField = new JTextField(defaultInitialMessage);
        mainPanel.add(createLabeledTextFieldRow("Commit Message:", initialMessageField));
        mainPanel.add(Box.createVerticalStrut(20));

        // Buttons section
        final var buttonsPanel = new JPanel(new BorderLayout(10, 0));
        var saveButton = new JButton("Create configuration file...");
        var startButton = new JButton("Merge");

        saveButton.addActionListener(event -> onSaveConfigurationClicked());
        startButton.addActionListener(event -> onStartMergeClicked());

        buttonsPanel.add(saveButton, BorderLayout.WEST);
        buttonsPanel.add(startButton, BorderLayout.EAST);

        mainPanel.add(buttonsPanel);
        mainPanel.add(Box.createVerticalStrut(20));

        add(helpPanel, BorderLayout.NORTH);
        add(mainPanel, BorderLayout.CENTER);

        setMinimumSize(new Dimension(1100, 280));
        pack();
        setLocationRelativeTo(null);
        setResizable(false);
    }

    /**
     * Creates a panel with a label, text field, and browse button for path selection.
     *
     * @param labelText the label text
     * @param textField the text field
     * @return the panel
     */
    private JPanel createPathRow(String labelText, JTextField textField) {
        var panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        var label = new JLabel(labelText);
        label.setPreferredSize(new Dimension(120, 25));
        label.setMinimumSize(new Dimension(120, 25));
        label.setMaximumSize(new Dimension(120, 25));
        panel.add(label);
        panel.add(Box.createHorizontalStrut(5));

        textField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        panel.add(textField);
        panel.add(Box.createHorizontalStrut(5));

        var browseButton = new JButton("Browse");
        browseButton.setMaximumSize(new Dimension(80, 25));
        browseButton.addActionListener(event -> onBrowseRepoFolderClicked(textField));
        panel.add(browseButton);

        return panel;
    }

    /**
     * Creates a panel with a label and text field.
     *
     * @param labelText the label text
     * @param textField the text field
     * @return the panel
     */
    private JPanel createLabeledTextFieldRow(String labelText, JTextField textField) {
        var panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

        panel.add(new JLabel(labelText));
        panel.add(Box.createHorizontalStrut(5));

        textField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 25));
        panel.add(textField);

        return panel;
    }

}
