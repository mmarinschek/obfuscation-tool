package io.github.mmarinschek.obfuscation.api;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;

import static io.github.mmarinschek.obfuscation.api.Country.StreetWordPosition.AFTER_NAME;
import static io.github.mmarinschek.obfuscation.api.Country.StreetWordPosition.BEFORE_NAME;
import static io.github.mmarinschek.obfuscation.api.SyntheticNames.parse;

/**
 * The EU member states and Switzerland. In a zip pattern, '#' is a digit and '?' is an uppercase letter.
 */
public enum Country {

    AT("43", "####", AFTER_NAME, SyntheticNames.AUSTRIAN_CITY_NAMES, SyntheticNames.GERMAN_STREET_WORDS),

    BE("32", "####", BEFORE_NAME,
        parse("Bruxelles, Antwerpen, Gent, Charleroi, Liège, Brugge, Namur, Leuven, Mons, Mechelen, Aalst, Hasselt"),
        parse("Rue, Avenue, Boulevard, Place, Chaussée")),

    BG("359", "####", BEFORE_NAME,
        parse("Sofia, Plovdiv, Varna, Burgas, Ruse, Stara Zagora, Pleven, Sliven, Dobrich, Shumen, Pernik, Haskovo"),
        parse("ulitsa, bulevard, ploshtad")),

    HR("385", "#####", BEFORE_NAME,
        parse("Zagreb, Split, Rijeka, Osijek, Zadar, Pula, Slavonski Brod, Karlovac, Varaždin, Šibenik, Dubrovnik, Sisak"),
        parse("Ulica, Trg, Put, Cesta")),

    CY("357", "####", BEFORE_NAME,
        parse("Nicosia, Limassol, Larnaca, Paphos, Strovolos, Lakatamia, Paralimni, Aglandjia, Aradippou, Engomi, Latsia, Kato Polemidia"),
        parse("Odos, Leoforos")),

    CZ("420", "### ##", BEFORE_NAME,
        parse("Praha, Brno, Ostrava, Plzeň, Liberec, Olomouc, České Budějovice, Hradec Králové, Ústí nad Labem, Pardubice, Zlín, Havířov"),
        parse("ulice, náměstí, třída, nábřeží")),

    DK("45", "####", AFTER_NAME,
        parse("København, Aarhus, Odense, Aalborg, Esbjerg, Randers, Kolding, Horsens, Vejle, Roskilde, Herning, Silkeborg"),
        parse("Gade, Vej, Allé, Plads, Stræde")),

    EE("372", "#####", AFTER_NAME,
        parse("Tallinn, Tartu, Narva, Pärnu, Kohtla-Järve, Viljandi, Rakvere, Maardu, Kuressaare, Sillamäe, Võru, Valga"),
        parse("tänav, tee, puiestee, maantee, väljak")),

    FI("358", "#####", AFTER_NAME,
        parse("Helsinki, Espoo, Tampere, Vantaa, Oulu, Turku, Jyväskylä, Lahti, Kuopio, Pori, Joensuu, Lappeenranta"),
        parse("katu, tie, kuja, polku, kaari")),

    FR("33", "#####", BEFORE_NAME,
        parse("Paris, Marseille, Lyon, Toulouse, Nice, Nantes, Strasbourg, Montpellier, Bordeaux, Lille, Rennes, Reims"),
        parse("Rue, Avenue, Boulevard, Place, Allée, Chemin, Impasse, Quai")),

    DE("49", "#####", AFTER_NAME,
        parse("Berlin, Hamburg, München, Köln, Frankfurt am Main, Stuttgart, Düsseldorf, Leipzig, Dortmund, Essen, Bremen, Dresden, Hannover, Nürnberg"),
        SyntheticNames.GERMAN_STREET_WORDS),

    GR("30", "### ##", BEFORE_NAME,
        parse("Athens, Thessaloniki, Patras, Heraklion, Larissa, Volos, Ioannina, Chania, Chalkida, Kavala, Kalamata, Rhodes"),
        parse("Odos, Leoforos, Plateia")),

    HU("36", "####", AFTER_NAME,
        parse("Budapest, Debrecen, Szeged, Miskolc, Pécs, Győr, Nyíregyháza, Kecskemét, Székesfehérvár, Szombathely, Szolnok, Eger"),
        parse("utca, út, tér, körút, köz, sor")),

    IE("353", "?## ?#?#", AFTER_NAME,
        parse("Dublin, Cork, Limerick, Galway, Waterford, Drogheda, Dundalk, Swords, Bray, Navan, Kilkenny, Ennis"),
        SyntheticNames.ENGLISH_STREET_WORDS),

    IT("39", "#####", BEFORE_NAME,
        parse("Roma, Milano, Napoli, Torino, Palermo, Genova, Bologna, Firenze, Bari, Catania, Venezia, Verona"),
        parse("Via, Viale, Piazza, Corso, Vicolo, Largo")),

    LV("371", "LV-####", AFTER_NAME,
        parse("Rīga, Daugavpils, Liepāja, Jelgava, Jūrmala, Ventspils, Rēzekne, Valmiera, Jēkabpils, Ogre, Tukums, Cēsis"),
        parse("iela, bulvāris, prospekts, laukums")),

    LT("370", "LT-#####", AFTER_NAME,
        parse("Vilnius, Kaunas, Klaipėda, Šiauliai, Panevėžys, Alytus, Marijampolė, Mažeikiai, Jonava, Utena, Kėdainiai, Telšiai"),
        parse("gatvė, prospektas, alėja, aikštė")),

