package bg.ivo.observatoria.astro

/** Bright star: J2000 RA (hours), Dec (deg), visual magnitude, name (Bulgarian, may be empty). */
class Star(val id: String, val raH: Double, val dec: Double, val mag: Double, val name: String = "", val color: Long = 0xFFFFFFFF)

class Constellation(val name: String, val lines: List<Pair<String, String>>, val labelStar: String)

enum class DsoType(val bg: String) {
    GALAXY("Галактика"), OPEN("Разсеян куп"), GLOBULAR("Кълбовиден куп"), NEBULA("Мъглявина"),
    PLANETARY("Планетарна мъглявина"), SNR("Остатък от свръхнова"), DOUBLE("Двойна звезда")
}

class Dso(
    val id: String, val name: String, val type: DsoType, val raH: Double, val dec: Double,
    val mag: Double, val sizeArcmin: Double, val constellation: String, val about: String
)

object Catalog {
    private const val BLUE = 0xFFBFD4FF
    private const val WHITE = 0xFFFFFFFF
    private const val YEL = 0xFFFFF0C8
    private const val ORA = 0xFFFFD2A0
    private const val RED = 0xFFFFB08A

    val stars: List<Star> = listOf(
        // Ursa Major
        Star("dubhe", 11.062, 61.751, 1.79, "Дубхе", ORA), Star("merak", 11.031, 56.382, 2.37, "Мерак"),
        Star("phecda", 11.897, 53.695, 2.44, "Фекда"), Star("megrez", 12.257, 57.033, 3.31, "Мегрец"),
        Star("alioth", 12.900, 55.960, 1.77, "Алиот"), Star("mizar", 13.399, 54.925, 2.27, "Мицар"),
        Star("alkaid", 13.792, 49.313, 1.86, "Алкаид", BLUE),
        // Ursa Minor
        Star("polaris", 2.530, 89.264, 1.98, "Полярна звезда", YEL), Star("yildun", 17.537, 86.586, 4.36),
        Star("epsumi", 16.766, 82.037, 4.21), Star("zetumi", 15.734, 77.794, 4.29), Star("etaumi", 16.292, 75.755, 4.95),
        Star("kochab", 14.845, 74.156, 2.08, "Кохаб", ORA), Star("pherkad", 15.345, 71.834, 3.05),
        // Cassiopeia
        Star("caph", 0.153, 59.150, 2.27, "Каф"), Star("schedar", 0.675, 56.537, 2.24, "Шедар", ORA),
        Star("gamcas", 0.945, 60.717, 2.47), Star("ruchbah", 1.430, 60.235, 2.68), Star("segin", 1.907, 63.670, 3.37),
        // Cepheus
        Star("alderamin", 21.310, 62.585, 2.45, "Алдерамин"), Star("alfirk", 21.478, 70.561, 3.23),
        Star("errai", 23.656, 77.632, 3.21), Star("iotcep", 22.828, 66.200, 3.52), Star("zetcep", 22.181, 58.201, 3.35),
        // Orion
        Star("betelgeuse", 5.919, 7.407, 0.50, "Бетелгейзе", RED), Star("rigel", 5.242, -8.202, 0.13, "Ригел", BLUE),
        Star("bellatrix", 5.419, 6.350, 1.64, "Белатрикс", BLUE), Star("saiph", 5.796, -9.670, 2.06, "Саиф", BLUE),
        Star("alnitak", 5.679, -1.943, 1.77, "Алнитак", BLUE), Star("alnilam", 5.603, -1.202, 1.69, "Алнилам", BLUE),
        Star("mintaka", 5.533, -0.299, 2.23, "Минтака", BLUE), Star("meissa", 5.585, 9.934, 3.39),
        // Taurus
        Star("aldebaran", 4.599, 16.509, 0.85, "Алдебаран", RED), Star("elnath", 5.438, 28.608, 1.65, "Елнат", BLUE),
        Star("zettau", 5.627, 21.143, 3.0), Star("gamtau", 4.330, 15.628, 3.65), Star("deltau", 4.382, 17.543, 3.76),
        Star("epstau", 4.477, 19.180, 3.53), Star("alcyone", 3.791, 24.105, 2.87, "Алкиона", BLUE),
        // Gemini
        Star("castor", 7.577, 31.888, 1.58, "Кастор"), Star("pollux", 7.755, 28.026, 1.14, "Полукс", ORA),
        Star("alhena", 6.629, 16.399, 1.93, "Алхена"), Star("mebsuta", 6.732, 25.131, 3.06),
        Star("tejat", 6.383, 22.514, 2.87), Star("wasat", 7.335, 21.982, 3.53),
        // Canis Major / Minor
        Star("sirius", 6.752, -16.716, -1.46, "Сириус", BLUE), Star("mirzam", 6.378, -17.956, 1.98, "Мирзам", BLUE),
        Star("adhara", 6.977, -28.972, 1.50, "Адара", BLUE), Star("wezen", 7.140, -26.393, 1.83, "Везен", YEL),
        Star("aludra", 7.402, -29.303, 2.45), Star("procyon", 7.655, 5.225, 0.34, "Процион", YEL),
        Star("gomeisa", 7.453, 8.289, 2.89),
        // Leo
        Star("regulus", 10.139, 11.967, 1.35, "Регул", BLUE), Star("denebola", 11.818, 14.572, 2.14, "Денебола"),
        Star("algieba", 10.333, 19.842, 2.08, "Алгиеба", ORA), Star("zosma", 11.235, 20.524, 2.56, "Зосма"),
        Star("chertan", 11.237, 15.430, 3.33), Star("adhafera", 10.278, 23.417, 3.43),
        Star("rasalas", 9.879, 26.007, 3.88), Star("etaleo", 10.122, 16.763, 3.48),
        // Bootes, CrB
        Star("arcturus", 14.261, 19.182, -0.05, "Арктур", ORA), Star("izar", 14.750, 27.074, 2.37, "Изар", ORA),
        Star("muphrid", 13.911, 18.398, 2.68), Star("seginus", 14.535, 38.308, 3.04), Star("nekkar", 15.032, 40.391, 3.49),
        Star("delboo", 15.258, 33.315, 3.47), Star("alphecca", 15.578, 26.715, 2.23, "Алфека"),
        // Virgo, Libra, Corvus, Hydra
        Star("spica", 13.420, -11.161, 0.97, "Спика", BLUE), Star("porrima", 12.694, -1.449, 2.74),
        Star("vindemiatrix", 13.036, 10.959, 2.85), Star("delvir", 12.927, 3.397, 3.38), Star("zetvir", 13.578, -0.596, 3.37),
        Star("zubeneschamali", 15.283, -9.383, 2.61), Star("zubenelgenubi", 14.848, -16.042, 2.75),
        Star("gienahcrv", 12.263, -17.542, 2.59), Star("kraz", 12.573, -23.397, 2.65),
        Star("algorab", 12.498, -16.515, 2.95), Star("minkar", 12.169, -22.620, 3.0),
        Star("alphard", 9.460, -8.659, 1.98, "Алфард", ORA),
        // Lyra, Cygnus, Aquila
        Star("vega", 18.616, 38.784, 0.03, "Вега", BLUE), Star("sheliak", 18.835, 33.363, 3.52),
        Star("sulafat", 18.982, 32.690, 3.25), Star("zetlyr", 18.746, 37.605, 4.36), Star("dellyr", 18.908, 36.899, 4.3),
        Star("deneb", 20.690, 45.280, 1.25, "Денеб", WHITE), Star("sadr", 20.370, 40.257, 2.23, "Садр"),
        Star("albireo", 19.512, 27.960, 3.08, "Албирео", ORA), Star("gienahcyg", 20.770, 33.970, 2.48),
        Star("delcyg", 19.750, 45.131, 2.87), Star("altair", 19.846, 8.868, 0.77, "Алтаир"),
        Star("tarazed", 19.771, 10.613, 2.72), Star("alshain", 19.922, 6.407, 3.71),
        // Scorpius
        Star("antares", 16.490, -26.432, 1.09, "Антарес", RED), Star("shaula", 17.560, -37.104, 1.62, "Шаула", BLUE),
        Star("sargas", 17.622, -42.998, 1.86), Star("dschubba", 16.006, -22.622, 2.29), Star("acrab", 16.091, -19.806, 2.62),
        Star("pisco", 15.981, -26.114, 2.89), Star("epssco", 16.836, -34.293, 2.29), Star("musco", 16.864, -38.047, 3.0),
        Star("kapsco", 17.708, -39.030, 2.39), Star("tausco", 16.598, -28.216, 2.82), Star("sigsco", 16.353, -25.593, 2.89),
        // Sagittarius
        Star("kausaus", 18.403, -34.385, 1.85, "Каус Австралис"), Star("nunki", 18.921, -26.297, 2.05, "Нунки"),
        Star("ascella", 19.044, -29.880, 2.60), Star("kausmed", 18.350, -29.828, 2.70), Star("kausbor", 18.466, -25.422, 2.81),
        Star("alnasl", 18.097, -30.424, 2.98), Star("phisgr", 18.761, -26.991, 3.17), Star("tausgr", 19.116, -27.671, 3.32),
        // Pegasus, Andromeda
        Star("markab", 23.079, 15.205, 2.48, "Маркаб"), Star("scheat", 23.063, 28.083, 2.42, "Шеат", RED),
        Star("algenib", 0.221, 15.184, 2.83, "Алгениб"), Star("alpheratz", 0.140, 29.091, 2.06, "Алферац"),
        Star("enif", 21.736, 9.875, 2.38, "Ениф", ORA), Star("homam", 22.691, 10.831, 3.40), Star("biham", 22.170, 6.198, 3.53),
        Star("mirach", 1.162, 35.621, 2.05, "Мирах", RED), Star("almach", 2.065, 42.330, 2.10, "Алмак", ORA),
        Star("delan", 0.656, 30.861, 3.27),
        // Perseus, Auriga, Aries, Cetus
        Star("mirfak", 3.405, 49.861, 1.79, "Мирфак", YEL), Star("algol", 3.136, 40.956, 2.12, "Алгол"),
        Star("zetper", 3.902, 31.884, 2.85), Star("epsper", 3.964, 40.010, 2.89), Star("delper", 3.715, 47.788, 3.01),
        Star("gamper", 3.080, 53.506, 2.93),
        Star("capella", 5.278, 45.998, 0.08, "Капела", YEL), Star("menkalinan", 5.992, 44.948, 1.90, "Менкалинан"),
        Star("mahasim", 5.995, 37.213, 2.65), Star("hassaleh", 4.950, 33.166, 2.69), Star("epsaur", 5.033, 43.823, 2.99),
        Star("hamal", 2.120, 23.462, 2.00, "Хамал", ORA), Star("sheratan", 1.911, 20.808, 2.64), Star("mesarthim", 1.892, 19.294, 3.88),
        Star("diphda", 0.727, -17.987, 2.04, "Дифда"), Star("menkar", 3.038, 4.090, 2.54, "Менкар", RED),
        Star("mira", 2.322, -2.978, 3.0, "Мира", RED),
        // Draco, Hercules, Ophiuchus
        Star("eltanin", 17.943, 51.489, 2.24, "Елтанин", ORA), Star("rastaban", 17.507, 52.301, 2.79),
        Star("xidra", 17.892, 56.873, 3.75), Star("nudra", 17.537, 55.18, 4.88), Star("deldra", 19.209, 67.661, 3.07),
        Star("zetdra", 17.146, 65.715, 3.17), Star("etadra", 16.400, 61.514, 2.74), Star("iotdra", 15.415, 58.966, 3.29),
        Star("thuban", 14.073, 64.376, 3.65, "Тубан"), Star("kapdra", 12.558, 69.788, 3.87), Star("lamdra", 11.523, 69.331, 3.84),
        Star("zether", 16.688, 31.603, 2.81), Star("etaher", 16.715, 38.922, 3.48), Star("pither", 17.251, 36.809, 3.16),
        Star("epsher", 17.005, 30.926, 3.92), Star("kornephoros", 16.504, 21.490, 2.77), Star("delher", 17.250, 24.839, 3.14),
        Star("rasalgethi", 17.244, 14.390, 3.1, "Расалгети", RED), Star("rasalhague", 17.582, 12.560, 2.08, "Расалхаг"),
        // Southern bright
        Star("fomalhaut", 22.961, -29.622, 1.16, "Фомалхаут"),
        Star("sadalsuud", 21.526, -5.571, 2.9), Star("sadalmelik", 22.096, -0.320, 2.95), Star("denebalgedi", 21.784, -16.127, 2.85)
    )

