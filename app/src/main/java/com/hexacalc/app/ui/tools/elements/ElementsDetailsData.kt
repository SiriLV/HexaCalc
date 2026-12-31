package com.hexacalc.app.ui.tools.elements

/** Extended chemistry passport data for all 118 elements (clean-room reference table). */
data class ElementDetails(
    val latinName: String,
    val valence: String,
    val oxidationStates: String,
    val electronegativity: Double?,
    val densityValue: String?, // g/L for gases at STP, g/cm³ for liquids/solids
    val meltingC: String?,
    val boilingC: String?,
    val appearanceRu: String,
    val appearanceEn: String,
)

private fun d(
    lat: String,
    valStr: String,
    ox: String,
    en: Double?,
    dens: String?,
    mp: String?,
    bp: String?,
    appRu: String,
    appEn: String,
) = ElementDetails(lat, valStr, ox, en, dens, mp, bp, appRu, appEn)

val ELEMENT_DETAILS: Map<Int, ElementDetails> = mapOf(
    1 to d("Hydrogenium", "I", "+1, 0, −1", 2.20, "0.0899", "−259.2", "−252.9", "Бесцветный, без запаха и вкуса", "Colorless, odorless, tasteless"),
    2 to d("Helium", "0", "0", null, "0.1786", "−272.2", "−268.9", "Бесцветный инертный газ без запаха", "Colorless, odorless inert gas"),
    3 to d("Lithium", "I", "0, +1", 0.98, "0.534", "180.5", "1342", "Серебристо-белый мягкий металл", "Silvery-white soft metal"),
    4 to d("Beryllium", "II", "0, +2", 1.57, "1.85", "1287", "2469", "Серо-белый лёгкий твёрдый металл", "Steel-gray light hard metal"),
    5 to d("Borum", "III", "−3, 0, +3", 2.04, "2.34", "2076", "3927", "Тёмно-серый блестящий полуметалл", "Black-brown lustrous metalloid"),
    6 to d("Carboneum", "II, IV", "−4..+4", 2.55, "2.267", "3550", "4827", "Чёрный (графит) или прозрачный (алмаз)", "Black (graphite) or clear (diamond)"),
    7 to d("Nitrogenium", "III, IV", "−3..+5", 3.04, "1.251", "−210.0", "−195.8", "Бесцветный газ без запаха и вкуса", "Colorless, odorless, tasteless gas"),
    8 to d("Oxygenium", "II", "−2, −1, 0, +2", 3.44, "1.429", "−218.8", "−183.0", "Бесцветный газ без запаха и вкуса", "Colorless, odorless, tasteless gas"),
    9 to d("Fluorum", "I", "−1, 0", 3.98, "1.696", "−219.7", "−188.1", "Бледно-жёлтый газ с резким запахом", "Pale yellow pungent gas"),
    10 to d("Neon", "0", "0", null, "0.900", "−248.6", "−246.1", "Бесцветный инертный газ без запаха", "Colorless, odorless inert gas"),
    11 to d("Natrium", "I", "0, +1", 0.93, "0.971", "97.8", "883", "Серебристо-белый мягкий металл", "Silvery-white soft metal"),
    12 to d("Magnesium", "II", "0, +2", 1.31, "1.738", "650", "1091", "Серебристо-белый лёгкий металл", "Silvery-white light metal"),
    13 to d("Aluminium", "III", "0, +3", 1.61, "2.70", "660.3", "2470", "Серебристо-белый пластичный металл", "Silvery-white ductile metal"),
    14 to d("Silicium", "IV", "−4, 0, +4", 1.90, "2.329", "1414", "3265", "Тёмно-серый кристаллический блеск", "Dark gray crystalline lustrous"),
    15 to d("Phosphorus", "III, V", "−3, 0, +3, +5", 2.19, "1.82", "44.2", "280.5", "Восковидный белый или красный порошок", "Waxy white or red solid"),
    16 to d("Sulfur", "II, IV, VI", "−2, 0, +4, +6", 2.58, "2.07", "115.2", "444.6", "Жёлтое хрупкое кристаллическое вещество", "Yellow brittle crystalline solid"),
    17 to d("Chlorum", "I..VII", "−1, 0, +1..+7", 3.16, "3.214", "−101.5", "−34.0", "Жёлто-зелёный газ с резким запахом", "Yellow-green pungent gas"),
    18 to d("Argon", "0", "0", null, "1.784", "−189.4", "−185.9", "Бесцветный инертный газ без запаха", "Colorless, odorless inert gas"),
    19 to d("Kalium", "I", "0, +1", 0.82, "0.862", "63.5", "759", "Серебристо-белый очень мягкий металл", "Silvery-white very soft metal"),
    20 to d("Calcium", "II", "0, +2", 1.00, "1.55", "842", "1484", "Серебристо-серый мягкий металл", "Silvery-gray soft metal"),
    21 to d("Scandium", "III", "0, +3", 1.36, "2.985", "1541", "2836", "Серебристо-белый мягкий металл", "Silvery-white soft metal"),
    22 to d("Titanium", "II..IV", "0, +2, +3, +4", 1.54, "4.506", "1668", "3287", "Серебристо-серый прочный металл", "Silvery-gray strong metal"),
    23 to d("Vanadium", "II..V", "0, +2..+5", 1.63, "6.11", "1910", "3407", "Серебристо-серый ковкий металл", "Silvery-gray malleable metal"),
    24 to d("Chromium", "II, III, VI", "0, +2, +3, +6", 1.66, "7.19", "1907", "2671", "Серебристый блестящий твёрдый металл", "Silvery-blue lustrous hard metal"),
    25 to d("Manganum", "II..VII", "0, +2, +4, +7", 1.55, "7.21", "1246", "2061", "Серебристо-серый хрупкий металл", "Silvery-gray brittle metal"),
    26 to d("Ferrum", "II, III", "0, +2, +3, +6", 1.83, "7.874", "1538", "2862", "Серо-серебристый блестящий металл", "Lustrous metallic gray"),
    27 to d("Cobaltum", "II, III", "0, +2, +3", 1.88, "8.90", "1495", "2927", "Серебристый металл с синим оттенком", "Bluish-gray hard metal"),
    28 to d("Niccolum", "II, III", "0, +2, +3", 1.91, "8.908", "1455", "2913", "Серебристо-белый ковкий металл", "Silvery-white ductile metal"),
    29 to d("Cuprum", "I, II", "0, +1, +2", 1.90, "8.96", "1084.6", "2562", "Красновато-розовый ковкий металл", "Reddish-orange ductile metal"),
    30 to d("Zincum", "II", "0, +2", 1.65, "7.14", "419.5", "907", "Серебристо-голубоватый металл", "Bluish-silver lustrous metal"),
    31 to d("Gallium", "III", "0, +3", 1.81, "5.91", "29.8", "2400", "Серебристо-белый легкоплавкий металл", "Silvery-blue low-melting metal"),
    32 to d("Germanium", "II, IV", "−4, 0, +2, +4", 2.01, "5.323", "938.3", "2833", "Серо-белый хрупкий полуметалл", "Grayish-white brittle metalloid"),
    33 to d("Arsenicum", "III, V", "−3, 0, +3, +5", 2.18, "5.727", "817", "614", "Стально-серый хрупкий полуметалл", "Metallic gray brittle metalloid"),
    34 to d("Selenium", "II, IV, VI", "−2, 0, +4, +6", 2.55, "4.81", "221", "685", "Серый блестящий или красный порошок", "Gray metallic or red solid"),
    35 to d("Bromum", "I, III, V", "−1, 0, +1, +5", 2.96, "3.103", "−7.2", "58.8", "Красно-бурая жидкость с резким запахом", "Reddish-brown pungent liquid"),
    36 to d("Krypton", "0, II", "0, +2", 3.00, "3.749", "−157.4", "−153.4", "Бесцветный инертный газ без запаха", "Colorless, odorless inert gas"),
    37 to d("Rubidium", "I", "0, +1", 0.82, "1.532", "39.3", "688", "Серебристо-белый мягкий металл", "Silvery-white very soft metal"),
    38 to d("Strontium", "II", "0, +2", 0.95, "2.64", "777", "1377", "Серебристо-белый мягкий металл", "Silvery-yellowish soft metal"),
    39 to d("Yttrium", "III", "0, +3", 1.22, "4.472", "1526", "3345", "Серебристо-белый металл", "Silvery-white metal"),
    40 to d("Zirconium", "IV", "0, +4", 1.33, "6.52", "1855", "4409", "Серебристо-серый блестящий металл", "Silvery-gray lustrous metal"),
    41 to d("Niobium", "III, V", "0, +3, +5", 1.60, "8.57", "2477", "4744", "Светло-серый тугоплавкий металл", "Gray lustrous refractory metal"),
    42 to d("Molybdaenum", "II..VI", "0, +2..+6", 2.16, "10.28", "2623", "4639", "Серебристо-серый тугоплавкий металл", "Silvery-gray refractory metal"),
    43 to d("Technetium", "IV, VII", "0, +4, +6, +7", 1.90, "11.5", "2157", "4265", "Серебристо-серый радиоактивный металл", "Silvery-gray radioactive metal"),
    44 to d("Ruthenium", "III, IV, VIII", "0, +3, +4, +8", 2.20, "12.45", "2334", "4150", "Серебристо-белый твёрдый металл", "Silvery-white hard metal"),
    45 to d("Rhodium", "III", "0, +1, +3", 2.28, "12.41", "1964", "3695", "Серебристо-белый блестящий металл", "Silvery-white lustrous metal"),
    46 to d("Palladium", "II, IV", "0, +2, +4", 2.20, "12.02", "1554.9", "2963", "Серебристо-белый пластичный металл", "Silvery-white ductile metal"),
    47 to d("Argentum", "I", "0, +1", 1.93, "10.49", "961.8", "2162", "Блестящий белый мягкий металл", "Lustrous white soft metal"),
    48 to d("Cadmium", "II", "0, +2", 1.69, "8.65", "321.1", "767", "Серебристо-голубоватый мягкий металл", "Silvery-bluish soft metal"),
    49 to d("Indium", "III", "0, +1, +3", 1.78, "7.31", "156.6", "2072", "Серебристо-белый очень мягкий металл", "Silvery-gray very soft metal"),
    50 to d("Stannum", "II, IV", "0, +2, +4", 1.96, "7.265", "231.9", "2602", "Серебристо-белый ковкий металл", "Silvery-white malleable metal"),
    51 to d("Stibium", "III, V", "−3, 0, +3, +5", 2.05, "6.697", "630.6", "1587", "Серебристо-белый хрупкий полуметалл", "Silvery-gray brittle metalloid"),
    52 to d("Tellurium", "II, IV, VI", "−2, 0, +4, +6", 2.10, "6.24", "449.5", "988", "Серебристо-серый хрупкий полуметалл", "Silvery-white brittle metalloid"),
    53 to d("Iodum", "I, V, VII", "−1, 0, +1, +5, +7", 2.66, "4.933", "113.7", "184.3", "Фиолетово-чёрные блестящие кристаллы", "Violet-black lustrous crystals"),
    54 to d("Xenon", "0..VIII", "0, +2, +4, +6", 2.60, "5.894", "−111.8", "−108.1", "Бесцветный тяжёлый инертный газ", "Colorless heavy inert gas"),
    55 to d("Caesium", "I", "0, +1", 0.79, "1.93", "28.4", "671", "Серебристо-золотистый мягкий металл", "Pale gold very soft metal"),
    56 to d("Barium", "II", "0, +2", 0.89, "3.51", "727", "1897", "Серебристо-белый мягкий металл", "Silvery-gray soft metal"),
    57 to d("Lanthanum", "III", "0, +3", 1.10, "6.162", "920", "3464", "Серебристо-белый мягкий металл", "Silvery-white soft metal"),
    58 to d("Cerium", "III, IV", "0, +3, +4", 1.12, "6.770", "795", "3443", "Серебристо-серый пластичный металл", "Silvery-white ductile metal"),
    59 to d("Praseodymium", "III", "0, +3, +4", 1.13, "6.77", "935", "3520", "Серебристо-желтоватый металл", "Silvery-yellow soft metal"),
    60 to d("Neodymium", "III", "0, +3", 1.14, "7.01", "1024", "3074", "Серебристо-белый металл", "Silvery-white metal"),
    61 to d("Promethium", "III", "0, +3", 1.13, "7.26", "1042", "3000", "Серебристый радиоактивный металл", "Metallic radioactive solid"),
    62 to d("Samarium", "II, III", "0, +2, +3", 1.17, "7.52", "1072", "1794", "Серебристо-белый твёрдый металл", "Silvery-white hard metal"),
    63 to d("Europium", "II, III", "0, +2, +3", 1.20, "5.244", "826", "1529", "Серебристо-белый мягкий металл", "Silvery-white soft metal"),
    64 to d("Gadolinium", "III", "0, +3", 1.20, "7.90", "1312", "3273", "Серебристо-белый ковкий металл", "Silvery-white malleable metal"),
    65 to d("Terbium", "III, IV", "0, +3, +4", 1.20, "8.23", "1356", "3230", "Серебристо-серый мягкий металл", "Silvery-white soft metal"),
    66 to d("Dysprosium", "III", "0, +3", 1.22, "8.54", "1407", "2567", "Серебристо-белый блестящий металл", "Silvery-white lustrous metal"),
    67 to d("Holmium", "III", "0, +3", 1.23, "8.79", "1461", "2720", "Серебристо-белый мягкий металл", "Silvery-white soft metal"),
    68 to d("Erbium", "III", "0, +3", 1.24, "9.066", "1529", "2868", "Серебристо-белый ковкий металл", "Silvery-white malleable metal"),
    69 to d("Thulium", "III", "0, +2, +3", 1.25, "9.32", "1545", "1950", "Серебристо-серый мягкий металл", "Silvery-gray soft metal"),
    70 to d("Ytterbium", "II, III", "0, +2, +3", 1.10, "6.90", "824", "1196", "Серебристо-белый мягкий металл", "Silvery-white soft metal"),
    71 to d("Lutetium", "III", "0, +3", 1.27, "9.841", "1652", "3402", "Серебристо-белый плотный металл", "Silvery-white dense metal"),
    72 to d("Hafnium", "IV", "0, +4", 1.30, "13.31", "2233", "4603", "Серебристо-серый тугоплавкий металл", "Steel-gray ductile metal"),
    73 to d("Tantalum", "V", "0, +5", 1.50, "16.69", "3017", "5458", "Синевато-серый тугоплавкий металл", "Blue-gray refractory metal"),
    74 to d("Wolframium", "II..VI", "0, +4, +6", 2.36, "19.25", "3422", "5555", "Серо-стальной самый тугоплавкий металл", "Grayish-white hardest metal"),
    75 to d("Rhenium", "IV, VI, VII", "0, +4, +6, +7", 1.90, "21.02", "3186", "5596", "Серебристо-белый очень плотный металл", "Silvery-gray very dense metal"),
    76 to d("Osmium", "IV, VIII", "0, +4, +6, +8", 2.20, "22.59", "3033", "5012", "Синевато-серебристый самый плотный", "Silvery-blue densest metal"),
    77 to d("Iridium", "III, IV", "0, +3, +4", 2.20, "22.56", "2446", "4428", "Серебристо-белый очень твёрдый металл", "Silvery-white very hard metal"),
    78 to d("Platinum", "II, IV", "0, +2, +4", 2.28, "21.45", "1768.3", "3825", "Серо-белый блестящий тяжёлый металл", "Silvery-white dense metal"),
    79 to d("Aurum", "I, III", "0, +1, +3", 2.54, "19.30", "1064.2", "2856", "Жёлтый блестящий мягкий металл", "Lustrous yellow soft metal"),
    80 to d("Hydrargyrum", "I, II", "0, +1, +2", 2.00, "13.534", "−38.8", "356.7", "Серебристо-белая тяжёлая жидкость", "Silvery-white heavy liquid"),
    81 to d("Thallium", "I, III", "0, +1, +3", 1.62, "11.85", "304", "1473", "Серебристо-серый мягкий металл", "Silvery-white very soft metal"),
    82 to d("Plumbum", "II, IV", "0, +2, +4", 2.33, "11.34", "327.5", "1749", "Синевато-серый мягкий тяжёлый металл", "Bluish-gray soft heavy metal"),
    83 to d("Bismuthum", "III, V", "0, +3, +5", 2.02, "9.78", "271.4", "1564", "Серебристый металл с розовым отливом", "Lustrous silvery-pink metal"),
    84 to d("Polonium", "II, IV", "−2, 0, +2, +4", 2.00, "9.196", "254", "962", "Серебристый радиоактивный металл", "Silvery radioactive metal"),
    85 to d("Astatium", "I, V", "−1, 0, +1, +5", 2.20, "~6.35", "302", "337", "Тёмное радиоактивное твёрдое вещество", "Dark radioactive solid"),
    86 to d("Radon", "0, II", "0, +2", 2.20, "9.73", "−71", "−61.7", "Бесцветный тяжёлый радиоактивный газ", "Colorless radioactive gas"),
    87 to d("Francium", "I", "0, +1", 0.70, "~2.48", "~27", "~677", "Крайне редкий радиоактивный металл", "Rare radioactive alkali metal"),
    88 to d("Radium", "II", "0, +2", 0.90, "5.5", "700", "1737", "Серебристо-белый радиоактивный металл", "Silvery-white radioactive metal"),
    89 to d("Actinium", "III", "0, +3", 1.10, "10.07", "1050", "3198", "Серебристый радиоактивный металл", "Silvery radioactive metal"),
    90 to d("Thorium", "IV", "0, +4", 1.30, "11.72", "1750", "4788", "Серебристо-белый тускнеющий металл", "Silvery radioactive metal"),
    91 to d("Protactinium", "IV, V", "0, +4, +5", 1.50, "15.37", "1568", "~4027", "Ярко-серебристый радиоактивный металл", "Bright silvery radioactive metal"),
    92 to d("Uranium", "III..VI", "0, +4, +6", 1.38, "19.1", "1132.2", "4131", "Серебристо-серый тяжёлый металл", "Silvery-gray dense metal"),
    93 to d("Neptunium", "III..VII", "0, +4, +5, +6", 1.36, "20.45", "644", "3902", "Серебристый радиоактивный металл", "Silvery radioactive metal"),
    94 to d("Plutonium", "III..VII", "0, +3, +4, +6", 1.28, "19.86", "640", "3228", "Серебристо-серый тяжёлый металл", "Silvery-gray dense metal"),
    95 to d("Americium", "III, IV", "0, +3, +4, +6", 1.30, "12.0", "1176", "2607", "Серебристо-белый радиоактивный металл", "Silvery-white radioactive metal"),
    96 to d("Curium", "III, IV", "0, +3, +4", 1.30, "13.51", "1340", "3110", "Серебристый твёрдый металл", "Silvery hard radioactive metal"),
    97 to d("Berkelium", "III, IV", "0, +3, +4", 1.30, "14.78", "986", "2627", "Серебристый радиоактивный металл", "Silvery radioactive metal"),
    98 to d("Californium", "III", "0, +2, +3, +4", 1.30, "15.1", "900", "1470", "Серебристый радиоактивный металл", "Silvery radioactive metal"),
    99 to d("Einsteinium", "III", "0, +2, +3", 1.30, "8.84", "860", "996", "Серебристый радиоактивный металл", "Silvery radioactive metal"),
    100 to d("Fermium", "III", "0, +2, +3", 1.30, "~9.7", "1527", null, "Синтетический радиоактивный металл", "Synthetic radioactive metal"),
    101 to d("Mendelevium", "II, III", "0, +2, +3", 1.30, "~10.3", "827", null, "Синтетический радиоактивный металл", "Synthetic radioactive metal"),
    102 to d("Nobelium", "II, III", "0, +2, +3", 1.30, "~9.9", "827", null, "Синтетический радиоактивный металл", "Synthetic radioactive metal"),
    103 to d("Lawrencium", "III", "0, +3", 1.30, "~14.4", "1627", null, "Синтетический радиоактивный металл", "Synthetic radioactive metal"),
    104 to d("Rutherfordium", "IV", "0, +4", null, "~23", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    105 to d("Dubnium", "V", "0, +5", null, "~29", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    106 to d("Seaborgium", "VI", "0, +6", null, "~35", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    107 to d("Bohrium", "VII", "0, +7", null, "~37", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    108 to d("Hassium", "VIII", "0, +8", null, "~41", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    109 to d("Meitnerium", "III, IV", "0, +3, +4", null, "~37", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    110 to d("Darmstadtium", "IV, VI", "0, +2, +4, +6", null, "~34", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    111 to d("Roentgenium", "III", "0, +1, +3", null, "~28", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    112 to d("Copernicium", "II", "0, +2", null, "~14", null, null, "Синтетический, вероятно летучий металл", "Synthetic volatile metal (est.)"),
    113 to d("Nihonium", "I, III", "0, +1, +3", null, "~16", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    114 to d("Flerovium", "II, IV", "0, +2, +4", null, "~11", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    115 to d("Moscovium", "I, III", "0, +1, +3", null, "~13.5", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    116 to d("Livermorium", "II, IV", "0, +2, +4", null, "~12.9", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    117 to d("Tennessine", "I, III", "−1, 0, +1, +3", null, "~7.2", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
    118 to d("Oganesson", "0, II, IV", "0, +2, +4", null, "~5.0", null, null, "Синтетический сверхтяжёлый элемент", "Synthetic superheavy element"),
)

/** One subshell entry such as ("2p", 2) with max capacity = 2 * orbitalCount. */
data class Subshell(val n: Int, val type: Char, val electrons: Int) {
    val label: String get() = "$n$type"
    val orbitalCount: Int get() = when (type) {
        's' -> 1; 'p' -> 3; 'd' -> 5; else -> 7
    }
    val capacity: Int get() = orbitalCount * 2
}

private val MADELUNG_ORDER: List<Pair<Int, Char>> = listOf(
    1 to 's',
    2 to 's', 2 to 'p',
    3 to 's', 3 to 'p',
    4 to 's', 3 to 'd', 4 to 'p',
    5 to 's', 4 to 'd', 5 to 'p',
    6 to 's', 4 to 'f', 5 to 'd', 6 to 'p',
    7 to 's', 5 to 'f', 6 to 'd', 7 to 'p',
)

// All known real-world exceptions to the Madelung (Aufbau) filling rule (Z -> overrides).
private val CONFIG_EXCEPTIONS: Map<Int, Map<String, Int>> = mapOf(
    24 to mapOf("3d" to 5, "4s" to 1),
    29 to mapOf("3d" to 10, "4s" to 1),
    41 to mapOf("4d" to 4, "5s" to 1),
    42 to mapOf("4d" to 5, "5s" to 1),
    44 to mapOf("4d" to 7, "5s" to 1),
    45 to mapOf("4d" to 8, "5s" to 1),
    46 to mapOf("4d" to 10, "5s" to 0),
    47 to mapOf("4d" to 10, "5s" to 1),
    57 to mapOf("4f" to 0, "5d" to 1),
    58 to mapOf("4f" to 1, "5d" to 1),
    64 to mapOf("4f" to 7, "5d" to 1),
    78 to mapOf("5d" to 9, "6s" to 1),
    79 to mapOf("5d" to 10, "6s" to 1),
    89 to mapOf("5f" to 0, "6d" to 1),
    90 to mapOf("5f" to 0, "6d" to 2),
    91 to mapOf("5f" to 2, "6d" to 1),
    92 to mapOf("5f" to 3, "6d" to 1),
    93 to mapOf("5f" to 4, "6d" to 1),
    96 to mapOf("5f" to 7, "6d" to 1),
    103 to mapOf("6d" to 0, "7p" to 1),
    110 to mapOf("6d" to 9, "7s" to 1),
    111 to mapOf("6d" to 10, "7s" to 1),
)

/** Computes exact subshell filling in energy order, honoring all real exceptions. */
fun electronSubshells(z: Int): List<Subshell> {
    val counts = linkedMapOf<String, Int>()
    var rem = z
    for ((n, t) in MADELUNG_ORDER) {
        val cap = when (t) { 's' -> 2; 'p' -> 6; 'd' -> 10; else -> 14 }
        val take = rem.coerceIn(0, cap)
        if (take > 0) counts["$n$t"] = take
        rem -= take
    }
    CONFIG_EXCEPTIONS[z]?.forEach { (key, value) ->
        if (value == 0) counts.remove(key) else counts[key] = value
    }
    return counts.entries
        .map { (k, v) -> Subshell(k[0].digitToInt(), k[1], v) }
        .sortedWith(compareBy<Subshell> { it.n }.thenBy { "spdf".indexOf(it.type) })
}

private val SUPERSCRIPTS = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
    '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
)

private fun toSup(value: Int): String = value.toString().map { SUPERSCRIPTS[it] ?: it }.joinToString("")

fun formatElectronConfig(z: Int): String =
    electronSubshells(z).joinToString(" ") { "${it.label}${toSup(it.electrons)}" }

/** Returns valence / outer subshells for Hund's-rule orbital box diagram (kept compact for readability). */
fun valenceSubshellsForDiagram(z: Int): List<Subshell> {
    val all = electronSubshells(z)
    if (all.size <= 3) return all
    val maxN = all.maxOf { it.n }
    val selected = all.filter { it.n == maxN || it.electrons < it.capacity || (it.n == maxN - 1 && it.type in setOf('d', 'f') && z !in 113..118 && all.none { s -> s.n == maxN && s.type == 'p' }) }
    return selected.ifEmpty { all.takeLast(2) }.takeLast(3)
}

/** Represents a single orbital box: 0 = empty, 1 = single spin up, 2 = paired up/down. */
fun hundBoxes(subshell: Subshell): List<Int> {
    val boxes = IntArray(subshell.orbitalCount)
    var left = subshell.electrons.coerceIn(0, subshell.capacity)
    for (pass in 1..2) {
        for (i in boxes.indices) {
            if (left <= 0) break
            boxes[i] = pass
            left--
        }
    }
    return boxes.toList()
}

fun elementBlock(el: ElementInfo): Char = when {
    el.number == 2 -> 's'
    el.number in 57..70 || el.number in 89..102 -> 'f'
    el.group in 1..2 -> 's'
    el.group in 3..12 -> 'd'
    else -> 'p'
}

fun romanGroupLabel(el: ElementInfo, isRu: Boolean): String {
    if (el.number in 57..71) return if (isRu) "III B (лантаноид)" else "III B (lanthanide)"
    if (el.number in 89..103) return if (isRu) "III B (актиноид)" else "III B (actinide)"
    val (roman, sub) = when (el.group) {
        1 -> "I" to "A"
        2 -> "II" to "A"
        3 -> "III" to "B"
        4 -> "IV" to "B"
        5 -> "V" to "B"
        6 -> "VI" to "B"
        7 -> "VII" to "B"
        8, 9, 10 -> "VIII" to "B"
        11 -> "I" to "B"
        12 -> "II" to "B"
        13 -> "III" to "A"
        14 -> "IV" to "A"
        15 -> "V" to "A"
        16 -> "VI" to "A"
        17 -> "VII" to "A"
        18 -> "VIII" to "A"
        else -> el.group.toString() to ""
    }
    val subText = when (sub) {
        "A" -> if (isRu) "главная" else "main"
        "B" -> if (isRu) "побочная" else "subgroup"
        else -> ""
    }
    return if (subText.isEmpty()) roman else "$roman $sub ($subText)"
}
