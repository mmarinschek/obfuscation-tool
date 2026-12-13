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
  width of the system it is imported into. `USERNAME` and `REGEX_REPLACE` are exceptions, see Obfuscation types.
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
- Fields that are not configured keep their values. A JSON file is written with new formatting, and a decimal
  number can get another notation (`1.10` becomes `1.1`).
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

The library is built from the release tags by [JitPack](https://jitpack.io/#mmarinschek/obfuscation-tool).
Add the repository and the dependency to the `pom.xml`:

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependency>
    <groupId>com.github.mmarinschek</groupId>
    <artifactId>obfuscation-tool</artifactId>
    <version>v0.1.0</version>
</dependency>
```

Gradle:

```groovy
repositories {
    maven { url 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.mmarinschek:obfuscation-tool:v0.1.0'
}
```

Requires Java 11 or later.

## Build

```
mvn clean verify
```

Requires Java 11 or later and Maven. The build runs on GitHub for Java 11, 17 and 21.

## Usage

The configuration is a Groovy script that returns an `ObfuscationConfigs` object:

```groovy
import at.irian.obfuscation.api.*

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
| `COMPANY_NAME_SHORT` | Initials of the synthetic company name of the same row |
| `STREET_NAME` | Name with a street word of the country, for example `Rue Anna Weber` or `Anna Weber Gasse` |
| `COUNTRY_CODE` | ISO 3166 alpha-2 code of the country of the row, for example `CH` |
| `STREET_NO` | Up to 3 digits |
| `ZIP_CODE` | Zip code in the format of the country, for example `1234`, `12-345` or `1234 AB`. A numeric original stays numeric |
| `TEL_NUMBER` | `+`, the calling code of the country and digits, at most 15 digits |
| `REGEX_REPLACE` | Hash of the part that matches a regular expression. The value itself must have the form `regex::value`, so the type is of little use in a configuration. A value without a match stays unchanged |
| `FIXED` | Constant or the result of a closure |
| `NONE` | Value unchanged |

## License

Apache License 2.0, see [LICENSE](LICENSE).
