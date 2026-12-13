# Yamato Skill Test: TSV Normalization

This project provides a Java command-line implementation of first normalization and its reverse operation.

## Requirements

- Java 11 or newer
- UTF-8 TSV input/output files
- Windows or Linux

Java 11 compatibility was verified with:

```bash
javac --release 11 Solution.java
```

## Arguments

```text
java Solution <mode> <input-file> <output-file>
```

- `mode`: `first` or `reverse` (case-insensitive)
- `input-file`: existing UTF-8 TSV input file
- `output-file`: UTF-8 TSV file to create or overwrite

Input and output paths must be different.

## Compile

```bash
javac Solution.java
```

## Run

### First normalization

```bash
java Solution first first_normalization_input.txt first_normalization_output.txt
```

Example input:

```text
apple	fruit:sale
banana:cherry	fruit
	beverage
```

Example output:

```text
apple	fruit
apple	sale
banana	fruit
cherry	fruit
	beverage
```

### Reverse normalization

```bash
java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
```

Example input:

```text
fruit	apple
fruit	banana
beverage	
fruit	banana
beverage	coke
pet	dog
```

Example output:

```text
beverage	:coke
fruit	apple:banana:banana
pet	dog
```

## Tests

Compile and run the no-dependency test suite:

```bash
javac --release 11 Solution.java SolutionTest.java
java SolutionTest
```

The suite validates sample behavior, boundaries, validation failures, duplicate preservation, empty values, output safety, and round trips.

## Character encoding and characters

- Input and output use UTF-8 as Java character encoding.
- TSV data must contain printable ASCII characters in `0x20-0x7E`.
- Empty cells and trailing empty columns are supported.
- Tabs separate columns.
- Colons separate values during first normalization.

## Specification assumptions and limitations

Literal colons are reserved delimiters. Reverse normalization rejects a colon in either the key or value because it cannot provide an unambiguous, reversible representation without custom escaping, which the assignment does not specify.

Reverse normalization sorts keys with `TreeMap` and sorts values with `Collections.sort`. Duplicate values are retained. An empty value remains a leading, middle, or trailing colon element as applicable. For example, an empty and `coke` value become `:coke`.

The assignment does not explicitly require value sorting or key/value sorting. The existing sample and requested ascending output use sorted keys and values; sorting is therefore retained.

Reverse normalization followed by first normalization restores the normalized data represented by the rows, but may not restore the original row order or inter-key row order.

## Memory and complexity

First normalization uses `BufferedReader` and `BufferedWriter` and writes combinations directly through a temporary file.

- First-normalization time complexity is proportional to the number of generated Cartesian combinations.
- First-normalization streaming space usage is bounded by one row and its combination state, independent of input or output row count.
- Reverse normalization is in memory and is bounded to 1,000 input rows.

No output is replaced until first normalization or reverse normalization validation and generation complete successfully. Temporary output files are removed on failure.

## Deviation summary

- Literal colons are rejected in reverse-normalization keys and values to avoid delimiter ambiguity.
- The implementation does not escape or custom-encode colons.
- Key and value sorting in reverse normalization follows the expected ascending sample behavior.
