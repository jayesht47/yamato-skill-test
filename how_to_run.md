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

Install a Java JDK 25 or a compatible JDK.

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

