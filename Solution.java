import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Provides two file-based TSV normalization utilities:
 *
 * <ol>
 *   <li>{@link #FirstNormalization(String, String)} expands colon-separated cells
 *       and writes their Cartesian combinations.</li>
 *   <li>{@link #ReverseNormalization(String, String)} groups two-column key/value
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
 * @author Jayesh Thakur
 * @version 1.0.0
 */
public class Solution {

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
    public static void FirstNormalization(String inputFile, String outputFile)
            throws IOException, IllegalArgumentException {
        List<String> inputLines = Files.readAllLines(Path.of(inputFile), StandardCharsets.UTF_8);
        if (inputLines.isEmpty()) {
            Files.writeString(Path.of(outputFile), "", StandardCharsets.UTF_8);
            return;
        }

        int columnCount = -1;
        List<String> outputLines = new ArrayList<>();

        // Iterating over the input file and performing transformation to the output file we move line by line
        for (int lineIndex = 0; lineIndex < inputLines.size(); lineIndex++) {
            String line = inputLines.get(lineIndex);

            // -1 preserves an empty final cell, for example a line ending in a tab.
            String[] cells = line.split("\t", -1);

            if (columnCount == -1) {
                columnCount = cells.length;
                if (columnCount > 5) {
                    throw new IllegalArgumentException("A row cannot contain more than 5 columns.");
                }
            } else if (cells.length != columnCount) {
                throw new IllegalArgumentException(
                        "Invalid TSV at line " + (lineIndex + 1) + ": expected "
                                + columnCount + " columns but found " + cells.length + ".");
            }

            // One list represents the values available for each original column.
            List<List<String>> columnValues = new ArrayList<>();
            for (String cell : cells) {
                if (cell.length() > 10000) {
                    throw new IllegalArgumentException(
                            "A cell exceeds the 10000-character limit at line " + (lineIndex + 1) + ".");
                }

                if (!containsOnlyPrintableAscii(cell)) {
                    throw new IllegalArgumentException(
                            "A cell contains a character outside the printable ASCII range "
                                    + "(0x20-0x7E) at line " + (lineIndex + 1) + ".");
                }

                String[] parts = cell.split(":", -1);
                if (parts.length > 10) {
                    throw new IllegalArgumentException(
                            "A cell cannot contain more than 10 colon-separated values at line "
                                    + (lineIndex + 1) + ".");
                }

                List<String> values = new ArrayList<>();
                Collections.addAll(values, parts);
                columnValues.add(values);
            }

            // Build all combinations for this row, and append one TSV row per combination.
            combineCells(columnValues, 0, new String[columnCount], outputLines);
        }

        writeLines(outputFile, outputLines);
    }

    /** Recursively creates the Cartesian(matrix) product of the values in a row. */
    private static void combineCells(List<List<String>> columnValues, int columnIndex,
                                     String[] currentRow, List<String> outputLines) {
        if (columnIndex == columnValues.size()) {
            outputLines.add(String.join("\t", currentRow));
            return;
        }

        for (String value : columnValues.get(columnIndex)) {
            currentRow[columnIndex] = value;
            combineCells(columnValues, columnIndex + 1, currentRow, outputLines);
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
    public static void ReverseNormalization(String inputFile, String outputFile)
            throws IOException, IllegalArgumentException {
        List<String> inputLines = Files.readAllLines(Path.of(inputFile), StandardCharsets.UTF_8);
        if (inputLines.size() > 1000) {
            throw new IllegalArgumentException("The reverse-normalization input cannot contain more than 1000 rows.");
        }

        // TreeMap naturally keeps keys in ascending (lexicographical) order.
        Map<String, List<String>> groupedValues = new TreeMap<>();
        
        // For loop to iterate over all the input lines and process them one by one 
        for (int lineIndex = 0; lineIndex < inputLines.size(); lineIndex++) {
            String line = inputLines.get(lineIndex);
            String[] columns = line.split("\t", -1);

            if (columns.length != 2) {
                throw new IllegalArgumentException(
                        "Invalid TSV at line " + (lineIndex + 1) + ": expected 2 columns but found "
                                + columns.length + ".");
            }

            if (columns[0].length() > 100 || columns[1].length() > 100) {
                throw new IllegalArgumentException(
                        "A key or value exceeds the 100-character limit at line " + (lineIndex + 1) + ".");
            }

            if (!containsOnlyPrintableAscii(columns[0])
                    || !containsOnlyPrintableAscii(columns[1])) {
                throw new IllegalArgumentException(
                        "A key or value contains a character outside the printable ASCII range "
                                + "(0x20-0x7E) at line " + (lineIndex + 1) + ".");
            }

            groupedValues.computeIfAbsent(columns[0], ignored -> new ArrayList<>()).add(columns[1]);
        }

        List<String> outputLines = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : groupedValues.entrySet()) {
            List<String> values = entry.getValue();
            if (values.size() > 10) {
                throw new IllegalArgumentException(
                        "Key '" + entry.getKey() + "' has more than 10 grouped values.");
            }

            // Sorting gives a stable ascending output and also sorts duplicate values consistently.
            Collections.sort(values);
            outputLines.add(entry.getKey() + "\t" + String.join(":", values));
        }

        writeLines(outputFile, outputLines);
    }

    /** Writes a TSV result as a text file and ensures the final line also ends with a newline. */
    private static void writeLines(String outputFile, List<String> lines) throws IOException {
        String content = String.join(System.lineSeparator(), lines);
        if (!lines.isEmpty()) {
            // using System.lineSeparator to support both windows and linux
            content += System.lineSeparator();
        }
        Files.writeString(Path.of(outputFile), content, StandardCharsets.UTF_8);
    }

    /** Returns true only when every character is in the printable ASCII range 0x20-0x7E. */
    private static boolean containsOnlyPrintableAscii(String value) {
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character < 0x20 || character > 0x7e) {
                return false;
            }
        }

        return true;
    }

    /**
     * Entry point for running one of the TSV normalization operations.
     *
     * <p>Exactly three command-line arguments are required:</p>
     * <ol>
     *   <li>{@code args[0]} - the mode: {@code first} or {@code reverse}.</li>
     *   <li>{@code args[1]} - the existing UTF-8 input TSV file path.</li>
     *   <li>{@code args[2]} - the UTF-8 output TSV file path to create or overwrite.</li>
     * </ol>
     *
     * <p>Examples:</p>
     * <pre>{@code
     * java Solution first first_normalization_input.txt first_normalization_output.txt
     * java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
     * }</pre>
     *
     * @param args positional command-line arguments: {@code mode input-file output-file}
     */
    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage:");
            System.err.println("  java Solution first <input.tsv> <output.tsv>");
            System.err.println("  java Solution reverse <input.tsv> <output.tsv>");
            System.exit(1);
        }

        try {
            switch (args[0].toLowerCase()) {
                case "first":
                    FirstNormalization(args[1], args[2]);
                    break;
                case "reverse":
                    ReverseNormalization(args[1], args[2]);
                    break;
                default:
                    throw new IllegalArgumentException(
                            "Unknown mode '" + args[0] + "'. Use 'first' or 'reverse'.");
            }
        } catch (IOException | IllegalArgumentException exception) {
            System.err.println("Error: " + exception.getMessage());
            System.exit(1);
        }
    }
}
