import io.github.mmarinschek.obfuscation.api.FieldMapping
import io.github.mmarinschek.obfuscation.api.ObfuParam
import io.github.mmarinschek.obfuscation.api.ObfuscationConfigs
import io.github.mmarinschek.obfuscation.api.ObfuscationConfig
import io.github.mmarinschek.obfuscation.api.ObfuscationType

def config = new ObfuscationConfigs("myFunnySeed")
    .addFileConfig(new ObfuscationConfig("inputFile1.json")
                       .obfuscate("lastName", ObfuscationType.LAST_NAME)
                       .obfuscate("firstName", ObfuscationType.FIRST_NAME)
                       .obfuscate("username", ObfuscationType.USERNAME)
                       .obfuscate("email", ObfuscationType.EMAIL)
                       .obfuscate("companyName", ObfuscationType.COMPANY_NAME)
                       .obfuscate( new FieldMapping("discount", ObfuscationType.FIXED)
                                       .withParam(ObfuParam.fixedReplacement, (data, obfuscationContext) -> {obfuscationContext.getRegisteredValue('Discount', data.id)})
                                       .setApplyIf({ data -> data.lastName in ["Doe", "Nothing"]}))
                       .obfuscate( new FieldMapping("discount", ObfuscationType.NONE)
                                       .setApplyIf({ data -> !(data.lastName in ["Doe", "Nothing"])}))
                       .preprocess(this.&registerCompanyNames)
                       .preprocess(this.&registerDiscounts)
    )
    .addFileConfig(new ObfuscationConfig("inputFile2.json")
                       .obfuscate("firstName", ObfuscationType.FIRST_NAME)
                       .obfuscate("lastName", ObfuscationType.LAST_NAME)
                       .obfuscate("email", ObfuscationType.EMAIL)
                       .obfuscate("companyName", ObfuscationType.COMPANY_NAME)
                       .obfuscate("username", ObfuscationType.USERNAME)
    )
    .addFileConfig(new ObfuscationConfig("inputFile3.json")
                       .obfuscate( new FieldMapping("value", ObfuscationType.TEL_NUMBER)
                                       .setApplyIf({data-> data.contactType in ['TEL', 'FAX']})
                       )
                       .obfuscate( new FieldMapping("value", ObfuscationType.EMAIL)
                                       .setApplyIf({data-> data.contactType in ['EMAIL']})
                       )
    )

static def registerCompanyNames(data, obfuscationContext) {
    if(obfuscationContext.isRegistered("IdToCompanyName", data.id)) {
        throw new IllegalStateException("We would not have expected this to be registered already.")
    }
    obfuscationContext.register("IdToCompanyName", data.id, data.companyName)
}

static def registerDiscounts(data, obfuscationContext) {
    obfuscationContext.register("Discount", data.id, data.id*1000)
}

config