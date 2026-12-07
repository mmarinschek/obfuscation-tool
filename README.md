# obfuscation-tool

A Java library that replaces personal and business data in JSON exports with synthetic values.
The same input value and seed always produce the same output value, in every file and in every run.

## What it does

- Reads a set of JSON files. Each file is an array of flat objects (for example one file per database table).
- Replaces configured fields with synthetic values: first names, last names, usernames, emails, company names,
  street names, cities, zip codes, phone numbers.
- Derives every replacement from an HMAC-SHA256 of the original value and a seed. A person who appears in three
  files gets the same synthetic name in all three, so references between files stay intact.
- Limits each replacement to the longest original value of that field, so the result still fits the column
  width of the system it is imported into.
- Applies a mapping only to rows that match a condition (`setApplyIf`), for example when one `value` column
  contains phone numbers in some rows and emails in others.
- Lets preprocessors collect values from one file and use them as replacements in another file
  (`register` / `getRegisteredValue`).
- Fails when two different original values produce the same replacement in a field that is marked as unique
  (default for emails).
- Works on files (`obfuscateFiles`) or on data in memory (`obfuscateInMemory`).

## Limits

- This is pseudonymization, not anonymization. Whoever has the seed can test whether a known value maps to a
  given replacement. Treat the seed like the original data.
- Fields that are not configured are copied unchanged.
- Only top-level fields of each object are handled. Nested objects are copied unchanged.
- All files are loaded into memory.
- The name lists are German and English.

## Build

```
mvn clean test
```

Requires Java 11 or later and Maven.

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

Files are processed in the order in which they are configured. A file that is listed without mappings is
copied unchanged.

A complete example with preprocessors and conditional replacements is in
`src/test/resources/testObfuscationConfigs.groovy`.

## Obfuscation types

| Type | Replacement |
|---|---|
| `FIRST_NAME`, `LAST_NAME`, `CITY_NAME` | Entry from a built-in list |
| `USERNAME` | 20 characters, starts with a letter |
| `EMAIL` | `firstname.lastname@adjective.domain.tld`, uses the synthetic names of the same row if available |
| `COMPANY_NAME` | Name, adjective and legal form |
| `COMPANY_NAME_SHORT` | Initials of the synthetic company name of the same row |
| `STREET_NAME`, `STREET_NO`, `ZIP_CODE` | Synthetic street, digits |
| `TEL_NUMBER` | `+` followed by digits |
| `REGEX_REPLACE` | Hash of the part that matches a regular expression |
| `FIXED` | Constant or the result of a closure |
| `NONE` | Value unchanged |

## License

Apache License 2.0, see [LICENSE](LICENSE).
