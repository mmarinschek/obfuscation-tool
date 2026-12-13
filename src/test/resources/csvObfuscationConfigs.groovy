import at.irian.obfuscation.api.Country
import at.irian.obfuscation.api.CsvSettings
import at.irian.obfuscation.api.FieldMapping
import at.irian.obfuscation.api.ObfuParam
import at.irian.obfuscation.api.ObfuscationConfigs
import at.irian.obfuscation.api.ObfuscationConfig
import at.irian.obfuscation.api.ObfuscationType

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
