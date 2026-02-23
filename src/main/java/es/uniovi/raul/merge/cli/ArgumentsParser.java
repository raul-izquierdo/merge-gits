package es.uniovi.raul.merge.cli;

import static java.lang.String.*;

import es.uniovi.raul.merge.debug.Debug;
import es.uniovi.raul.merge.validation.RepositoryValidator;

import java.io.PrintStream;
import java.nio.file.Paths;
import java.util.Optional;

import picocli.CommandLine;
import picocli.CommandLine.ParameterException;

/**
 * Parses and validates command line arguments.
 * Returns Optional containing Arguments if successful, empty if help/version/validation errors.
 */
public final class ArgumentsParser {

    /**
     * Parses command line arguments.
     * Prints help, version, or errors as needed.
     * Returns empty Optional when: -h/--help used, -V/--version used, or validation errors occur.
     *
     * @param args the command line arguments
     * @return Optional with valid Arguments, or empty if help/version/validation error
     */
    public static Optional<Arguments> parse(String[] args) {
        return parse(args, System.out, System.err);
    }

    public static Optional<Arguments> parse(String[] args, PrintStream out, PrintStream err) {
        Debug.notNull(args, out, err);

        final Arguments arguments = new Arguments();
        final CommandLine picocli = new CommandLine(arguments)
                .setCaseInsensitiveEnumValuesAllowed(true)
                .setSeparator(" "); // Use space (`-g file`) instead of "=" (`-g=file`);

        try {
            picocli.parseArgs(args);

            if (picocli.isUsageHelpRequested()) {
                picocli.usage(out);
                return Optional.empty();
            }

            if (picocli.isVersionHelpRequested()) {
                picocli.printVersionHelp(out);
                return Optional.empty();
            }

            // If solution repository path is not provided, use current directory
            if (arguments.solutionRepositoryPath == null)
                arguments.solutionRepositoryPath = Paths.get("").toAbsolutePath().toString();

            var validationResult = RepositoryValidator.validate(arguments);

            if (!validationResult.valid()) {
                err.println("\n[Errors in command-line arguments:]");
                for (var error : validationResult.errors())
                    err.println("  - " + error);
                err.println();
                return Optional.empty();
            }

            return Optional.of(arguments);

        } catch (ParameterException ex) {
            System.err.println(format("%n[Error] %s%n", ex.getMessage()));
            picocli.usage(err);
            return Optional.empty();
        } catch (IllegalArgumentException ex) {
            err.println(format("%n[Validation Error] %s%n", ex.getMessage()));
            return Optional.empty();
        }
    }

}
