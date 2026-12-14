# obfuscation-tool

[![build](https://github.com/mmarinschek/obfuscation-tool/actions/workflows/build.yml/badge.svg)](https://github.com/mmarinschek/obfuscation-tool/actions/workflows/build.yml)

A Java library that replaces personal and business data in JSON and CSV exports with synthetic values.
The same input value and seed always produce the same output value, in every file and in every run.

## What it does

- Reads a set of JSON or CSV files (for example one file per database table). A JSON file is an array of flat
  objects. A CSV file has a header line. Both formats can be mixed in one run and use the same replacements.
- Replaces configured fields with synthetic values: first names, last names, usernames, emails, company names,
  street names, cities, zip codes, phone numbers.
- Derives every replacement from an HMAC-SHA256 of the original value and a seed. A person who appears in three
  files gets the same synthetic name in all three, so references between files stay intact.
- Limits each replacement to the longest original value of that field, so the result still fits the column
  width of the system it is imported into. `USERNAME` and `PATTERN` are exceptions, see Obfuscation types.
- Applies a mapping only to rows that match a condition (`setApplyIf`), for example when one `value` column
  contains phone numbers in some rows and emails in others. The conditions of a field must cover every row
  that has a value in it, see Conditions.
- Lets preprocessors collect values from one file and use them as replacements in another file
  (`register` / `getRegisteredValue`).
- Fails when two rows of a file get the same replacement in a field that is marked as unique (default for
  emails). This also happens when the original value occurs twice. Rows without a value are not checked.
  `checkUniqueness(false)` on the field mapping switches the check off.
- Generates phone numbers, cities, zip codes and street names for the EU member states and Switzerland.
  The countries can be restricted for the whole configuration or for a single field (`withCountries`).
- Works on files (`obfuscateFiles`) or on data in memory (`obfuscateInMemory`).

## Limits

- This is pseudonymization, not anonymization. Whoever has the seed can test whether a known value maps to a
  given replacement. Treat the seed like the original data.
- Fields that are not configured keep their values. A JSON file is written with new formatting (line breaks,
  indentation). Numbers keep all their digits: `1.10` stays `1.10`. Only an exponent is written in upper case
  (`1e-7` becomes `1E-7`). A decimal number of a JSON file is a `BigDecimal` in a condition, a preprocessor or
  a `FIXED` closure.
- The configuration is a Groovy script and runs as code. Only use configurations from a source you trust.
- An error message can contain the original value that caused the error, for example an email without `@`.
- The output directory must not be the input directory. A file name that points outside the input or output
  directory (`../persons.csv`) is rejected before a file is read.
- Only top-level fields of each JSON object are handled. Nested objects are copied unchanged.
- A CSV file is written in a normal form, see CSV files. The values are the same, the quoting can differ from
  the input.
- All files are loaded into memory.
- The lists of first and last names are German and English.
- A zip code has the format of its country, but it is not a zip code of the generated city.
- The country of a row depends on all its address fields together. The same original city can therefore become
  different cities in different rows. `countryFrom` changes that, see Countries.

## Installation

The library is on Maven Central.

```xml
<dependency>
    <groupId>io.github.mmarinschek</groupId>
    <artifactId>obfuscation-tool</artifactId>
    <version>0.3.0</version>
</dependency>
```

Gradle:

```groovy
implementation 'io.github.mmarinschek:obfuscation-tool:0.3.0'
```

Requires Java 11 or later. The Java package is `io.github.mmarinschek.obfuscation`.

## Build

```
mvn clean verify
```

Requires Java 11 or later and Maven. The build runs on GitHub for Java 11, 17 and 21.

## Usage

The configuration is a Groovy script that returns an `ObfuscationConfigs` object:

```groovy
import io.github.mmarinschek.obfuscation.api.*

def config = new ObfuscationConfigs(System.getenv("OBFUSCATION_SEED"))
    .addFileConfig(new ObfuscationConfig("persons.json")
        .obfuscate("firstName", ObfuscationType.FIRST_NAME)
        .obfuscate("lastName", ObfuscationType.LAST_NAME)
        .obfuscate("username", ObfuscationType.USERNAME)
        .obfuscate("email", ObfuscationType.EMAIL)
    )
    .addFileConfig(new ObfuscationConfig("contacts.json")
        .obfuscate(new FieldMapping("value", ObfuscationType.TEL_NUMBER)
            .setApplyIf({ data -> data.contactType in ['TEL', 'FAX'] }))
        .obfuscate(new FieldMapping("value", ObfuscationType.EMAIL)
            .setApplyIf({ data -> data.contactType == 'EMAIL' }))
    )

config
```

Run it from Java:

```java
ObfuscationTool tool = ObfuscationTool.loadFromConfigFile("obfuscationConfigs.groovy")
    .withProgressMonitor(ObfuscationProgressMonitor.log());

ObfuscationResult result = tool.obfuscateFiles("input", "output");
```

Files are processed in the order in which they are configured. A file name can contain subdirectories
(`crm/persons.json`); the file is written to the same subdirectory of the output directory. A file that is listed without mappings is
copied unchanged.

A complete example with preprocessors and conditional replacements is in
`src/test/resources/testObfuscationConfigs.groovy`.

## Conditions

A field mapping with `setApplyIf` is applied only to the rows for which the closure returns `true`. Two checks
prevent that an original value stays in the output because of a condition:

- Every row that has a value in the field must match one of the mappings of that field. The obfuscation fails
  for a row that matches none and names the file, the row and the field, not the value. Rows that are to keep
  their value need a mapping of type `NONE`:

  ```groovy
  new ObfuscationConfig("contacts.json")
      .obfuscate(new FieldMapping("value", ObfuscationType.TEL_NUMBER)
          .setApplyIf({ data -> data.contactType in ['TEL', 'FAX'] }))
      .obfuscate(new FieldMapping("value", ObfuscationType.EMAIL)
          .setApplyIf({ data -> data.contactType == 'EMAIL' }))
      .obfuscate(new FieldMapping("value", ObfuscationType.NONE)
          .setApplyIf({ data -> data.contactType == 'WEB' }))
  ```

  A new contact type in the data, for example `MOBILE`, fails the obfuscation until the configuration says
  what to do with it.
- Every condition must match at least one row of a file that has rows. A condition that matches nothing is
  usually a mistake, for example a comparison with a number in a CSV file. `mayMatchNoRow()` on the field
  mapping allows it, for a file that can be without such rows.

Rows without a value in the field are not checked. A field that also has a mapping without a condition is
covered for every row.

## CSV files

A configured file whose name ends in `.csv` is read and written as CSV. All other files are read and written as
JSON. The configuration is the same for both formats: the field names are the column names of the header.

```groovy
def config = new ObfuscationConfigs(System.getenv("OBFUSCATION_SEED"))
    .withCsvSettings(new CsvSettings().withDelimiter(";").withCharset(StandardCharsets.ISO_8859_1))
    .addFileConfig(new ObfuscationConfig("persons.csv")
        .obfuscate("firstName", ObfuscationType.FIRST_NAME)
        .obfuscate("lastName", ObfuscationType.LAST_NAME)
    )
```

| Setting | Default | Meaning |
|---|---|---|
| `withDelimiter` | `,` | One character that separates the values |
| `withCharset` | UTF-8 | Encoding for reading and writing |
| `withLineSeparator` | `\n` | Line ending of the written file, `\n` or `\r\n`. Both are accepted when reading |
| `withQuoteAllValues` | `false` | `true` puts every value in quotes. Otherwise only values that need it are quoted |
| `withByteOrderMark` | `false` | `true` writes a byte order mark. It is always removed when reading |

Rules for CSV files:

- The first line is the header. Column names must be unique and not empty.
- Every value is text. A zip code `04020` keeps its leading zero, and a replacement is text as well.
  A `FIXED` replacement must therefore be text, unless `withAssertTypeFits(false)` is set.
- A condition (`setApplyIf`) must compare with text: `data.contactType == '1'`, not `data.contactType == 1`.
  A comparison with a number matches no row, and the obfuscation fails.
- An empty cell has no value. It is not replaced and is written as an empty cell, with or without quotes in
  the input. A cell that contains only spaces is a value and is replaced.
- The obfuscation fails if a file is not valid in the configured charset. This is only detected for charsets
  that have invalid byte sequences, such as UTF-8. A UTF-8 file that is read as ISO-8859-1 is not detected,
  and its special characters are written damaged.
- The obfuscation fails if a configured field is not a column of the file. A wrong field name would
  otherwise leave the original values in the output.
- The obfuscation fails if a row has more or fewer values than the header has columns. The message names
  the row.
- Blank lines are skipped. In a file with one column, a blank line is a row with an empty cell.
- The columns keep their order. Columns that are not configured keep their values.

## Countries

`TEL_NUMBER`, `CITY_NAME`, `ZIP_CODE`, `STREET_NAME` and `COUNTRY_CODE` use the data of a country: calling
code, city list, zip code format, street words and ISO code. Without a restriction, all 27 EU member states and
Switzerland are used.

One country is derived per row. All country specific fields of the row use that country, so a row gets for
example a Swedish city, a Swedish zip code format, a Swedish street word and the calling code +46.

```groovy
def config = new ObfuscationConfigs(System.getenv("OBFUSCATION_SEED"))
    .withCountries(Country.CH)
    .addFileConfig(new ObfuscationConfig("addresses.json")
        .obfuscate("city", ObfuscationType.CITY_NAME)
        .obfuscate("zip", ObfuscationType.ZIP_CODE)
        .obfuscate("phone", ObfuscationType.TEL_NUMBER)
        .obfuscate(new FieldMapping("phoneAbroad", ObfuscationType.TEL_NUMBER)
            .withCountries(Country.DE, Country.AT, Country.FR, Country.IT))
    )
```

`ObfuscationConfigs.withCountries` sets the countries for all fields. `FieldMapping.withCountries` replaces them
for one field. A field with its own countries uses the row's choice within its own list.

The country of a row is derived from a hash of the original values of all its country specific fields. To derive
it from one field only, set `countryFrom` on the file configuration:

```groovy
new ObfuscationConfig("addresses.json")
    .countryFrom("city")
    .obfuscate("city", ObfuscationType.CITY_NAME)
    .obfuscate("zip", ObfuscationType.ZIP_CODE)
```

All rows with the same original city then get the same country and the same synthetic city, in every file
that uses `countryFrom` with a field of the same content. Rows without a value in that field use the default.

## Obfuscation types

| Type | Replacement |
|---|---|
| `FIRST_NAME`, `LAST_NAME` | Entry from a built-in list |
| `CITY_NAME` | City of one of the configured countries |
| `USERNAME` | Always 20 characters, starts with a letter. Not limited to the length of the original values |
| `EMAIL` | `firstname.lastname@adjective.domain.tld`, uses the synthetic names of the same row if available |
| `COMPANY_NAME` | Name, adjective and legal form |
| `COMPANY_NAME_SHORT` | Up to four initials of the synthetic company name of the same row, as that name is written to the file. A name of at most 10 characters is taken as it is, a longer name of one or two words is cut to 10 characters |
| `STREET_NAME` | Name with a street word of the country, for example `Rue Anna Weber` or `Anna Weber Gasse` |
| `COUNTRY_CODE` | ISO 3166 alpha-2 code of the country of the row, for example `CH` |
| `STREET_NO` | Up to 3 digits |
| `ZIP_CODE` | Zip code in the format of the country, for example `1234`, `12-345` or `1234 AB`. A numeric original stays numeric |
| `TEL_NUMBER` | `+`, the calling code of the country and digits, at most 15 digits |
| `REGEX_REPLACE` | Replaces the parts of a text that match a regular expression and keeps the rest, see Parts of a text |
| `NUMBER` | Another number with the digit count, decimals and sign of the original, or a number in the bracket of the original, see Numbers and patterns |
| `PATTERN` | Text in a configured format, for example `KD-######`, see Numbers and patterns |
| `FIXED` | Constant or the result of a closure |
| `NONE` | Value unchanged |

## Numbers and patterns

`NUMBER` replaces an amount, a quantity or another number:

```groovy
new ObfuscationConfig("staff.json")
    .obfuscate(new FieldMapping("bonus", ObfuscationType.NUMBER))
    .obfuscate(new FieldMapping("salary", ObfuscationType.NUMBER).within(0, 30000, 60000, 100000))
```

- Without `within`, the replacement has the digit count of the original: `1200` becomes another number with
  four digits. The rough size of the original stays visible.
- `within` takes bounds in ascending order. Two bounds are one range, more bounds are several brackets. The
  replacement lies in the bracket of the original: a salary of `43500` becomes a value from `30000` to `59999`.
  Counts per bracket stay the same, and the bracket of the original stays visible.
- A lower bound belongs to its bracket and an upper bound to the next one. The highest bound belongs to the
  last bracket.
- The obfuscation fails for a value below the lowest or above the highest bound, and for a value that is not
  a number. The message names the field, not the value.
- The decimals are kept: `43500.50` gets a replacement with two decimals. In a JSON file a number stays a
  number, in a CSV file the replacement is written as digits.

`PATTERN` replaces a code:

```groovy
.obfuscate(new FieldMapping("customerNo", ObfuscationType.PATTERN).withPattern("KD-######"))
```

- `#` becomes a digit and `?` an upper case letter. Every other character is written as it is.
- The replacement is not limited to the length of the original values.
- For a field that contains numbers in a JSON file, the pattern must consist of `#` only.

Both types give the same replacement for the same original and seed, in every file.

## Parts of a text

`REGEX_REPLACE` replaces numbers or codes inside a longer text, for example in a remark column:

```groovy
.obfuscate(new FieldMapping("remark", ObfuscationType.REGEX_REPLACE).withRegex("\\d{4,}"))
```

`Invoice for ACME, ref 4711` becomes for example `Invoice for ACME, ref 8302`.

- Every match in a value is replaced. If the expression has groups, only the text of the groups is replaced:
  `ref (\d+) of customer (\d+)` replaces the two numbers and keeps the words.
- A digit is replaced by a digit, a letter from a to z by a letter of the same case. Every other character
  stays, so the length and the format are kept.
- The replacement is derived from the replaced text and the seed. The same number gets the same replacement in
  every value and every file. It is not the replacement that `NUMBER` or `PATTERN` give for the same original.
- A value without a match stays as it is. The obfuscation fails if the expression matches no value of a file
  that has rows; `mayMatchNoRow()` on the field mapping allows that.
- The type is for text. A field with numbers in a JSON file is rejected, use `NUMBER` for it.

A group can get its own type by its number. It is then replaced like a field of that type:

```groovy
.obfuscate(new FieldMapping("remark", ObfuscationType.REGEX_REPLACE)
    .withRegex("customer (\\S+), contact (\\w+) (\\w+), salary (\\d+)")
    .group(1, new FieldMapping("customerNo", ObfuscationType.PATTERN).withPattern("KD-######"))
    .group(2, ObfuscationType.FIRST_NAME)
    .group(3, new FieldMapping("lastName", ObfuscationType.LAST_NAME))
    .group(4, new FieldMapping("salary", ObfuscationType.NUMBER).within(0, 30000, 60000, 100000)))
```

- `group(number, type)` is the short form. `group(number, fieldMapping)` takes a field mapping with all its
  settings (`within`, `withPattern`, `withCountries`, `contentGroup`).
- A field mapping with the field name or content group of a column, and the same settings, gives the group
  the replacement of that column: the last name in the remark is replaced by the same name as in the
  `lastName` column. The maximum length is then also shared with the column.
- A group without a type is replaced character by character. A group of type `NONE` stays as it is.
- A group with a type must not overlap another group. Write the surrounding group without capturing, as
  `(?:...)`.
- A group has no row. `EMAIL` in a group does not use the names of the row, so it can differ from an
  `EMAIL` column that is built from the name columns. A `FIXED` closure in a group gets an empty row.
- An expression finds what has a fixed form. It does not find names in free text.

## License

Apache License 2.0, see [LICENSE](LICENSE).
