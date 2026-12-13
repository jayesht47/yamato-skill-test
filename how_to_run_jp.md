# `Solution.java` の実行方法

`Solution.java`は、UTF-8形式のTSVファイルを読み込み、UTF-8形式のTSVファイルに出力します。入力データには、`0x20`～`0x7E`の印字可能なASCII文字のみ使用できます。Shift-JISには対応していません。

## 必須引数

```text
java Solution <mode> <input-file> <output-file>
```

| 引数 | 必須 | 説明 |
|---|---:|---|
| `mode` | はい | 第一正規化は `first`、逆変換は `reverse` を指定します。大文字・小文字は区別しません。 |
| `input-file` | はい | 読み込む既存のUTF-8 TSVファイルのパスです。 |
| `output-file` | はい | 作成または上書きするUTF-8 TSVファイルのパスです。親ディレクトリが存在している必要があります。 |

相対パスは、ターミナルで現在位置にしているディレクトリからのパスとして解決されます。

## 必要な環境

Java 11以降のJDKをインストールしてください。Java 11互換性は `javac --release 11 Solution.java` で確認しています。

Javaのバージョン確認とコンパイルは、次のように実行します。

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

## 第一正規化

### Windows PowerShell

```powershell
java Solution first first_normalization_input.txt first_normalization_output.txt
```

### Linux

```bash
java Solution first first_normalization_input.txt first_normalization_output.txt
```

入力ファイルにはタブ区切りのセルを指定し、セル内の複数の値はコロンで区切ります。出力ファイルには、展開された組み合わせごとに正規化されたTSV行が作成または上書きされます。

## 第一正規化の逆変換

### Windows PowerShell

```powershell
java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
```

### Linux

```bash
java Solution reverse reverse_normalization_input.txt reverse_normalization_output.txt
```

入力ファイルはキーと値の2列だけを持つTSVファイルである必要があります。キーごとに行をグループ化し、キーは昇順で出力します。同じ値が複数回出現する場合も保持され、キーごとに値をソートしてコロンで連結します。

## 両方の処理をまとめて実行する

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

## 絶対パスを使用する場合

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

## テストおよび仕様に関する注意

- テストは、Windows 11、Ubuntu 22.04 LTS、Amazon Corretto 11および17で実施されています。
- 仕様は、ユニコード13.0に基づく正規化および逆正規化のアルゴリズムに従っています。
- 追加の依存関係はなく、標準のJavaライブラリのみを使用しています。

## 自動テスト

外部ライブラリを使用せず、次のコマンドでテストをコンパイルして実行します。

```bash
javac --release 11 Solution.java SolutionTest.java
java SolutionTest
```

## メモリ管理と仕様上の注意

- 第一正規化は`BufferedReader`と`BufferedWriter`を使用して、入力と出力を逐次処理します。
- 生成した組み合わせは直接出力するため、入力行数や出力行数に比例してメモリ使用量が増えません。
- 逆変換は最大1,000行までの制限があるため、メモリ上で処理します。
- 逆変換では、キーまたは値にリテラルのコロンを含めることはできません。コロンは区切り文字として予約されており、仕様では独自のエスケープ方式も定められていないためです。
- キーは昇順、キー内の値は昇順でソートします。
- 重複した値は保持します。
- 空のキーと空の値を使用できます。空の値は、`beverage\t`や出力例の`:coke`として扱われます。
- 逆変換後に第一正規化を実行すると正規化データは復元できますが、元の行順序は完全には復元されない場合があります。
