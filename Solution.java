import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Provides two file-based TSV normalization utilities:
 *
 * <ol>
 *   <li>{@link #firstNormalization(String, String)} expands colon-separated cells
 *       and writes their Cartesian combinations.</li>
 *   <li>{@link #reverseNormalization(String, String)} groups two-column key/value
 *       rows and joins values with colons.</li>
 * </ol>
 *
 * <h2>Command-line usage</h2>
 * <pre>{@code
 * java Solution <mode> <input-file> <output-file>
 * }</pre>
 *
 * <h2>Required arguments</h2>
 * <ul>
 *   <li>{@code mode}: either {@code first} or {@code reverse}.
 *       Use {@code first} for first normalization and {@code reverse} for
 *       reverse normalization.</li>
 *   <li>{@code input-file}: the path to an existing UTF-8 TSV file. The path
 *       is resolved from the directory where the command is run.</li>
 *   <li>{@code output-file}: the path of the UTF-8 TSV file to create or
 *       overwrite. The parent directory must already exist.</li>
 * </ul>
 *
 * <h2>Examples</h2>
 * <pre>{@code
 * java Solution first first_normalization_input.txt first_normalization_output.txt
 * java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
 * }</pre>
 *
 * <p>Input and output text use UTF-8. TSV cell data must contain only printable
 * ASCII characters in the range {@code 0x20-0x7E}. Empty cells are supported.
 * Shift-JIS is not supported as an input or output encoding.</p>
 *
 * <p>First normalization uses buffered streaming and writes each generated row
 * directly to a temporary output file before replacing the requested output.
 * Reverse normalization is bounded in memory by the assignment's 1,000-row limit.</p>
 *
 * <p>Literal colons are reserved delimiters and are rejected in reverse-normalization
 * keys and values. This is a documented deviation required to avoid ambiguous
 * and non-reversible delimiter representations.</p>
 *
 * @author Jayesh Thakur
 * @version 1.0.0
 */
public class Solution {

    private static final int MAX_FIRST_NORMALIZATION_COLUMNS = 5;
    private static final int MAX_VALUES_PER_FIRST_NORMALIZATION_CELL = 10;
    private static final int MAX_FIRST_NORMALIZATION_CELL_LENGTH = 10_000;
    private static final int MAX_REVERSE_NORMALIZATION_ROWS = 1_000;
    private static final int MAX_REVERSE_NORMALIZATION_CELL_LENGTH = 100;
    private static final int MAX_GROUPED_VALUES = 10;
    private static final char MIN_PRINTABLE_ASCII = 0x20;
    private static final char MAX_PRINTABLE_ASCII = 0x7E;

    /**
     * Performs first-normalization using a TSV file.
     *
     * <p>Each colon-separated value in a cell is expanded into a separate row.
     * When a row has multiple multi-valued cells, the method produces their
     * Cartesian product, while keeping the original row and column order.</p>
     *
     * @param inputFile  the TSV file to read
     * @param outputFile the TSV file to create
     * @throws IOException if the input/output file cannot be read or written
     * @throws IllegalArgumentException if the TSV structure violates the specification
     */
    public static void firstNormalization(String inputFile, String outputFile)
            throws IOException, IllegalArgumentException {
        Path inputPath = validateInputAndOutputPaths(inputFile, outputFile);
        Path outputPath = Path.of(outputFile).toAbsolutePath().normalize();

        Path temporaryOutput = null;
        int columnCount = -1;

        try {
            temporaryOutput = createTemporaryOutput(outputPath);

            try (BufferedReader reader = Files.newBufferedReader(inputPath, StandardCharsets.UTF_8);
                 BufferedWriter writer = Files.newBufferedWriter(
                         temporaryOutput, StandardCharsets.UTF_8)) {

                String line;
                int lineNumber = 0;

                while ((line = reader.readLine()) != null) {
                    lineNumber++;

                    // -1 preserves trailing empty columns, for example a row ending in a tab.
                    String[] cells = line.split("\t", -1);

                    if (columnCount == -1) {
                        columnCount = cells.length;
                        if (columnCount > MAX_FIRST_NORMALIZATION_COLUMNS) {
                            throw new IllegalArgumentException(
                                    "Line " + lineNumber + ": the row has " + cells.length
                                            + " columns; the maximum is "
                                            + MAX_FIRST_NORMALIZATION_COLUMNS + ".");
                        }
                    } else if (cells.length != columnCount) {
                        throw new IllegalArgumentException(
                                "Line " + lineNumber + ": expected " + columnCount
                                        + " columns but found " + cells.length + ".");
                    }

                    // Convert each cell into its colon-separated values.
                    List<List<String>> columnValues = new ArrayList<>();
                    for (int columnIndex = 0; columnIndex < cells.length; columnIndex++) {
                        String cell = cells[columnIndex];

                        if (cell.length() > MAX_FIRST_NORMALIZATION_CELL_LENGTH) {
                            throw new IllegalArgumentException(
                                    "Line " + lineNumber + ", column " + (columnIndex + 1)
                                            + ": cell length exceeds "
                                            + MAX_FIRST_NORMALIZATION_CELL_LENGTH + " characters.");
                        }

                        validatePrintableAscii(
                                cell, lineNumber, columnIndex + 1,
                                "first-normalization cell");

                        String[] parts = cell.split(":", -1);
                        if (parts.length > MAX_VALUES_PER_FIRST_NORMALIZATION_CELL) {
                            throw new IllegalArgumentException(
                                    "Line " + lineNumber + ", column " + (columnIndex + 1)
                                            + ": the cell contains " + parts.length
                                            + " colon-separated values; the maximum is "
                                            + MAX_VALUES_PER_FIRST_NORMALIZATION_CELL + ".");
                        }

                        List<String> values = new ArrayList<>();
                        Collections.addAll(values, parts);
                        columnValues.add(values);
                    }

                    // The existing Cartesian-product algorithm is preserved, but
                    // each generated row is written immediately instead of stored.
                    combineCells(columnValues, 0, new String[columnCount], writer);
                }
            }

            replaceTemporaryOutput(temporaryOutput, outputPath);
            temporaryOutput = null;

        } finally {
            if (temporaryOutput != null) {
                Files.deleteIfExists(temporaryOutput);
            }
        }
    }

    /** Recursively generates and writes one Cartesian-product row at a time. */
    private static void combineCells(List<List<String>> columnValues, int columnIndex,
                                     String[] currentRow, BufferedWriter writer)
            throws IOException {
        if (columnIndex == columnValues.size()) {
            writer.write(String.join("\t", currentRow));
            writer.newLine();
            return;
        }

        for (String value : columnValues.get(columnIndex)) {
            currentRow[columnIndex] = value;
            combineCells(columnValues, columnIndex + 1, currentRow, writer);
        }
    }

    /**
     * Performs the reverse of first-normalization using a two-column TSV file.
     *
     * <p>Rows with the same key are grouped by key in ascending order. Their
     * values are kept (including duplicates), sorted in ascending order, and
     * joined with a colon. Empty values produce an empty element, as in {@code :coke}.</p>
     *
     * @param inputFile  the key/value TSV file to read
     * @param outputFile the grouped TSV file to create
     * @throws IOException if the input/output file cannot be read or written
     * @throws IllegalArgumentException if the TSV structure violates the specification
     */
    public static void reverseNormalization(String inputFile, String outputFile)
            throws IOException, IllegalArgumentException {
        validateInputAndOutputPaths(inputFile, outputFile);
        Path inputPath = Path.of(inputFile).toAbsolutePath().normalize();

        List<String> inputLines = Files.readAllLines(inputPath, StandardCharsets.UTF_8);
        if (inputLines.size() > MAX_REVERSE_NORMALIZATION_ROWS) {
            throw new IllegalArgumentException(
                    "The reverse-normalization input has " + inputLines.size()
                            + " rows; the maximum is " + MAX_REVERSE_NORMALIZATION_ROWS + ".");
        }

        // TreeMap sorts keys in ascending ASCII/UTF-16 lexicographical order.
        Map<String, List<String>> groupedValues = new TreeMap<>();

        for (int lineIndex = 0; lineIndex < inputLines.size(); lineIndex++) {
            String line = inputLines.get(lineIndex);
            String[] columns = line.split("\t", -1);

            if (columns.length != 2) {
                throw new IllegalArgumentException(
                        "Line " + (lineIndex + 1) + ": expected 2 columns but found "
                                + columns.length + " (line and column values must be TSV-separated).");
            }

            for (int columnIndex = 0; columnIndex < columns.length; columnIndex++) {
                String cell = columns[columnIndex];

                if (cell.length() > MAX_REVERSE_NORMALIZATION_CELL_LENGTH) {
                    throw new IllegalArgumentException(
                            "Line " + (lineIndex + 1) + ", column " + (columnIndex + 1)
                                    + ": cell length exceeds "
                                    + MAX_REVERSE_NORMALIZATION_CELL_LENGTH + " characters.");
                }

                validatePrintableAscii(
                        cell, lineIndex + 1, columnIndex + 1,
                        "reverse-normalization key/value");

                if (cell.indexOf(':') >= 0) {
                    throw new IllegalArgumentException(
                            "Line " + (lineIndex + 1) + ", column " + (columnIndex + 1)
                                    + ": literal colons are not supported because ':' is "
                                    + "reserved for first-normalization delimiters.");
                }
            }

            groupedValues.computeIfAbsent(columns[0], ignored -> new ArrayList<>()).add(columns[1]);
        }

        List<String> outputLines = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : groupedValues.entrySet()) {
            List<String> values = entry.getValue();
            if (values.size() > MAX_GROUPED_VALUES) {
                throw new IllegalArgumentException(
                        "Key '" + entry.getKey() + "' has " + values.size()
                                + " grouped values; the maximum is " + MAX_GROUPED_VALUES
                                + ".");
            }

            Collections.sort(values);
            outputLines.add(entry.getKey() + "\t" + String.join(":", values));
        }

        writeLinesAtomically(outputFile, outputLines);
    }

    /**
     * Entry point for running one of the TSV normalization operations.
     *
     * @param args positional command-line arguments: {@code mode input-file output-file}
     */
    public static int run(String[] args) {
        if (args == null || args.length != 3) {
            System.err.println("Usage:");
            System.err.println("  java Solution first <input.tsv> <output.tsv>");
            System.err.println("  java Solution reverse <input.tsv> <output.tsv>");
            return 1;
        }

        try {
            switch (args[0].toLowerCase()) {
                case "first":
                    firstNormalization(args[1], args[2]);
                    return 0;
                case "reverse":
                    reverseNormalization(args[1], args[2]);
                    return 0;
                default:
                    throw new IllegalArgumentException(
                            "Unknown mode '" + args[0] + "'. Use 'first' or 'reverse'.");
            }
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("Error: " + exception.getMessage());
            return 1;
        }
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    private static Path validateInputAndOutputPaths(String inputFile, String outputFile)
            throws IOException, IllegalArgumentException {
        if (inputFile == null || inputFile.isBlank()) {
            throw new IllegalArgumentException("The input-file argument is required and cannot be blank.");
        }
        if (outputFile == null || outputFile.isBlank()) {
            throw new IllegalArgumentException("The output-file argument is required and cannot be blank.");
        }

        Path inputPath = Path.of(inputFile).toAbsolutePath().normalize();
        Path outputPath = Path.of(outputFile).toAbsolutePath().normalize();

        if (!Files.exists(inputPath)) {
            throw new java.nio.file.NoSuchFileException(
                    "Input file does not exist: " + inputPath);
        }
        if (!Files.isRegularFile(inputPath)) {
            throw new IllegalArgumentException("Input path is not a regular file: " + inputPath);
        }

        if (inputPath.equals(outputPath)) {
            throw new IllegalArgumentException(
                    "Input and output paths must be different. Existing input file: " + inputPath);
        }

        if (Files.exists(outputPath)) {
            if (Files.isDirectory(outputPath)) {
                throw new IllegalArgumentException("Output path is a directory: " + outputPath);
            }
            if (Files.isSameFile(inputPath, outputPath)) {
                throw new IllegalArgumentException(
                        "Input and output refer to the same file: " + inputPath);
            }
        }

        Path outputParent = outputPath.getParent();
        if (outputParent == null || !Files.isDirectory(outputParent)) {
            throw new IllegalArgumentException(
                    "Output parent directory does not exist or is inaccessible: "
                            + (outputParent == null ? outputPath : outputParent));
        }

        return inputPath;
    }

    private static Path createTemporaryOutput(Path outputPath) throws IOException {
        Path parent = outputPath.getParent();
        return Files.createTempFile(parent, ".solution-output-", ".tmp");
    }

    private static void replaceTemporaryOutput(Path temporaryOutput, Path outputPath)
            throws IOException {
        try {
            Files.move(
                    temporaryOutput,
                    outputPath,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
            Files.move(
                    temporaryOutput,
                    outputPath,
                    StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void writeLinesAtomically(String outputFile, List<String> lines)
            throws IOException {
        Path outputPath = Path.of(outputFile).toAbsolutePath().normalize();
        Path temporaryOutput = null;

        try {
            temporaryOutput = createTemporaryOutput(outputPath);
            try (BufferedWriter writer = Files.newBufferedWriter(
                    temporaryOutput, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            }

            replaceTemporaryOutput(temporaryOutput, outputPath);
            temporaryOutput = null;
        } finally {
            if (temporaryOutput != null) {
                Files.deleteIfExists(temporaryOutput);
            }
        }
    }

    private static void validatePrintableAscii(
            String value, int lineNumber, int columnNumber, String description)
            throws IllegalArgumentException {
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character < MIN_PRINTABLE_ASCII || character > MAX_PRINTABLE_ASCII) {
                throw new IllegalArgumentException(
                        "Line " + lineNumber + ", column " + columnNumber
                                + ": " + description + " contains character '"
                                + (Character.isISOControl(character)
                                ? String.format("\\u%04X", (int) character)
                                : character)
                                + "' outside the printable ASCII range 0x20-0x7E.");
            }
        }
    }
}
