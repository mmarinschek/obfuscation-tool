import io.github.mmarinschek.obfuscation.api.Country
import io.github.mmarinschek.obfuscation.api.CsvSettings
import io.github.mmarinschek.obfuscation.api.FieldMapping
import io.github.mmarinschek.obfuscation.api.ObfuParam
import io.github.mmarinschek.obfuscation.api.ObfuscationConfigs
import io.github.mmarinschek.obfuscation.api.ObfuscationConfig
import io.github.mmarinschek.obfuscation.api.ObfuscationType

def config = new ObfuscationConfigs("csvSeed")
    .withCsvSettings(new CsvSettings().withDelimiter(";"))
    .withCountries(Country.CH)
    .addFileConfig(new ObfuscationConfig("customers.csv")
                       .obfuscate("companyName", ObfuscationType.COMPANY_NAME)
                       .obfuscate("contactLastName", ObfuscationType.LAST_NAME)
                       .preprocess({ data, obfuscationContext -> obfuscationContext.register("Tier", data.id, data.tier) })
    )
    .addFileConfig(new ObfuscationConfig("orders.csv")
                       .obfuscate("contactLastName", ObfuscationType.LAST_NAME)
                       .obfuscate(new FieldMapping("customerTier", ObfuscationType.FIXED)
                                      .withParam(ObfuParam.fixedReplacement,
                                                 { data, obfuscationContext -> obfuscationContext.getRegisteredValue("Tier", data.customerId) }))
    )
    .addFileConfig(new ObfuscationConfig("contacts.csv")
                       .obfuscate(new FieldMapping("value", ObfuscationType.TEL_NUMBER)
                                      .setApplyIf({ data -> data.contactType in ['TEL', 'FAX'] }))
                       .obfuscate(new FieldMapping("value", ObfuscationType.EMAIL)
                                      .setApplyIf({ data -> data.contactType == 'EMAIL' }))
                       .obfuscate(new FieldMapping("value", ObfuscationType.NONE)
                                      .setApplyIf({ data -> data.contactType == 'WEB' }))
    )

config