    val starById: Map<String, Star> = stars.associateBy { it.id }

    val constellations: List<Constellation> = listOf(
        Constellation("Голямата мечка", listOf("dubhe" to "merak", "merak" to "phecda", "phecda" to "megrez", "megrez" to "dubhe",
            "megrez" to "alioth", "alioth" to "mizar", "mizar" to "alkaid"), "megrez"),
        Constellation("Малката мечка", listOf("polaris" to "yildun", "yildun" to "epsumi", "epsumi" to "zetumi", "zetumi" to "kochab",
            "kochab" to "pherkad", "pherkad" to "etaumi", "etaumi" to "zetumi"), "zetumi"),
        Constellation("Касиопея", listOf("caph" to "schedar", "schedar" to "gamcas", "gamcas" to "ruchbah", "ruchbah" to "segin"), "gamcas"),
        Constellation("Цефей", listOf("alderamin" to "alfirk", "alfirk" to "errai", "errai" to "iotcep", "iotcep" to "zetcep",
            "zetcep" to "alderamin", "alfirk" to "iotcep"), "alfirk"),
        Constellation("Орион", listOf("betelgeuse" to "meissa", "meissa" to "bellatrix", "betelgeuse" to "alnitak", "bellatrix" to "mintaka",
            "mintaka" to "alnilam", "alnilam" to "alnitak", "alnitak" to "saiph", "mintaka" to "rigel"), "alnilam"),
        Constellation("Телец", listOf("aldebaran" to "epstau", "epstau" to "deltau", "deltau" to "gamtau", "aldebaran" to "zettau",
            "epstau" to "elnath"), "deltau"),
        Constellation("Близнаци", listOf("castor" to "mebsuta", "mebsuta" to "tejat", "pollux" to "wasat", "wasat" to "alhena",
            "castor" to "pollux"), "wasat"),
        Constellation("Голямото куче", listOf("mirzam" to "sirius", "sirius" to "wezen", "wezen" to "adhara", "wezen" to "aludra"), "wezen"),
        Constellation("Малкото куче", listOf("procyon" to "gomeisa"), "procyon"),
        Constellation("Лъв", listOf("regulus" to "etaleo", "etaleo" to "algieba", "algieba" to "adhafera", "adhafera" to "rasalas",
            "algieba" to "zosma", "zosma" to "denebola", "denebola" to "chertan", "chertan" to "regulus", "zosma" to "chertan"), "chertan"),
        Constellation("Воловар", listOf("arcturus" to "izar", "izar" to "delboo", "delboo" to "nekkar", "nekkar" to "seginus",
            "seginus" to "arcturus", "arcturus" to "muphrid"), "izar"),
        Constellation("Дева", listOf("spica" to "porrima", "porrima" to "delvir", "delvir" to "vindemiatrix", "spica" to "zetvir",
            "zetvir" to "delvir"), "porrima"),
        Constellation("Везни", listOf("zubeneschamali" to "zubenelgenubi"), "zubeneschamali"),
        Constellation("Гарван", listOf("gienahcrv" to "algorab", "algorab" to "kraz", "kraz" to "minkar", "minkar" to "gienahcrv"), "algorab"),
        Constellation("Лира", listOf("vega" to "zetlyr", "zetlyr" to "sheliak", "sheliak" to "sulafat", "sulafat" to "dellyr", "dellyr" to "zetlyr"), "sheliak"),
        Constellation("Лебед", listOf("deneb" to "sadr", "sadr" to "albireo", "delcyg" to "sadr", "sadr" to "gienahcyg"), "sadr"),
        Constellation("Орел", listOf("tarazed" to "altair", "altair" to "alshain"), "altair"),
        Constellation("Скорпион", listOf("acrab" to "dschubba", "dschubba" to "pisco", "dschubba" to "sigsco", "sigsco" to "antares",
            "antares" to "tausco", "tausco" to "epssco", "epssco" to "musco", "musco" to "sargas", "sargas" to "kapsco", "kapsco" to "shaula"), "antares"),
        Constellation("Стрелец", listOf("kausaus" to "alnasl", "alnasl" to "kausmed", "kausmed" to "kausaus", "kausmed" to "kausbor",
            "kausbor" to "phisgr", "phisgr" to "kausmed", "phisgr" to "nunki", "nunki" to "tausgr", "tausgr" to "ascella",
            "ascella" to "phisgr", "ascella" to "kausaus"), "phisgr"),
        Constellation("Пегас", listOf("markab" to "scheat", "scheat" to "alpheratz", "alpheratz" to "algenib", "algenib" to "markab",
            "markab" to "homam", "homam" to "biham", "biham" to "enif"), "markab"),
        Constellation("Андромеда", listOf("alpheratz" to "delan", "delan" to "mirach", "mirach" to "almach"), "mirach"),
        Constellation("Персей", listOf("gamper" to "mirfak", "mirfak" to "delper", "delper" to "epsper", "epsper" to "zetper",
            "mirfak" to "algol"), "mirfak"),
        Constellation("Колар", listOf("capella" to "menkalinan", "menkalinan" to "mahasim", "mahasim" to "elnath", "elnath" to "hassaleh",
            "hassaleh" to "epsaur", "epsaur" to "capella"), "hassaleh"),
        Constellation("Овен", listOf("hamal" to "sheratan", "sheratan" to "mesarthim"), "hamal"),
        Constellation("Дракон", listOf("rastaban" to "eltanin", "eltanin" to "xidra", "xidra" to "nudra", "nudra" to "rastaban",
            "xidra" to "deldra", "deldra" to "zetdra", "zetdra" to "etadra", "etadra" to "iotdra", "iotdra" to "thuban",
            "thuban" to "kapdra", "kapdra" to "lamdra"), "zetdra"),
        Constellation("Херкулес", listOf("zether" to "etaher", "etaher" to "pither", "pither" to "epsher", "epsher" to "zether",
            "zether" to "kornephoros", "epsher" to "delher", "delher" to "rasalgethi"), "zether")
    )