    LU("352", "####", BEFORE_NAME,
        parse("Luxembourg, Esch-sur-Alzette, Differdange, Dudelange, Ettelbruck, Diekirch, Wiltz, Echternach, Remich, Grevenmacher, Vianden, Mersch"),
        parse("Rue, Avenue, Boulevard, Place, Route")),

    MT("356", "??? ####", BEFORE_NAME,
        parse("Valletta, Birkirkara, Mosta, Qormi, Żabbar, Sliema, Naxxar, Żejtun, Rabat, Marsaskala, Mellieħa, Victoria"),
        parse("Triq, Misraħ, Vjal, Pjazza")),

    NL("31", "#### ??", AFTER_NAME,
        parse("Amsterdam, Rotterdam, Den Haag, Utrecht, Eindhoven, Groningen, Tilburg, Almere, Breda, Nijmegen, Arnhem, Haarlem"),
        parse("straat, laan, weg, plein, gracht, kade, singel")),

    PL("48", "##-###", BEFORE_NAME,
        parse("Warszawa, Kraków, Łódź, Wrocław, Poznań, Gdańsk, Szczecin, Bydgoszcz, Lublin, Białystok, Katowice, Gdynia"),
        parse("ulica, aleja, plac, osiedle")),

    PT("351", "####-###", BEFORE_NAME,
        parse("Lisboa, Porto, Vila Nova de Gaia, Amadora, Braga, Coimbra, Funchal, Setúbal, Aveiro, Évora, Faro, Guimarães"),
        parse("Rua, Avenida, Travessa, Praça, Largo, Alameda")),

    RO("40", "######", BEFORE_NAME,
        parse("București, Cluj-Napoca, Timișoara, Iași, Constanța, Craiova, Brașov, Galați, Ploiești, Oradea, Sibiu, Arad"),
        parse("Strada, Bulevardul, Calea, Aleea, Piața, Șoseaua")),

    SK("421", "### ##", BEFORE_NAME,
        parse("Bratislava, Košice, Prešov, Žilina, Nitra, Banská Bystrica, Trnava, Trenčín, Martin, Poprad, Prievidza, Zvolen"),
        parse("ulica, námestie, trieda, nábrežie")),

    SI("386", "####", AFTER_NAME,
        parse("Ljubljana, Maribor, Celje, Kranj, Koper, Velenje, Novo Mesto, Ptuj, Nova Gorica, Murska Sobota, Kamnik, Jesenice"),
        parse("ulica, cesta, trg, pot")),

    ES("34", "#####", BEFORE_NAME,
        parse("Madrid, Barcelona, Valencia, Sevilla, Zaragoza, Málaga, Murcia, Palma, Bilbao, Alicante, Córdoba, Valladolid"),
        parse("Calle, Avenida, Plaza, Paseo, Camino, Ronda, Travesía")),

    SE("46", "### ##", AFTER_NAME,
        parse("Stockholm, Göteborg, Malmö, Uppsala, Västerås, Örebro, Linköping, Helsingborg, Jönköping, Norrköping, Lund, Umeå"),
        parse("gatan, vägen, gränd, stigen, torget, allén")),

    CH("41", "####", AFTER_NAME,
        parse("Zürich, Genève, Basel, Lausanne, Bern, Winterthur, Luzern, St. Gallen, Lugano, Biel, Thun, Bellinzona, Köniz, "
            + "La Chaux-de-Fonds, Fribourg, Schaffhausen, Chur, Vernier, Uster, Sion, Neuchâtel, Lancy, Zug, Yverdon-les-Bains, "
            + "Emmen, Dübendorf, Kriens, Rapperswil-Jona, Dietikon, Montreux, Frauenfeld, Wetzikon, Baar, Wil, Meyrin, Bulle, "
            + "Kreuzlingen, Wädenswil, Carouge, Riehen, Aarau, Baden, Renens, Allschwil, Horgen, Nyon, Vevey, Olten, Locarno, "
            + "Solothurn, Davos, Interlaken, Herisau, Liestal, Schwyz, Altdorf, Sarnen, Stans, Glarus, Appenzell, Delémont"),
        SyntheticNames.GERMAN_STREET_WORDS);

    public enum StreetWordPosition {
        BEFORE_NAME, AFTER_NAME
    }

    public static final List<Country> ALL = List.of(values());

    private final String callingCode;
    private final String zipPattern;
    private final StreetWordPosition streetWordPosition;
    private final List<String> cities;
    private final List<String> streetWords;

    Country(String callingCode, String zipPattern, StreetWordPosition streetWordPosition,
            List<String> cities, List<String> streetWords) {
        this.callingCode = callingCode;
        this.zipPattern = zipPattern;
        this.streetWordPosition = streetWordPosition;
        this.cities = cities;
        this.streetWords = streetWords;
    }

    /**
     * The result is in declaration order, so the order of the arguments does not change the obfuscation result.
     */
    public static List<Country> listOf(Country... countries) {
        if (countries.length == 0) {
            throw new IllegalArgumentException("at least one country is required");
        }
        return List.copyOf(new ArrayList<>(EnumSet.copyOf(Arrays.asList(countries))));
    }

    public String getCallingCode() {
        return callingCode;
    }

    public String getZipPattern() {
        return zipPattern;
    }

    public StreetWordPosition getStreetWordPosition() {
        return streetWordPosition;
    }

    public List<String> getCities() {
        return cities;
    }

    public List<String> getStreetWords() {
        return streetWords;
    }
}
