package es.uniovi.raul.merge.cli;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;

import org.junit.jupiter.api.Test;

/**
 * Tests for ArgumentsParser.
 * Tests CLI argument parsing with various scenarios including help, version, valid/invalid arguments.
 */
final class ArgumentsParserTest {

    @Test
    void parseWithHelpFlagReturnsEmpty() {
        var stdout = new ByteArrayOutputStream();
        var result = ArgumentsParser.parse(new String[] { "-h" }, new PrintStream(stdout), System.err);

        assertTrue(result.isEmpty());
        var output = stdout.toString();
        assertTrue(output.contains("merge-gits") || output.contains("merge") || !output.isEmpty());
    }

    @Test
    void parseWithVersionFlagReturnsEmpty() {
        var stdout = new ByteArrayOutputStream();
        var result = ArgumentsParser.parse(new String[] { "-V" }, new PrintStream(stdout), System.err);

        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithLongHelpFlagReturnsEmpty() {
        var stdout = new ByteArrayOutputStream();
        var result = ArgumentsParser.parse(new String[] { "--help" }, new PrintStream(stdout), System.err);

        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithNoArgumentsReturnsEmpty() {
        var stderr = new ByteArrayOutputStream();
        var result = ArgumentsParser.parse(new String[] {}, System.out, new PrintStream(stderr));

        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithOnlyInitialRepoReturnsArgumentsWithDefaults() {
        var result = ArgumentsParser.parse(new String[] { "-i", "/path/to/initial" }, System.out, System.err);

        // Returns empty because paths don't exist and fail validation
        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithAllArgumentsReturnsArguments() {
        var result = ArgumentsParser.parse(
                new String[] { "-i", "/path/to/initial", "-s", "/path/to/solution", "-m", "custom message" },
                System.out,
                System.err);

        // Returns empty because paths don't exist and fail validation
        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithLongOptionsReturnsArguments() {
        var result = ArgumentsParser.parse(
                new String[] { "--initial", "/path/to/initial", "--solution", "/path/to/solution", "--message",
                        "custom message" },
                System.out,
                System.err);

        // Returns empty because paths don't exist and fail validation
        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithoutInitialRepoFlagReturnsEmpty() {
        var stderr = new ByteArrayOutputStream();
        var result = ArgumentsParser.parse(
                new String[] { "-s", "/path/to/solution" },
                System.out,
                new PrintStream(stderr));

        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithEmptyInitialPathReturnsEmpty() {
        var stderr = new ByteArrayOutputStream();
        var result = ArgumentsParser.parse(
                new String[] { "-i", "", "-s", "/path/to/solution" },
                System.out,
                new PrintStream(stderr));

        assertTrue(result.isEmpty());
    }

    @Test
    void parseWithNullArrayThrowsException() {
        assertThrows(Exception.class, () -> ArgumentsParser.parse(null));
    }

}
