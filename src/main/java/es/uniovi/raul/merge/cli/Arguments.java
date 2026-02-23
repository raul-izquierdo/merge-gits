package es.uniovi.raul.merge.cli;

import picocli.CommandLine.*;

// CHECKSTYLE:OFF

@Command(name = "merge-gits", showDefaultValues = true, mixinStandardHelpOptions = true, usageHelpAutoWidth = true, description = Messages.DESCRIPTION, footer = Messages.CREDITS, versionProvider = PomVersionReader.class)
public class Arguments {

    public static final String DEFAULT_COMMIT_MESSAGE = "initial code";

    public Arguments() {
    }

    public Arguments(String initialRepositoryPath, String solutionRepositoryPath, String initialCommitMessage) {
        this.initialRepositoryPath = initialRepositoryPath;
        this.solutionRepositoryPath = solutionRepositoryPath;
        this.initialCommitMessage = initialCommitMessage;
    }

    @Option(names = { "-i",
            "--initial" }, description = "Path to the project that contains the repository with the initial exercise code.")
    public String initialRepositoryPath;

    @Option(names = { "-s",
            "--solution" }, description = "Path to the project that contains the repository with the exercise solution (defaults to current directory when omitted).")
    public String solutionRepositoryPath;

    @Option(names = { "-m",
            "--message" }, description = "Commit message for the initial code commit.", defaultValue = DEFAULT_COMMIT_MESSAGE)
    public String initialCommitMessage;

}

class Messages {
    static final String DESCRIPTION = """

            Given two repositories (a programming exercise statement and its solution), modifies the solution git repository to create an initial commit containing the exercise statement code.
            For more information, visit: https://github.com/raul-izquierdo/merge-gits
            """;

    static final String CREDITS = """

            Escuela de Ingeniería Informática, Universidad de Oviedo.
            Raúl Izquierdo Castanedo (raul@uniovi.es)
            """;

}

class PomVersionReader implements IVersionProvider {
    public String[] getVersion() throws Exception {
        return new String[] { Arguments.class.getPackage().getImplementationVersion() };
    }
}
