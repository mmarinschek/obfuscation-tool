package io.github.mmarinschek.obfuscation.api;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class SyntheticNames {

    // Text block holding names, easier to edit and add new names
    private static final String FIRST_NAMES_TEXT = "Hans, Anna, Johann, Maria, Friedrich, Greta, Lukas, Klara, Felix, Lea,\n" +
"        Stefan, Matthias, Sophia, Sebastian, Miriam, Maximilian, Claudia, Jakob, Theresa,\n" +
"        Tobias, Franz, Emilia, Karl, Heidi, Andreas, Ingrid, Simon, Lena, Benjamin,\n" +
"        Ursula, Bruno, Anja, Thomas, Julia, Michael, Monika, Peter, Katharina, Ludwig,\n" +
"        Elisabeth, Markus, Renate, Georg, Erika, Paul, Erwin, Sabrina, Otto, Silvia,\n" +
"        Dominik, Nina, Niklas, Uwe, Moritz, Beate, Jonas, Clara, Franziska, Bernd,\n" +
"        Benedikt, Jasmin, Jan, Kurt, Stefanie, Martin, Angelika, Klaus, Eva, Wolfgang,\n" +
"        Hannes, Christoph, Gisela, Florian, Helmut, Heinz, Konrad, Gregor, Ruth, Irmgard,\n" +
"        Leon, Oliver, Lucas, Emily, Mia, Charlotte, Gabriel, Daniel, Ethan, Samuel,\n" +
"        Isabella, David, Sofia, Joseph, Emma, Ryan, Mason, Grace, Amelia, Liam, Jack,\n" +
"        Olivia, Harry, Oscar, Jacob, Arthur, George, Lucy, James, Ava, Noah, Chloe, Ruby,\n" +
"        Ellie, Hugo, Lara, Freya, Matthew, Ella, William, Alfie, Theo, Leo, Louise, Erik,\n" +
"        Pia, Carla, Luisa, Tim, Sven, Sophie, Valentin, Nicole, Roland, Tina, Johanna,\n" +
"        Silke, Dirk, Ulrike, Nora, Svenja, Frank, Kathrin, Torsten, Christian, Elke,\n" +
"        Marcel, Petra, Annett, Britta, Steffi, Hanna, Dieter, Anton, Marcus, Adrian,\n" +
"        Sarah, Laura, Dennis, Lars, Diana, Axel, Ingo, Gabi, Tom, Anna-Lena, Cornelia,\n" +
"        Silvio, Kevin, Marie, Emil, Ralf, Patricia, Finn, Helga, Malte, Conny, Lutz,\n" +
"        Alina, Ben, Heike, Luise, Kai, Sascha, Jürgen, Manuela, Annika, Mike, Lisa,\n" +
"        Leonie, Fabian, Nils, Timo, Johannes, Tamara, Marco, Patrick, Rebecca, Richard,\n" +
"        Katja, Jörg, Karin, Benno, Max, Philipp, Bastian, Anne, Henry, Alena, Thea,\n" +
"        Conrad, Sina, Viola, Magdalena, Cornelius, Ronny, Doreen, Carsten, Isabell, Nico,\n" +
"        Valerie, Marina, Eliane, Udo, Irene, Andre, Rudolf, Ina, Bianca, Ulrich, Sonja,\n" +
"        Michaela, Luis, Elena, Tanja, Horst, Janine, Werner, Karsten, Birgit, Margarete,\n" +
"        Marita, Rico, Reiner, Henning, Volker, Viktor, Roman, Manuel, Waltraud, Reinhold,\n" +
"        Hubert, Norbert, Luca, Aaron, Elias, Jule, Leonard, Frederik, Levi, Hannah,\n" +
"        Mathilda, Lina, Leni, Lasse, Mattis, Konstantin, Bente, Hedda, Grethe, Leander,\n" +
"        Eike, Carlo, Vera, Veit, Lilith, Verena, Lotta, Thilo, Gustav, Oskar, Ruben,\n" +
"        Louis, Tamino, Julius, Nele, Zoe, Melina, Evelin, Isabel, Erna, Runa, Falk,\n" +
"        Maike, Lennard, Tilda, Raimund, Viktoria, Maxim, Ewald, Lydia, Caroline, Amelie,\n" +
"        Klaas, Till, Korbinian, Loreen, Alessa, Yara, Noel, Marvin, Julian, Malina,\n" +
"        Alexander, Mika, Matteo, Nick, Mila, Alessia, Stella, Nathan, Raphael, Jasper,\n" +
"        Finnja, Fiete, Isak, Jannis, Elin, Mathis, Tillmann, Len, Lian, Luke, Tabea,\n" +
"        Mieke, Paula, Henrik, Nela, Ylva, Frieda, Finnian, Anneke, Mats, Justus, Paulina,\n" +
"        Silas, Titus, Janosch, Ferdinand, Hilde, Emilie, Tessa, Carlotta, Inga, Leopold,\n" +
"        Theodor, Fritz, Eleonora, Jette, Luzia, Enno, Florentin, Thorin, Ronja,\n" +
"        Antonella, Cedric, Damian, Elvira, Fynn, Helena, Ilias, Karim, Larissa, Nathalie,\n" +
"        Quentin, Rafael, Tristan, Victor, Wilhelmina, Xaver, Yasmin, Zeno, Beatrix,\n" +
"        Casper, Dagmar, Emiliano, Georgina, Hildegard, Isaak, Joana, Karlotta, Leonhard,\n" +
"        Ottilie, Pius, Simone, Valentina, Wilhelm, Xavier, Yvonne, Zoey, Brigitte,\n" +
"        Denise, Felicia, Kira, Lorenz, Nikita, Reinhard, Ute, Zane, Albin, Dustin,\n" +
"        Gertrude, Hans, Ilona, Joel, Magnus, Rolf, Zachary, Alexandra, Emile, Helen,\n" +
"        Immanuel, Noemi, Stephan, Timon, Uli, Violetta, Willi, Xander, Yannik, Armin,\n" +
"        Birte, Dana, Gunnar, Ines, Kerstin, Robert, Veronika, Waldo, Xenia, Zoran, Arian,\n" +
"        Christa, Eveline, Hermann, Irma, Nikolas, Quirin, Rainer, Wiebke, Ximena, Yves,\n" +
"        Amos, Christine, Edith, Heinrich, Lilli, Pascal, Thorsten, Vincent, Yana, Anke,\n" +
"        Friederike, Ida, Kilian";

    private static final String LAST_NAMES_TEXT = "Müller, Schmidt, Schneider, Fischer, Weber, Meyer, Wagner, Becker, Schulz,\n" +
"        Hoffmann, Koch, Bauer, Richter, Klein, Wolf, Schröder, Neumann, Schwarz,\n" +
"        Zimmermann, Braun, Krüger, Hofmann, Hartmann, Lange, Schmitt, Werner, Schmitz,\n" +
"        Krause, Meier, Lehmann, Schmid, Schütz, Lang, Böhm, Simon, Kaiser, Keller,\n" +
"        Walter, Peters, Scholz, Friedrich, Jung, Mayer, Arnold, Berger, Winkler, Lorenz,\n" +
"        Baumann, Beck, Kuhn, Pfeiffer, Voigt, Franke, Albrecht, Gärtner, Schuster,\n" +
"        Seidel, Reinhardt, Götz, Engel, Ziegler, Fuchs, Brunner, Schramm, Eberhardt,\n" +
"        Hess, Auer, Kaufmann, Herzog, Kern, Wimmer, Gruber, Hofer, Maurer, Bader, Ernst,\n" +
"        Kurz, Vogel, Steiner, Schaller, Brandt, Haas, Hahn, Seitz, Dreyer, Kraus, Frey,\n" +
"        Anderson, Brown, White, Scott, Taylor, Evans, Bennett, Carter, Murphy, O'Connor,\n" +
"        Smith, Jones, Williams, Martin, Davies, Clark, Rodriguez, Robinson, Wilson,\n" +
"        Thomas, Lewis, Walker, Young, Moore, Baker, Parker, Adams, Brooks, King, Gray,\n" +
"        Graham, Mitchell, Collins, Kelly, Watson, Murray, Reed, Howard, Ward, Barnes,\n" +
"        Ackermann, Ahrens, Altmann, Bachmann, Bauermeister, Baumgartner, Benz, Blume,\n" +
"        Böhler, Bollmann, Born, Brandl, Brauer, Brehm, Breuer, Buchholz, Bücker,\n" +
"        Burkhardt, Busch, Döring, Dorn, Drechsler, Eder, Ehlers, Eisenhauer, Engels,\n" +
"        Erhardt, Falk, Fechner, Fehr, Felber, Fenner, Förster, Franck, Freese, Freund,\n" +
"        Friedrichs, Fromm, Gebhardt, Gerhardt, Giese, Glockner, Goldstein, Gottschalk,\n" +
"        Greiner, Gröning, Gross, Großmann, Günther, Gutmann, Haase, Habermann, Halter,\n" +
"        Hammer, Hansen, Harder, Hartwig, Hauser, Hecker, Heilmann, Heinrich, Heise,\n" +
"        Heller, Herbst, Herold, Herrmann, Hesse, Hessler, Heß, Hildebrand, Hill, Hilt,\n" +
"        Hirsch, Höfler, Höhne, Huber, Hübsch, Jacobi, Jahn, Jansen, Jeske, Jochum,\n" +
"        Jordan, Jost, Jürgens, Kaminski, Kapp, Karsten, Kiefer, Kirchner, Klaus, Kleber,\n" +
"        Kleinschmidt, Knauer, Kolb, König, Kraemer, Kramm, Krantz, Kremer, Kress, Krohn,\n" +
"        Kröger, Kühn, Küster, Langer, Lehner, Leicht, Leonhardt, Lichtenberg, Lieb,\n" +
"        Lindemann, Linke, Lutz, Maier, Mair, Manske, Marx, Mauer, Meißner, Michel,\n" +
"        Mielke, Mohr, Moldenhauer, Moll, Naumann, Neubert, Niemann, Nitsch, Nowak,\n" +
"        Oertel, Opitz, Ortmann, Ostermann, Otto, Pabst, Pauly, Pechtl, Peltzer, Pfaff,\n" +
"        Pfeil, Pohl, Preiß, Prüfer, Rademacher, Rath, Rehmann, Reich, Reinhold, Renner,\n" +
"        Rieger, Rinke, Röder, Röhling, Rose, Rösler, Roth, Rüdiger, Rust, Saenger,\n" +
"        Salomon, Sandmann, Sauer, Schäfer, Schaub, Scheffler, Schenk, Scherer, Schimmel,\n" +
"        Schindler, Schirmer, Schlüter, Schmied, Schön, Schreiber, Schuhmacher, Schulte,\n" +
"        Schulze, Schumacher, Schwab, Seifert, Siebert, Sommer, Sonnemann, Specht, Stark,\n" +
"        Staudinger, Steffen, Steiger, Steinhauer, Stern, Stocker, Stolz, Straub, Strauß,\n" +
"        Stroh, Süß, Teichmann, Thiele, Thoma, Tiedemann, Timm, Ulbricht, Unger, Volk,\n" +
"        Vollmer, Walther, Weigel, Weiler, Weise, Weiß, Wessel, Westermann, Wiebe,\n" +
"        Wieland, Wiesner, Will, Winter, Wirth, Witte, Wolff, Wüst, Zander, Zeller,\n" +
"        Zimmer, Zink, Zobel, Zöller, Aarons, Adkins, Alford, Atkins, Ball, Banks, Barber,\n" +
"        Barker, Barnett, Barton, Bates, Beckett, Bell, Benson, Bergeron, Bowers, Bowman,\n" +
"        Bradley, Briggs, Bryant, Buckley, Bullock, Burgess, Burke, Burnett, Burton,\n" +
"        Butler, Caldwell, Cameron, Carlson, Carney, Carpenter, Carr, Carroll, Casey,\n" +
"        Chandler, Chapman, Charles, Clayton, Clements, Coates, Cobb, Coleman, Cook,\n" +
"        Cooper, Copeland, Cramer, Crane, Cross, Cunningham, Dalton, Dawson, Dean, Dennis,\n" +
"        Dickson, Dixon, Dodson, Donovan, Doyle, Drake, Dudley, Duncan, Dunn, Dyer, Eason,\n" +
"        Easton, Eaton, Edwards, Elliott, Ellis, Erickson, Estes, Farrell, Faulkner,\n" +
"        Fields, Finley, Fisher, Ford, Foster, Fox, Franklin, Fry, Fuller, Gage, Gardner,\n" +
"        Garrett, Gibbs, Gilbert, Gill, Glenn, Gordon, Green, Greer, Griffith, Grimes,\n" +
"        Hale, Hall, Hamilton, Hammond, Hampton, Harmon, Harper, Harris, Harrison, Hart,\n" +
"        Harvey, Hawkins, Hayes, Hensley, Higgins, Hines, Hodges, Hogan, Holmes, Holt,\n" +
"        Hoover, Hopkins, Hudson, Hughes, Hunter, Ingram, Jackson, James, Jefferson,\n" +
"        Jennings, Johnson, Joseph, Kemp, Kennedy, Kimball, Kirk, Kramer, Lane, Lawson,\n" +
"        Lee, Leonard, Logan, Lowe, Lucas, Lynch, MacDonald";

    private static final String GERMAN_STREET_WORDS_TEXT = "Straße, Weg, Gasse, Allee, Platz, Ring, Steig, Steigweg, Pfad, Gang, Ufer,\n" +
"        Brücke, Chaussee, Damm, Höhe, Riegel, Zeile, Steg, Stieg, Promenade, Uferweg,\n" +
"        Bogen, Eck, Park, Terrasse, Anlage, Markt, Hof, Passage, Stiege, Kreuzung,\n" +
"        Zufahrt, Einfahrt, Ausfahrt, Fahrweg, Schneise, Tunnel, Wende, Kehre, Kurve";

    private static final String ENGLISH_STREET_WORDS_TEXT = "Street, Road, Avenue, Boulevard, Lane, Drive, Way, Terrace, Place, Court,\n" +
"        Circle, Crescent, Square, Alley, Walk, Trail, Parkway, Row, Grove, View,\n" +
"        Heights, Rise, Close, Loop, Spur, Path, Mews, Highway, Turnpike, Freeway,\n" +
"        Junction, Expressway, Bypass";

    private static final String AUSTRIAN_CITY_NAMES_TEXT = "Allentsteig, Altheim, Althofen, Amstetten, Ansfelden, Attnang-Puchheim, Bad Aussee,\n" +
"        Bad Hall, Bad Ischl, Bad Leonfelden, Bad Radkersburg, Bad St. Leonhard im Lavanttal,\n" +
"        Bad Vöslau, Baden, Bärnbach, Berndorf, Bischofshofen, Bleiburg, Bludenz, Braunau am Inn,\n" +
"        Bregenz, Bruck an der Leitha, Bruck an der Mur, Deutsch-Wagram, Deutschlandsberg,\n" +
"        Dornbirn, Drosendorf-Zissersdorf, Dürnstein, Ebenfurth, Ebreichsdorf, Eferding,\n" +
"        Eggenburg, Eisenerz, Eisenstadt, Enns, Fehring, Feldbach, Feldkirch,\n" +
"        Feldkirchen in Kärnten, Ferlach, Fischamend, Frauenkirchen, Freistadt, Friedberg,\n" +
"        Friesach, Frohnleiten, Fürstenfeld, Gallneukirchen, Gänserndorf, Geras,\n" +
"        Gerasdorf bei Wien, Gföhl, Gleisdorf, Gloggnitz, Gmünd, Gmünd in Kärnten, Gmunden,\n" +
"        Graz, Grein, Grieskirchen, Groß-Enzersdorf, Groß Gerungs, Groß-Siegharts, Güssing,\n" +
"        Haag, Hainburg an der Donau, Hainfeld, Hall in Tirol, Hallein, Hardegg, Hartberg,\n" +
"        Heidenreichstein, Hermagor-Pressegger See, Herzogenburg, Hohenems, Hollabrunn, Horn,\n" +
"        Imst, Innsbruck, Jennersdorf, Judenburg, Kapfenberg, Kindberg,\n" +
"        Kirchdorf an der Krems, Kirchschlag in der Buckligen Welt, Kitzbühel,\n" +
"        Klagenfurt am Wörthersee, Klosterneuburg, Knittelfeld, Köflach, Korneuburg,\n" +
"        Krems an der Donau, Kufstein, Laa an der Thaya, Laakirchen, Landeck, Langenlois,\n" +
"        Leibnitz, Leoben, Leonding, Lienz, Liezen, Lilienfeld, Linz, Litschau, Maissau,\n" +
"        Mank, Mannersdorf am Leithagebirge, Marchegg, Marchtrenk, Mariazell,\n" +
"        Mattersburg, Mattighofen, Mautern an der Donau, Melk, Mittersill, Mistelbach,\n" +
"        Mödling, Murau, Mureck, Mürzzuschlag, Neufeld an der Leitha, Neulengbach,\n" +
"        Neumarkt am Wallersee, Neunkirchen, Neusiedl am See, Oberndorf bei Salzburg,\n" +
"        Oberpullendorf, Oberwart, Oberwölz, Perg, Peuerbach, Pinkafeld, Pöchlarn,\n" +
"        Poysdorf, Pregarten, Pressbaum, Pulkau, Purbach am Neusiedler See,\n" +
"        Purkersdorf, Raabs an der Thaya, Radenthein, Radstadt, Rattenberg, Retz,\n" +
"        Reutte, Ried im Innkreis, Rohrbach-Berg, Rottenmann, Rust,\n" +
"        Saalfelden am Steinernen Meer, Salzburg, St. Andrä, St. Johann im Pongau,\n" +
"        St. Pölten, St. Valentin, St. Veit an der Glan, Schärding, Scheibbs,\n" +
"        Schladming, Schrattenthal, Schrems, Schwanenstadt, Schwaz, Schwechat,\n" +
"        Seekirchen am Wallersee, Spielberg, Spittal an der Drau, Stadl-Paura,\n" +
"        Stadtschlaining, Steyr, Steyregg, Stockerau, Straßburg,\n" +
"        Strasshof an der Nordbahn, Ternitz, Traiskirchen, Traismauer, Traun, Trieben,\n" +
"        Trofaiach, Tulln an der Donau, Villach, Vils, Vöcklabruck, Voitsberg,\n" +
"        Völkermarkt, Waidhofen an der Thaya, Waidhofen an der Ybbs, Weitra, Weiz,\n" +
"        Wels, Wien, Wiener Neustadt, Wieselburg, Wilhelmsburg, Wolfsberg,\n" +
"        Wolkersdorf im Weinviertel, Wörgl, Ybbs an der Donau, Zell am See, Zeltweg,\n" +
"        Zistersdorf, Zwettl-Niederösterreich";

    private static final String DOMAIN_NAMES_TEXT =
        "example, testmail, mailprovider, companymail, service, techcorp, \n" +
            "examplemail, webmail, mailhub, bizmail, cloudservice, \n" +
            "securemail, usermail, emailpro, webaccess, safemail, virtualmail, \n" +
            "fastmail, commail, mailroute, corpnet, domainhub, \n" +
            "synctech, intmail, globomail, techmail, servicenet, ultramail, \n" +
            "techworld, digitalmail, cloudnet, smartmail, freemail, domainsafe, \n" +
            "emailhub, safecloud, globalmail, elitecorp, securehub, \n" +
            "domainmail, netmail, safenet, \n" +
            "cybermail, webdomain, maildirect, internetmail, netsafe, \n" +
            "techweb, domainpro, cyberservice, \n" +
            "globaldomain, techhub, mailaccess, cloudsafe, \n" +
            "mailprotect, netservice, safeemail, webnet, \n" +
            "cloudhub, mailnetwork, mailguard, websafemail, domail, mailhouse, \n" +
            "ultrasecure, techservice, globalsafe, webconnect, \n" +
            "netsecure, mailpoint, fastaccess, secureweb, mailpro, \n" +
            "cybersafemail, cloudconnect, techguard, safehub, \n" +
            "domainsecure, websafeservice, mailnet, cloudmail, \n" +
            "fastmail, proservice, mailserver, domainconnect, netcloud, websafeguard, \n" +
            "cloudaccess, emailworld, webguard, fastweb, \n" +
            "ultradomain, mailsecure, webcloud, netsafeguard, emailnet, \n" +
            "domaintest, cloudsecure, fastguard, netsafemail, websecure, \n" +
            "domainaccess, cyberworld, techworldmail, emailconnect, secureconnect, \n" +
            "mailtest, networld, globalaccess, ultracloud, \n" +
            "fastdomain, safeaccess, mailcloud, techsecure, \n" +
            "fastservice, ultrasecuremail, \n" +
            "globalservice, cybersafe, techwebmail, \n" +
            "smartcloud, digitalnet, mailtrack, securepoint, infomail, \n" +
            "cloudsync, mailstack, datamail, trustedmail, ultranetwork, \n" +
            "trustedcloud, netsecuremail, shieldmail, ultramessage, cloudmailbox, \n" +
            "datasafehub, secureexchange, infocloud, techstream, safedomain, \n" +
            "cloudnetwork, mailprotecthub, digitalaccess, ultrashield, techforward, \n" +
            "netprotect, mailcenter, securelayer, fastconnect, technode\n";

    private static final String REC_TLD_TEXT =
        "com, uk, at, de, ch, dk, ai, net, au, nl, be, bz, ro, cn, fr, fi, it, se, es, eu, gov, tr, \n"+
            "ie, pl, pt, cz, sk, hu, hr, lt, lv, ee, bg, si, gr, cy, mt, is, no, li, sm, mc, va, \n" +
            "al, ba, rs, me, md, am, ge, ax, gl\n";

    private static final String TLD_TEXT =
        "aaa, aarp, abb, abbott, abbvie, abc, \n" +
            "able, abogado, abudhabi, ac, academy, accenture, \n" +
            "accountant, accountants, aco, actor, ad, ads, \n" +
            "adult, ae, aeg, aero, aetna, af, \n" +
            "afl, africa, ag, agakhan, agency, ai, \n" +
            "aig, airbus, airforce, airtel, akdn, al, \n" +
            "alibaba, alipay, allfinanz, allstate, ally, alsace, \n" +
            "alstom, am, amazon, americanexpress, americanfamily, amex, \n" +
            "amfam, amica, amsterdam, analytics, android, anquan, \n" +
            "anz, ao, aol, apartments, app, apple, \n" +
            "aq, aquarelle, ar, arab, aramco, archi, \n" +
            "army, arpa, art, arte, as, asda, \n" +
            "asia, associates, athleta, attorney, au, \n" +
            "auction, audi, audible, audio, auspost, author, \n" +
            "auto, autos, aw, aws, ax, axa, \n" +
            "az, azure, ba, baby, baidu, banamex, \n" +
            "band, bank, bar, barcelona, barclaycard, barclays, \n" +
            "barefoot, bargains, baseball, basketball, bauhaus, bayern, \n" +
            "bb, bbc, bbt, bbva, bcg, bcn, \n" +
            "bd, be, beats, beauty, beer, berlin, \n" +
            "best, bestbuy, bet, bf, bg, bh, \n" +
            "bharti, bi, bible, bid, bike, bing, \n" +
            "bingo, bio, biz, bj, black, blackfriday, \n" +
            "blockbuster, blog, bloomberg, blue, bm, bms, \n" +
            "bmw, bn, bnpparibas, bo, boats, boehringer, \n" +
            "bofa, bom, bond, boo, book, booking, \n" +
            "bosch, bostik, boston, bot, boutique, box, \n" +
            "br, bradesco, bridgestone, broadway, broker, brother, \n" +
            "brussels, bs, bt, build, builders, business, \n" +
            "buy, buzz, bv, bw, by, bz, \n" +
            "bzh, ca, cab, cafe, cal, call, \n" +
            "calvinklein, cam, camera, camp, canon, capetown, \n" +
            "capital, capitalone, car, caravan, cards, care, \n" +
            "career, careers, cars, casa, case, cash, \n" +
            "casino, cat, catering, catholic, cba, cbn, \n" +
            "cbre, cc, cd, center, ceo, cern, \n" +
            "cf, cfa, cfd, cg, chanel, \n" +
            "channel, charity, chase, chat, cheap, chintai, \n" +
            "christmas, chrome, church, ci, cipriani, circle, \n" +
            "cisco, citadel, citi, citic, city, ck, \n" +
            "cl, claims, cleaning, click, clinic, clinique, \n" +
            "clothing, cloud, club, clubmed, cm, \n" +
            "co, coach, codes, coffee, college, cologne, \n" +
            "commbank, community, company, compare, computer, \n" +
            "comsec, condos, construction, consulting, contact, contractors, \n" +
            "cooking, cool, coop, corsica, country, coupon, \n" +
            "coupons, courses, cpa, cr, credit, creditcard, \n" +
            "creditunion, cricket, crown, crs, cruise, cruises, \n" +
            "cu, cuisinella, cv, cw, cx, cy, \n" +
            "cymru, cyou, cz, dad, dance, data, \n" +
            "date, dating, datsun, day, dclk, dds, \n" +
            "deal, dealer, deals, degree, delivery, \n" +
            "dell, deloitte, delta, democrat, dental, dentist, \n" +
            "desi, design, dev, dhl, diamonds, diet, \n" +
            "digital, direct, directory, discount, discover, dish, \n" +
            "diy, dj, dk, dm, dnp, do, \n" +
            "docs, doctor, dog, domains, dot, download, \n" +
            "drive, dtv, dubai, dunlop, dupont, durban, \n" +
            "dvag, dvr, dz, earth, eat, ec, \n" +
            "eco, edeka, edu, education, ee, eg, \n" +
            "email, emerck, energy, engineer, engineering, enterprises, \n" +
            "epson, equipment, er, ericsson, erni, es, \n" +
            "esq, estate, et, eu, eurovision, eus, \n" +
            "events, exchange, expert, exposed, express, extraspace, \n" +
            "fage, fail, fairwinds, faith, family, fan, \n" +
            "fans, farm, farmers, fashion, fast, fedex, \n" +
            "feedback, ferrari, ferrero, fi, fidelity, fido, \n" +
            "film, final, finance, financial, fire, firestone, \n" +
            "firmdale, fish, fishing, fit, fitness, fj, \n" +
            "fk, flickr, flights, flir, florist, flowers, \n" +
            "fly, fm, fo, foo, food, football, \n" +
            "ford, forex, forsale, forum, foundation, fox, \n" +
            "free, fresenius, frl, frogans, frontier, \n" +
            "ftr, fujitsu, fun, fund, furniture, futbol, \n" +
            "fyi, ga, gal, gallery, gallo, gallup, \n" +
            "game, games, gap, garden, gay, gb, \n" +
            "gbiz, gd, gdn, ge, gea, gent, \n" +
            "genting, george, gf, gg, ggee, gh, \n" +
            "gi, gift, gifts, gives, giving, gl, \n" +
            "glass, gle, global, globo, gm, gmail, \n" +
            "gmbh, gmo, gmx, gn, godaddy, gold, \n" +
            "goldpoint, golf, goo, goodyear, goog, google, \n" +
            "gop, got, gov, gp, gq, gr, \n" +
            "grainger, graphics, gratis, green, gripe, grocery, \n" +
            "group, gs, gt, gu, gucci, guge, \n" +
            "guide, guitars, guru, gw, gy, hair, \n" +
            "hamburg, hangout, haus, hbo, hdfc, hdfcbank, \n" +
            "health, healthcare, help, helsinki, here, hermes, \n" +
            "hiphop, hisamitsu, hitachi, hiv, hk, hkt, \n" +
            "hm, hn, hockey, holdings, holiday, homedepot, \n" +
            "homegoods, homes, homesense, honda, horse, hospital, \n" +
            "host, hosting, hot, hotels, hotmail, house, \n" +
            "how, hr, hsbc, ht, hu, hughes, \n" +
            "hyatt, hyundai, ibm, icbc, ice, icu, \n" +
            "id, ie, ieee, ifm, ikano, il, \n" +
            "im, imamat, imdb, immo, immobilien, in, \n" +
            "inc, industries, infiniti, info, ing, ink, \n" +
            "institute, insurance, insure, int, international, intuit, \n" +
            "investments, io, ipiranga, iq, ir, irish, \n" +
            "is, ismaili, ist, istanbul, it, itau, \n" +
            "itv, jaguar, java, jcb, je, jeep, \n" +
            "jetzt, jewelry, jio, jll, jm, jmp, \n" +
            "jnj, jo, jobs, joburg, jot, joy, \n" +
            "jp, jpmorgan, jprs, juegos, juniper, kaufen, \n" +
            "kddi, ke, kerryhotels, kerryproperties, kfh, kg, \n" +
            "kh, ki, kia, kids, kim, kindle, \n" +
            "kitchen, kiwi, km, kn, koeln, komatsu, \n" +
            "kosher, kp, kpmg, kpn, kr, krd, \n" +
            "kred, kuokgroup, kw, ky, kyoto, kz, \n" +
            "la, lacaixa, lamborghini, lamer, land, landrover, \n" +
            "lanxess, lasalle, lat, latino, latrobe, law, \n" +
            "lawyer, lb, lc, lds, lease, leclerc, \n" +
            "lefrak, legal, lego, lexus, lgbt, li, \n" +
            "lidl, life, lifeinsurance, lifestyle, lighting, like, \n" +
            "lilly, limited, limo, lincoln, link, live, \n" +
            "living, lk, llc, llp, loan, loans, \n" +
            "locker, locus, lol, london, lotte, lotto, \n" +
            "love, lpl, lplfinancial, lr, ls, lt, \n" +
            "ltd, ltda, lu, lundbeck, luxe, luxury, \n" +
            "lv, ly, ma, madrid, maif, maison, \n" +
            "makeup, man, management, mango, map, market, \n" +
            "marketing, markets, marriott, marshalls, mattel, mba, \n" +
            "mc, mckinsey, md, me, med, media, \n" +
            "meet, melbourne, meme, memorial, men, menu, \n" +
            "merckmsd, mg, mh, miami, microsoft, mil, \n" +
            "mini, mint, mit, mitsubishi, mk, ml, \n" +
            "mlb, mls, mm, mma, mn, mo, \n" +
            "mobi, mobile, moda, moe, moi, mom, \n" +
            "monash, money, monster, mormon, mortgage, moscow, \n" +
            "moto, motorcycles, mov, movie, mp, mq, \n" +
            "mr, ms, msd, mt, mtn, mtr, \n" +
            "mu, museum, music, mv, mw, mx, \n" +
            "my, mz, na, nab, nagoya, name, \n" +
            "navy, nba, nc, ne, nec, net, \n" +
            "netbank, netflix, network, neustar, new, news, \n" +
            "next, nextdirect, nexus, nf, nfl, ng, \n" +
            "ngo, nhk, ni, nico, nike, nikon, \n" +
            "ninja, nissan, nissay, nl, no, nokia, \n" +
            "norton, now, nowruz, nowtv, np, nr, \n" +
            "nra, nrw, ntt, nu, nyc, nz, \n" +
            "obi, observer, office, okinawa, olayan, olayangroup, \n" +
            "ollo, om, omega, one, ong, onl, \n" +
            "online, ooo, open, oracle, orange, org, \n" +
            "organic, origins, osaka, otsuka, ott, ovh, \n" +
            "pa, page, panasonic, paris, pars, partners, \n" +
            "parts, party, pay, pccw, pe, pet, \n" +
            "pf, pfizer, pg, ph, pharmacy, phd, \n" +
            "philips, phone, photo, photography, photos, physio, \n" +
            "pics, pictet, pictures, pid, pin, ping, \n" +
            "pink, pioneer, pizza, pk, pl, place, \n" +
            "play, playstation, plumbing, plus, pm, pn, \n" +
            "pnc, pohl, poker, politie, post, pr, \n" +
            "pramerica, praxi, press, prime, pro, prod, \n" +
            "productions, prof, progressive, promo, properties, property, \n" +
            "protection, pru, prudential, ps, pt, pub, \n" +
            "pw, pwc, py, qa, qpon, quebec, \n" +
            "quest, racing, radio, re, read, realestate, \n" +
            "realtor, realty, recipes, red, redstone, redumbrella, \n" +
            "rehab, reise, reisen, reit, reliance, ren, \n" +
            "rent, rentals, repair, report, republican, rest, \n" +
            "restaurant, review, reviews, rexroth, rich, richardli, \n" +
            "ricoh, ril, rio, rip, ro, rocks, \n" +
            "rodeo, rogers, room, rs, rsvp, ru, \n" +
            "rugby, ruhr, run, rw, rwe, ryukyu, \n" +
            "sa, saarland, safe, safety, sakura, sale, \n" +
            "salon, samsclub, samsung, sandvik, sandvikcoromant, sanofi, \n" +
            "sap, sarl, sas, save, saxo, sb, \n" +
            "sbi, sbs, sc, scb, schaeffler, schmidt, \n" +
            "scholarships, school, schule, schwarz, science, scot, \n" +
            "sd, se, search, seat, secure, security, \n" +
            "seek, select, sener, services, seven, sew, \n" +
            "sex, sexy, sfr, sg, sh, shangrila, \n" +
            "sharp, shell, shia, shiksha, shoes, shop, \n" +
            "shopping, shouji, show, si, silk, sina, \n" +
            "singles, site, sj, sk, ski, skin, \n" +
            "sky, skype, sl, sling, sm, smart, \n" +
            "smile, sn, sncf, so, soccer, social, \n" +
            "softbank, software, sohu, solar, solutions, song, \n" +
            "sony, soy, spa, space, sport, spot, \n" +
            "sr, srl, ss, st, stada, staples, \n" +
            "star, statebank, statefarm, stc, stcgroup, stockholm, \n" +
            "storage, store, stream, studio, study, style, \n" +
            "su, sucks, supplies, supply, support, surf, \n" +
            "surgery, suzuki, sv, swatch, swiss, sx, \n" +
            "sy, sydney, systems, sz, tab, taipei, \n" +
            "talk, taobao, target, tatamotors, tatar, tattoo, \n" +
            "tax, taxi, tc, tci, td, tdk, \n" +
            "team, tech, technology, tel, temasek, tennis, \n" +
            "teva, tf, tg, th, thd, theater, \n" +
            "theatre, tiaa, tickets, tienda, tips, tires, \n" +
            "tirol, tj, tjmaxx, tjx, tk, tkmaxx, \n" +
            "tl, tm, tmall, tn, to, today, \n" +
            "tokyo, tools, top, toray, toshiba, total, \n" +
            "tours, town, toyota, toys, tr, trade, \n" +
            "trading, training, travel, travelers, travelersinsurance, trust, \n" +
            "trv, tt, tube, tui, tunes, tushu, \n" +
            "tv, tvs, tw, tz, ua, ubank, \n" +
            "ubs, ug, unicom, university, uno, \n" +
            "uol, ups, us, uy, uz, va, \n" +
            "vacations, vana, vanguard, vc, ve, vegas, \n" +
            "ventures, verisign, versicherung, vet, vg, vi, \n" +
            "viajes, video, vig, viking, villas, vin, \n" +
            "vip, virgin, visa, vision, viva, vivo, \n" +
            "vlaanderen, vn, vodka, volvo, vote, voting, \n" +
            "voto, voyage, vu, wales, walmart, walter, \n" +
            "wang, wanggou, watch, watches, weather, weatherchannel, \n" +
            "webcam, weber, website, wed, wedding, weibo, \n" +
            "weir, wf, whoswho, wien, wiki, williamhill, \n" +
            "win, windows, wine, winners, wme, wolterskluwer, \n" +
            "woodside, work, works, world, wow, ws, \n" +
            "wtc, wtf, xbox, xerox, xihuan, xin, \n" +
            "xyz, yachts, yahoo, yamaxun, yandex, ye, \n" +
            "yodobashi, yoga, yokohama, you, youtube, yt, \n" +
            "yun, za, zappos, zara, zero, zip, \n" +
            "zm, zone, zuerich, zw\n" ;

    private static final String CREATIVE_ADJECTIVES_TEXT = "Innovative, Global, Alpha, Dynamic, NextGen, Prime, Nova, Quantum, Agile,\n" +
"        Smart, Advanced, Elite, Future, Modern, Pioneer, Cutting-Edge, Strategic,\n" +
"        Synergistic, Digital, Superior, Intelligent, Robust, Visionary, Pioneering,\n" +
"        Sustainable, Eco-Friendly, Green, Efficient, Forward-Thinking, Progressive,\n" +
"        Revolutionary, Disruptive, High-Tech, Virtual, Integrated, Seamless, Scalable,\n" +
"        Optimized, Customizable, Flexible, Modular, Adaptive, Digital-First, Cloud-Based,\n" +
"        Data-Driven, Collaborative, Connected, Automated, Streamlined, Lean, Rapid,\n" +
"        Interactive, User-Centric, Holistic, Responsive, Secure, Reliable, Trusted,\n" +
"        Transparent, Accountable, Ethical, Empowered, Personalized, AI-Powered,\n" +
"        Machine-Learning, Deep-Learning, Predictive, Blockchain, Distributed, Autonomous,\n" +
"        Immersive, Augmented, Virtual-Reality, Game-Changing, Discerning, Technological,\n" +
"        Data-Backed, Analytics-Driven, Simplified, Accelerated, Cost-Effective,\n" +
"        Environmentally-Conscious, Circular, Zero-Emission, Carbon-Neutral, Impactful,\n" +
"        Purpose-Driven, Socially-Responsible, Inclusive, Diverse, Human-Centered,\n" +
"        Outcome-Oriented, Empowering, Focused, Goal-Oriented, High-Performance,\n" +
"        Quality-Assured, Top-Tier, Bespoke, Custom-Tailored, Tailor-Made,\n" +
"        Thought-Leading, Innovative-Minded, Adaptive-Driven, Full-Spectrum, Tech-Savvy";

    private static final String COMPANY_ENDINGS_TEXT = "GmbH, AG, KG, GmbH & Co. KG, OHG, e.K., SE, UG, LLP, Ltd., Inc., Corp., Plc.,\n" +
"        S.A., NV, Oy, SpA, Ltda., PTY Ltd, BV, SARL, AB";

    public static final List<String> FIRST_NAMES = Stream.of(FIRST_NAMES_TEXT.split(",\\s*"))
        .map(String::trim).collect(Collectors.toList());

    public static final List<String> LAST_NAMES = Stream.of(LAST_NAMES_TEXT.split(",\\s*"))
        .map(String::trim).collect(Collectors.toList());

    public static final List<String> DOMAIN_NAMES = Stream.of(DOMAIN_NAMES_TEXT.split(",\\s*"))
        .map(String::trim).collect(Collectors.toList());

    public static final List<String> TLD = Stream.of(TLD_TEXT.split(",\\s*"))
        .map(String::trim).collect(Collectors.toList());

    public static final List<String> REC_TLD = Stream.of(REC_TLD_TEXT.split(",\\s*"))
        .map(String::trim).collect(Collectors.toList());

    public static final List<String> CREATIVE_ADJECTIVES = Stream.of(CREATIVE_ADJECTIVES_TEXT.split(",\\s*"))
        .map(String::trim).collect(Collectors.toList());

    public static final List<String> COMPANY_ENDINGS = Stream.of(COMPANY_ENDINGS_TEXT.split(",\\s*"))
        .map(String::trim).collect(Collectors.toList());

    public static final List<String> AUSTRIAN_CITY_NAMES = parse(AUSTRIAN_CITY_NAMES_TEXT);

    public static final List<String> GERMAN_STREET_WORDS = parse(GERMAN_STREET_WORDS_TEXT);

    public static final List<String> ENGLISH_STREET_WORDS = parse(ENGLISH_STREET_WORDS_TEXT);

    static List<String> parse(String commaSeparatedNames) {
        return Stream.of(commaSeparatedNames.split(",\\s*"))
            .map(String::trim).collect(Collectors.toUnmodifiableList());
    }
}