    val dsos: List<Dso> = listOf(
        Dso("M31", "Галактиката Андромеда", DsoType.GALAXY, 0.712, 41.27, 3.4, 178.0, "Андромеда",
            "Най-далечното нещо, което се вижда с просто око — 2,5 милиона светлинни години. В телескоп ярко ядро, а при тъмно небе и спътниците M32 и M110."),
        Dso("M33", "Галактиката Триъгълник", DsoType.GALAXY, 1.564, 30.66, 5.7, 70.0, "Триъгълник",
            "Голяма, но бледа спирала. Иска тъмно небе и малко увеличение — при градско осветление почти изчезва."),
        Dso("M45", "Плеядите", DsoType.OPEN, 3.783, 24.12, 1.6, 110.0, "Телец",
            "Седемте сестри — най-красивият разсеян куп. Най-добре се гледа с бинокъл или с най-малкото увеличение."),
        Dso("M42", "Мъглявината Орион", DsoType.NEBULA, 5.588, -5.39, 4.0, 85.0, "Орион",
            "Звездна ясла на 1300 светлинни години. В сърцето ѝ е Трапецът — четири млади звезди, които я осветяват."),
        Dso("M1", "Мъглявината Рак", DsoType.SNR, 5.576, 22.01, 8.4, 6.0, "Телец",
            "Останките от свръхнова, видяна от китайски астрономи през 1054 г. В центъра ѝ се върти пулсар 30 пъти в секунда."),
        Dso("M35", "M35", DsoType.OPEN, 6.148, 24.33, 5.3, 28.0, "Близнаци",
            "Богат куп в краката на Близнаците. До него се вижда бледото петънце на далечния NGC 2158."),
        Dso("M36", "M36", DsoType.OPEN, 5.602, 34.14, 6.3, 12.0, "Колар", "Компактен куп от млади горещи звезди — един от трите бисера на Колар."),
        Dso("M37", "M37", DsoType.OPEN, 5.873, 32.55, 6.2, 24.0, "Колар", "Най-богатият от трите купа в Колар — стотици звезди като разпилена захар."),
        Dso("M38", "M38", DsoType.OPEN, 5.478, 35.82, 7.4, 21.0, "Колар", "Куп с форма на кръст или буквата π — търси я с малко увеличение."),
        Dso("M41", "M41", DsoType.OPEN, 6.783, -20.76, 4.5, 38.0, "Голямото куче", "Ярък куп точно под Сириус, с оранжева звезда в средата."),
        Dso("M44", "Ясли (Кошерът)", DsoType.OPEN, 8.667, 19.67, 3.7, 95.0, "Рак",
            "Голям куп, видим и с просто око като мъгливо петно. В телескоп — рояк от пчели."),
        Dso("M67", "M67", DsoType.OPEN, 8.855, 11.81, 6.1, 30.0, "Рак", "Един от най-старите разсеяни купове — 4 милиарда години, почти колкото Слънцето."),
        Dso("M81", "Галактиката на Боде", DsoType.GALAXY, 9.926, 69.07, 6.9, 26.0, "Голямата мечка",
            "Красива спирала с ярко ядро. В същото зрително поле е и M82 — зрелищна двойка."),
        Dso("M82", "Галактиката Пура", DsoType.GALAXY, 9.931, 69.68, 8.4, 11.0, "Голямата мечка",
            "Виждаме я с ребро — тясна светла пура с тъмни прашни ивици. В нея се раждат звезди бясно."),
        Dso("M97", "Мъглявината Бухал", DsoType.PLANETARY, 11.248, 55.02, 9.9, 3.4, "Голямата мечка",
            "Бледа кръгла мъглявина с две тъмни „очи“. С OIII филтър е много по-добра."),
        Dso("M101", "Галактиката Перка", DsoType.GALAXY, 14.053, 54.35, 7.9, 29.0, "Голямата мечка",
            "Огромна спирала, гледана отгоре. Ниска повърхностна яркост — иска тъмно небе."),
        Dso("M51", "Галактиката Водовъртеж", DsoType.GALAXY, 13.498, 47.20, 8.4, 11.0, "Ловджийски кучета",
            "Класическата спирала, която „поглъща“ малък съсед. При тъмно небе спиралните ръкави се показват."),
        Dso("M63", "Галактиката Слънчоглед", DsoType.GALAXY, 13.264, 42.03, 8.6, 12.0, "Ловджийски кучета", "Овална галактика с ярко ядро и петнисти ръкави."),
        Dso("M64", "Галактиката Черното око", DsoType.GALAXY, 12.945, 21.68, 8.5, 10.0, "Косите на Вероника",
            "Тъмна прашна лента пред ядрото ѝ прилича на насинено око."),
        Dso("M65", "M65 (Лъвското трио)", DsoType.GALAXY, 11.316, 13.09, 9.3, 10.0, "Лъв",
            "Заедно с M66 и NGC 3628 образува Лъвското трио — три галактики в едно поле."),
        Dso("M66", "M66 (Лъвското трио)", DsoType.GALAXY, 11.337, 12.99, 8.9, 9.0, "Лъв", "Най-ярката от трите галактики в Лъвското трио."),
        Dso("M104", "Галактиката Сомбреро", DsoType.GALAXY, 12.666, -11.62, 8.0, 9.0, "Дева",
            "Прилича на мексиканска шапка — тъмна прашна ивица разрязва светлото ѝ тяло."),
        Dso("M87", "M87", DsoType.GALAXY, 12.514, 12.39, 8.6, 7.0, "Дева",
            "Гигантска елиптична галактика. В центъра ѝ е първата снимана черна дупка (2019 г.)."),
        Dso("M3", "M3", DsoType.GLOBULAR, 13.703, 28.38, 6.2, 18.0, "Ловджийски кучета", "Половин милион звезди в кълбо — с 200 мм се разлага до центъра."),
        Dso("M5", "M5", DsoType.GLOBULAR, 15.309, 2.08, 5.6, 23.0, "Змия", "Един от най-хубавите кълбовидни купове, малко сплескан."),
        Dso("M13", "Голямото кълбо в Херкулес", DsoType.GLOBULAR, 16.695, 36.46, 5.8, 20.0, "Херкулес",
            "Кралят на северните кълбовидни купове. Към него през 1974 г. е изпратено радио послание от Аресибо."),
        Dso("M92", "M92", DsoType.GLOBULAR, 17.285, 43.14, 6.4, 14.0, "Херкулес", "По-малкият брат на M13 — пренебрегван, а много красив."),
        Dso("M57", "Мъглявината Пръстен", DsoType.PLANETARY, 18.893, 33.03, 8.8, 1.4, "Лира",
            "Димен пръстен от умираща звезда. Малка е — сложи по-голямо увеличение (100×+)."),
        Dso("M27", "Мъглявината Гира", DsoType.PLANETARY, 19.994, 22.72, 7.5, 8.0, "Малка лисица",
            "Най-ярката планетарна мъглявина — форма на огризана ябълка или гира."),
        Dso("ALB", "Албирео — злато и сапфир", DsoType.DOUBLE, 19.512, 27.96, 3.1, 0.6, "Лебед",
            "Най-цветната двойна звезда: златиста и синя една до друга. Вижда се и при малко увеличение."),
        Dso("MIZ", "Мицар и Алкор", DsoType.DOUBLE, 13.399, 54.93, 2.3, 0.2, "Голямата мечка",
            "Тестът за зрение на древните. В телескоп самият Мицар се разделя на две звезди."),
        Dso("M8", "Мъглявината Лагуна", DsoType.NEBULA, 18.063, -24.38, 6.0, 90.0, "Стрелец", "Огромна светеща мъглявина с тъмен канал по средата. Ниско над юга."),
        Dso("M20", "Мъглявината Трилистник", DsoType.NEBULA, 18.043, -23.03, 6.3, 28.0, "Стрелец", "Мъглявина, разделена на три от тъмни прашни ленти."),
        Dso("M17", "Мъглявината Омега", DsoType.NEBULA, 18.346, -16.18, 6.0, 11.0, "Стрелец", "Ярка мъглявина с форма на лебед или цифрата 2."),
        Dso("M16", "Мъглявината Орел", DsoType.NEBULA, 18.313, -13.81, 6.4, 7.0, "Змия", "Тук са „Стълбовете на сътворението“ от снимката на Хъбъл."),
        Dso("M22", "M22", DsoType.GLOBULAR, 18.607, -23.90, 5.1, 32.0, "Стрелец", "Един от най-близките кълбовидни купове — едър и ярък."),
        Dso("M11", "Дивата патица", DsoType.OPEN, 18.851, -6.27, 5.8, 14.0, "Щит", "Гъст куп с формата на ято летящи патици."),
        Dso("M15", "M15", DsoType.GLOBULAR, 21.500, 12.17, 6.2, 18.0, "Пегас", "Много плътно ядро — едно от най-гъстите места в Галактиката."),
        Dso("M2", "M2", DsoType.GLOBULAR, 21.558, -0.82, 6.5, 16.0, "Водолей", "Голям ярък кълбовиден куп на 37 000 светлинни години."),
        Dso("DC", "Двойният куп в Персей", DsoType.OPEN, 2.333, 57.14, 4.3, 60.0, "Персей",
            "Два ярки купа един до друг — гледка, която спира дъха при малко увеличение."),
        Dso("NAN", "Мъглявината Северна Америка", DsoType.NEBULA, 20.98, 44.33, 4.0, 120.0, "Лебед",
            "Голяма като континента на картата. Вижда се само на тъмно и с широко поле или бинокъл."),
        Dso("M39", "M39", DsoType.OPEN, 21.53, 48.43, 4.6, 32.0, "Лебед", "Разреден, ярък триъгълен куп в Млечния път."),
        Dso("BSB", "Синята снежна топка", DsoType.PLANETARY, 23.43, 42.54, 8.6, 0.5, "Андромеда", "Малък синкав диск — изглежда като планета. Увеличение 150×+."),
        Dso("OWL", "Купът Бухал (ET)", DsoType.OPEN, 1.32, 58.29, 6.4, 13.0, "Касиопея", "Две ярки звезди като очи и разперени криле — прилича на ET."),
        Dso("M52", "M52", DsoType.OPEN, 23.40, 61.59, 7.3, 13.0, "Касиопея", "Богат куп в Млечния път на Касиопея."),
        Dso("M34", "M34", DsoType.OPEN, 2.70, 42.78, 5.5, 35.0, "Персей", "Голям ярък куп — хубав в бинокъл и с малко увеличение."),
        Dso("M46", "M46", DsoType.OPEN, 7.696, -14.81, 6.1, 27.0, "Кърма", "Богат куп, в който „плува“ малка планетарна мъглявина NGC 2438."),
        Dso("M47", "M47", DsoType.OPEN, 7.61, -14.49, 4.2, 30.0, "Кърма", "Ярки разпилени звезди точно до M46."),
        Dso("M48", "M48", DsoType.OPEN, 8.229, -5.80, 5.5, 54.0, "Хидра", "Голям куп, хубав при малко увеличение."),
        Dso("M78", "M78", DsoType.NEBULA, 5.778, 0.08, 8.3, 8.0, "Орион", "Отражателна мъглявина като малка комета — над пояса на Орион."),
        Dso("ESK", "Мъглявината Ескимос", DsoType.PLANETARY, 7.486, 20.91, 9.2, 0.8, "Близнаци", "Светло лице в качулка от газ. Сложи 150×+."),
        Dso("M4", "M4", DsoType.GLOBULAR, 16.393, -26.53, 5.6, 36.0, "Скорпион", "Близо до Антарес. Разреден куп с ярка линия звезди през средата."),
        Dso("M6", "Купът Пеперуда", DsoType.OPEN, 17.668, -32.25, 4.2, 25.0, "Скорпион", "Куп с формата на пеперуда, ниско на юг през лятото."),
        Dso("M7", "Купът на Птолемей", DsoType.OPEN, 17.898, -34.79, 3.3, 80.0, "Скорпион", "Описан още от Птолемей. Огромен — гледай с бинокъл."),
        Dso("M71", "M71", DsoType.GLOBULAR, 19.896, 18.78, 8.2, 7.0, "Стрела", "Разреден куп — дълго е смятан за разсеян."),
        Dso("M10", "M10", DsoType.GLOBULAR, 16.952, -4.10, 6.6, 20.0, "Змиеносец", "Ярък кълбовиден куп, двойка с близкия M12."),
        Dso("M12", "M12", DsoType.GLOBULAR, 16.787, -1.95, 6.7, 16.0, "Змиеносец", "По-разреден от M10 — двамата се гледат заедно."),
        Dso("VEIL", "Мъглявината Воал", DsoType.SNR, 20.94, 31.0, 7.0, 180.0, "Лебед",
            "Тънки нишки от взрив на звезда отпреди 10 000 години. С OIII филтър е невероятна."),
        Dso("M76", "Малката гира", DsoType.PLANETARY, 1.705, 51.58, 10.1, 2.7, "Персей", "Най-бледият обект в каталога на Месие — предизвикателство."),
        Dso("M77", "M77", DsoType.GALAXY, 2.712, -0.01, 8.9, 7.0, "Кит", "Активна галактика с ярко ядро — сейфертова галактика."),
        Dso("M74", "M74", DsoType.GALAXY, 1.611, 15.78, 9.4, 10.0, "Риби", "„Фантомът“ — бледа спирала, видима само при тъмно небе.")
    )
}
