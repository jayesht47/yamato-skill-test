# How to Run `Solution.java`

`Solution.java` reads UTF-8 TSV files and writes UTF-8 TSV files. Input data must contain only printable ASCII characters from `0x20` through `0x7E`; Shift-JIS is not supported.

## Required arguments

```text
java Solution <mode> <input-file> <output-file>
```

| Argument | Required | Description |
|---|---:|---|
| `mode` | Yes | Use `first` for first normalization or `reverse` for reverse normalization. Mode names are case-insensitive. |
| `input-file` | Yes | Path to an existing UTF-8 TSV file. |
| `output-file` | Yes | UTF-8 TSV file to create or overwrite. The parent directory must already exist. |

Relative input and output paths are resolved from the terminal's current directory.

## Prerequisites

Install Java 11 or a newer JDK. Java 11 compatibility was verified with `javac --release 11 Solution.java`.

Check Java and compile:

### Windows PowerShell

```powershell
java -version
javac Solution.java
```

### Linux

```bash
java -version
javac Solution.java
```

## First normalization

### Windows PowerShell

```powershell
java Solution first first_normalization_input.txt first_normalization_output.txt
```

### Linux

```bash
java Solution first first_normalization_input.txt first_normalization_output.txt
```

The input file contains tab-separated cells, and values inside a cell are separated by colons. The output file is created or overwritten with one normalized TSV row for each expanded combination.

## Reverse normalization

### Windows PowerShell

```powershell
java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
```

### Linux

```bash
java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
```

The input file must contain exactly two TSV columns: key and value. Rows are grouped by key, keys are written in ascending order, duplicate values remain, values are sorted within each key, and values are joined with colons.

## Run both operations

### Windows PowerShell

```powershell
javac Solution.java
java Solution first first_normalization_input.txt first_normalization_output.txt
java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
```

### Linux

```bash
javac Solution.java
java Solution first first_normalization_input.txt first_normalization_output.txt
java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
```

## Absolute path examples

### Windows PowerShell

```powershell
javac "E:\exams\yamato-skill-test\Solution.java"
java -cp "E:\exams\yamato-skill-test" Solution first "E:\exams\yamato-skill-test\first_normalization_input.txt" "E:\exams\yamato-skill-test\first_normalization_output.txt"
```

### Linux

```bash
javac /path/to/yamato-skill-test/Solution.java
java -cp /path/to/yamato-skill-test Solution first /path/to/yamato-skill-test/first_normalization_input.txt /path/to/yamato-skill-test/first_normalization_output.txt
```

## Automated tests

Compile and run the no-dependency test suite:

```bash
javac --release 11 Solution.java SolutionTest.java
java SolutionTest
```

## Memory and specification notes

- First normalization reads and writes incrementally with `BufferedReader` and `BufferedWriter`.
- Generated combinations are written directly; input/output row count does not determine retained memory usage.
- Reverse normalization remains in memory because it is limited to 1,000 input rows.
- Literal colons are rejected in reverse-normalization keys and values because colons are reserved delimiters and custom escaping is not specified.
- Keys are sorted in ascending order and values are sorted within each key.
- Duplicate values are retained.
- Empty keys and values are supported. An empty value is represented naturally during grouping, such as `:coke`.
- Reverse normalization followed by first normalization restores normalized data but may change original row order.

