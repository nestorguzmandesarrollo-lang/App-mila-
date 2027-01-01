package com.example.bible

import java.util.Locale

data class ConcordanceBiblicalDefinition(
  val wordDisplay: String,
  val occurrenceCount: Int,
  val description: String,
  val originalRootLine: String? = null,
  val isFromDictionary: Boolean = true,
)

object ConcordanceDictionary {
  private data class DictionaryEntry(
    val description: String,
    val originalRootLine: String? = null,
  )

  private val CURATED_ENTRIES: Map<String, DictionaryEntry> =
    mapOf(
      "amor" to
        DictionaryEntry(
          description =
            "En la Escritura describe la entrega voluntaria, fiel y misericordiosa de Dios hacia la humanidad, y el mandamiento supremo que une al creyente con Dios y con su prójimo por encima de todo interés propio.",
          originalRootLine = "Hebreo áhab / jésed · Griego agápē (ἀγάπη): amor incondicional y abnegado.",
        ),
      "fe" to
        DictionaryEntry(
          description =
            "Convicción firme y confianza activa en Dios, en su carácter y en sus promesas, aun cuando no se ven de inmediato. Es el medio por el cual el creyente recibe salvación y camina en obediencia.",
          originalRootLine = "Hebreo emunáh (אֱמוּנָה) · Griego pístis (πίστις): fidelidad, firmeza y confianza plena.",
        ),
      "paz" to
        DictionaryEntry(
          description =
            "Más que ausencia de conflicto, en la Biblia significa bienestar integral, reconciliación con Dios por medio de Cristo y serenidad interior guardada por su presencia aun en medio de pruebas.",
          originalRootLine = "Hebreo shalóm (שָׁלוֹם) · Griego eirēnē (εἰρήνη): plenitud, integridad y armonía.",
        ),
      "gracia" to
        DictionaryEntry(
          description =
            "Favor inmerecido, bondad gratuita y ayuda capacitadora que Dios concede al ser humano sin mérito previo, otorgando perdón, salvación y fortaleza en la debilidad.",
          originalRootLine = "Hebreo jén (חֵן) · Griego cháris (χάρις): favor gratuito, dádiva y bendición.",
        ),
      "esperanza" to
        DictionaryEntry(
          description =
            "Expectativa segura y gozosa puesta en el cumplimiento fiel de las promesas de Dios y en la vida eterna en Cristo, que sostiene el alma frente a la aflicción.",
          originalRootLine = "Hebreo tiqvah (תִּקְוָה) · Griego elpís (ἐλπίς): expectación confiada y firme.",
        ),
      "corazon" to
        DictionaryEntry(
          description =
            "En el lenguaje bíblico representa el centro interior de la persona: el asiento de los pensamientos, afectos, decisiones morales y la devoción sincera delante de Dios.",
          originalRootLine = "Hebreo leb / lebab (לֵב) · Griego kardía (καρδία): centro vital, mente y voluntad.",
        ),
      "espiritu" to
        DictionaryEntry(
          description =
            "Designa al Espíritu Santo de Dios, quien inspira la Escritura, da nueva vida, consuela y produce fruto espiritual; también al aliento y dimensión espiritual del ser humano.",
          originalRootLine = "Hebreo rúaj (רוּחַ) · Griego pneûma (πνεῦμα): aliento, viento y presencia divina.",
        ),
      "salvacion" to
        DictionaryEntry(
          description =
            "Liberación del pecado, del juicio y de la muerte otorgada por Dios mediante la obra redentora de Jesucristo, trayendo vida nueva, rescate y seguridad eterna.",
          originalRootLine = "Hebreo yeshuáh (יְשׁוּעָה) · Griego sōtēría (σωτηρία): rescate, liberación y preservación.",
        ),
      "justicia" to
        DictionaryEntry(
          description =
            "Rectitud moral conforme al carácter santo de Dios y estado de quien ha sido declarado justo por la fe en Cristo, manifestado también en trato recto y compasivo hacia el prójimo.",
          originalRootLine = "Hebreo tsedáqah (צְדָקָה) · Griego dikaiosýnē (δικαιοσύνη): rectitud y equidad divina.",
        ),
      "misericordia" to
        DictionaryEntry(
          description =
            "Compasión tierna y amor leal de Dios que acude en auxilio del necesitado y perdona al que se arrepiente, llamando al creyente a mostrar la misma compasión.",
          originalRootLine = "Hebreo rájám / jésed · Griego éleos (ἔλεος): compasión entrañable y lealtad.",
        ),
      "oracion" to
        DictionaryEntry(
          description =
            "Comunicación confiada y reverente con Dios mediante adoración, confesión, gratitud y súplica, sostenida por la certeza de que el Padre escucha a quienes le invocan de corazón.",
          originalRootLine = "Hebreo tefiláh (תְּפִלָּה) · Griego proseuchē (προσευχή): ruego y comunión con Dios.",
        ),
      "alabanza" to
        DictionaryEntry(
          description =
            "Expresión gozosa de adoración, gratitud y exaltación a Dios por quién es Él y por sus obras maravillosas, tanto en el cántico congregacional como en la vida diaria.",
          originalRootLine = "Hebreo tehiláh (תְּהִלָּה) · Griego épainos (ἔπαινος): gloria, canto y exaltación.",
        ),
      "fortaleza" to
        DictionaryEntry(
          description =
            "Vigor, refugio y poder espiritual que provienen directamente de Dios para sostener al creyente cansado o atribulado y hacerlo firme en la prueba.",
          originalRootLine = "Hebreo oz / maóz (עֹז) · Griego dýnamis / ischýs: vigor y refugio inexpugnable.",
        ),
      "sabiduria" to
        DictionaryEntry(
          description =
            "Comprensión práctica y espiritual que nace del temor reverente de Dios y guía al creyente a vivir con discernimiento, prudencia y rectitud conforme a su Palabra.",
          originalRootLine = "Hebreo jokmáh (חָכְמָה) · Griego sophía (σοφία): destreza moral y discernimiento.",
        ),
      "luz" to
        DictionaryEntry(
          description =
            "Símbolo de la presencia, santidad, verdad y guía de Dios que disipa las tinieblas del error y del pecado; Cristo se revela como la Luz del mundo que da vida.",
          originalRootLine = "Hebreo or (אוֹר) · Griego phōs (φῶς): resplandor, claridad y revelación.",
        ),
      "verdad" to
        DictionaryEntry(
          description =
            "Fidelidad inmutable de Dios, realidad revelada en su Palabra y plenitud manifestada en Jesucristo, quien libera al creyente del engaño espiritual.",
          originalRootLine = "Hebreo emét (אֱמֶת) · Griego alētheia (ἀλήθεια): firmeza, autenticidad y certeza.",
        ),
      "camino" to
        DictionaryEntry(
          description =
            "Senda de vida, conducta y comunión delante de Dios; en el Nuevo Testamento identifica a Jesucristo mismo como el único acceso vivo hacia el Padre.",
          originalRootLine = "Hebreo dérek (דֶּרֶךְ) · Griego hodós (ὁδός): ruta, conducta y dirección espiritual.",
        ),
      "vida" to
        DictionaryEntry(
          description =
            "Tanto la existencia física sostenida por el Creador como la vida espiritual plena y eterna que se recibe al conocer y permanecer en Jesucristo.",
          originalRootLine = "Hebreo jayím (חַיִּים) · Griego zōē (ζωή): plenitud vital y comunión eterna.",
        ),
      "perdon" to
        DictionaryEntry(
          description =
            "Acto misericordioso por el cual Dios remite la culpa y cancela la deuda del pecado mediante Cristo, restaurando la comunión e impulsando a perdonar a otros.",
          originalRootLine = "Hebreo selijáh (סְלִיחָה) · Griego áphesis (ἄφεσις): remisión y liberación de deuda.",
        ),
      "gozo" to
        DictionaryEntry(
          description =
            "Alegría profunda y estable producida por el Espíritu Santo al saberse amado y salvo por Dios, capaz de permanecer aun en circunstancias adversas.",
          originalRootLine = "Hebreo simjáh (שִׂמְחָה) · Griego chará (χαρά): regocijo espiritual profundo.",
        ),
      "temor" to
        DictionaryEntry(
          description =
            "En referencia a Dios, indica reverencia profunda, asombro y obediencia amorosa que es principio de la sabiduría; frente al peligro, es el miedo del cual el Señor libra.",
          originalRootLine = "Hebreo yiráh (יִרְאָה) · Griego phóbos (φόβος): reverencia santa o inquietud humana.",
        ),
      "confianza" to
        DictionaryEntry(
          description =
            "Seguridad serena y entrega sin reservas en las manos del Señor, sabiendo que Él es fiel, bueno y soberano sobre todo camino.",
          originalRootLine = "Hebreo bitajón (בִּטָּחוֹן) · Griego parrēsía / peithō: seguridad firme y refugio.",
        ),
      "fidelidad" to
        DictionaryEntry(
          description =
            "Constancia inquebrantable de Dios en cumplir cada promesa y lealtad perseverante del creyente hacia Él en toda estación de la vida.",
          originalRootLine = "Hebreo emunáh (אֱמוּנָה) · Griego pístis (πίστις): firmeza, lealtad y constancia.",
        ),
      "palabra" to
        DictionaryEntry(
          description =
            "Mensaje revelado e inspirado por Dios en las Sagradas Escrituras, lámpara para el camino del creyente y medio vivo por el cual nace y crece la fe.",
          originalRootLine = "Hebreo dabar (דָּבָר) · Griego lógos / rhēma: mensaje vivo y decreto divino.",
        ),
      "reino" to
        DictionaryEntry(
          description =
            "Soberanía y gobierno real de Dios sobre toda la creación y sobre el corazón de quienes reciben a Cristo, caracterizado por justicia, paz y gozo en el Espíritu.",
          originalRootLine = "Hebreo malkút (מַלְכוּת) · Griego basileía (βασιλεία): gobierno y dominio de Dios.",
        ),
      "cristo" to
        DictionaryEntry(
          description =
            "Título mesiánico de Jesús que significa «el Ungido»; reconoce su misión como Salvador prometido, Rey eterno, Sacerdote fiel y Profeta enviado por el Padre.",
          originalRootLine = "Hebreo Mashíaj (מָשִׁיחַ) · Griego Christós (Χριστός): el Ungido del Señor.",
        ),
      "jesus" to
        DictionaryEntry(
          description =
            "Nombre del Hijo de Dios encarnado, que significa «Jehová salva»; centro de toda la Escritura, Salvador del mundo, Buen Pastor y Señor resucitado.",
          originalRootLine = "Hebreo Yeshúa (יֵשׁוּעַ) · Griego Iēsoûs (Ἰησοῦς): el Señor es salvación.",
        ),
      "dios" to
        DictionaryEntry(
          description =
            "El Creador supremo, eterno, santo y todopoderoso de todo cuanto existe, Padre amoroso que se revela en su Palabra y en la persona de Jesucristo.",
          originalRootLine = "Hebreo Elohím / El (אֱלֹהִים) · Griego Theós (Θεός): el Todopoderoso y Creador.",
        ),
      "senor" to
        DictionaryEntry(
          description =
            "Título de autoridad suprema y soberanía atribuido a Dios y a Jesucristo, reconociendo su dominio amoroso sobre la vida del creyente y sobre toda la historia.",
          originalRootLine = "Hebreo Adonái (אֲדֹנָי) · Griego Kýrios (Κύριος): Soberano y dueño absoluto.",
        ),
      "jehova" to
        DictionaryEntry(
          description =
            "Nombre personal del Dios del pacto en el Antiguo Testamento, que proclama su existencia eterna, su santidad inmutable y su cercanía fiel con su pueblo.",
          originalRootLine = "Hebreo YHWH (יהוה): «Yo soy el que soy», el Dios eterno y fiel al pacto.",
        ),
      "padre" to
        DictionaryEntry(
          description =
            "Revela la relación íntima, protectora y generosa de Dios hacia su Hijo Jesucristo y hacia todos los creyentes adoptados como hijos por medio de la fe.",
          originalRootLine = "Hebreo ab / Arameo abbá (אַבָּא) · Griego patēr (πατήρ): progenitor y protector amoroso.",
        ),
      "hijo" to
        DictionaryEntry(
          description =
            "Identifica especialmente a Jesucristo como el Hijo eterno de Dios, y por adopción espiritual a quienes creen en su nombre y siguen la guía del Espíritu.",
          originalRootLine = "Hebreo ben (בֵּן) · Griego hyiós (υἱός): descendiente, heredero y representante.",
        ),
      "santo" to
        DictionaryEntry(
          description =
            "Apartado del mal, puro y consagrado plenamente a Dios; expresa tanto la perfección moral incomparable del Señor como el llamado del creyente a vivir para Él.",
          originalRootLine = "Hebreo qadósh (קָדוֹשׁ) · Griego hágios (ἅγιος): apartado y consagrado a Dios.",
        ),
      "promesa" to
        DictionaryEntry(
          description =
            "Compromiso solemne y seguro que Dios empeña en su Palabra, garantizado por su fidelidad inmutable y cumplido plenamente en Cristo Jesús.",
          originalRootLine = "Hebreo dabar · Griego epangelía (ἐπαγγελία): anuncio fiel y compromiso divino.",
        ),
      "bendicion" to
        DictionaryEntry(
          description =
            "Dádiva espiritual o material que proviene de la bondad de Dios para bien de su pueblo, y también la alabanza agradecida con la que el creyente exalta al Señor.",
          originalRootLine = "Hebreo berakáh (בְּרָכָה) · Griego eulogía (εὐλογία): favor, bien y alabanza.",
        ),
      "pecado" to
        DictionaryEntry(
          description =
            "Desviación voluntaria o involuntaria de la voluntad santa de Dios, errar al blanco espiritual; la Escritura enseña que solo la gracia y sangre de Cristo lo perdonan y limpian.",
          originalRootLine = "Hebreo jattát (חַטָּאת) · Griego hamartía (ἁμαρτία): errar al blanco o transgredir.",
        ),
      "gloria" to
        DictionaryEntry(
          description =
            "Majestad resplandeciente, peso moral y honor supremo que pertenecen exclusivamente a Dios, visibles en la creación, en Cristo y en la esperanza futura de sus hijos.",
          originalRootLine = "Hebreo kabód (כָּבוֹד) · Griego dóxa (δόξα): peso, esplendor y honor divino.",
        ),
      "cielo" to
        DictionaryEntry(
          description =
            "Designa tanto la bóveda celeste creada por Dios como la morada espiritual de su trono, desde donde reina, escucha la oración y prepara hogar eterno.",
          originalRootLine = "Hebreo shamáyim (שָׁמַיִם) · Griego ouranós (οὐρανός): las alturas y morada divina.",
        ),
      "alma" to
        DictionaryEntry(
          description =
            "La persona entera en su vitalidad, emociones, anhelos profundos y sed espiritual delante de su Creador.",
          originalRootLine = "Hebreo néfesh (נֶפֶשׁ) · Griego psychē (ψυχή): ser viviente, aliento y vida interior.",
        ),
      "ley" to
        DictionaryEntry(
          description =
            "Instrucción santa y enseñanza revelada por Dios para guiar la conducta de su pueblo, mostrar su justicia y señalar hacia Cristo como su cumplimiento.",
          originalRootLine = "Hebreo toráh (תּוֹרָה) · Griego nómos (νόμος): instrucción, dirección y norma divina.",
        ),
      "escritura" to
        DictionaryEntry(
          description =
            "El conjunto de los libros sagrados inspirados por Dios, útiles para enseñar, corregir, dar sabiduría para la salvación y equipar al creyente para toda buena obra.",
          originalRootLine = "Hebreo katúb · Griego graphē (γραφή): texto sagrado inspirado por Dios.",
        ),
      "evangelio" to
        DictionaryEntry(
          description =
            "La buena noticia de salvación en Jesucristo —su vida, muerte por nuestros pecados y resurrección—, que es poder de Dios para todo aquel que cree.",
          originalRootLine = "Hebreo besoráh · Griego euangélion (εὐαγγέλιον): buena nueva de victoria y gracia.",
        ),
      "nombre" to
        DictionaryEntry(
          description =
            "En el pensamiento bíblico representa el carácter, la autoridad y la presencia misma de quien lo porta; invocar el nombre del Señor es acudir a Él con fe.",
          originalRootLine = "Hebreo shem (שֵׁם) · Griego ónoma (ὄνομα): reputación, carácter y autoridad.",
        ),
      "poder" to
        DictionaryEntry(
          description =
            "Capacidad soberana e irresistible de Dios para crear, salvar, transformar vidas y perfeccionar su obra aun en medio de la debilidad humana.",
          originalRootLine = "Hebreo kóaj / geburáh · Griego dýnamis (δύναμις): potencia viva y eficacia divina.",
        ),
      "victoria" to
        DictionaryEntry(
          description =
            "Triunfo espiritual otorgado por Dios sobre el pecado, el temor y el mundo mediante la fe en Jesucristo, quien ya venció.",
          originalRootLine = "Hebreo nétsaj · Griego níkē (νίκη): triunfo definitivo y superación.",
        ),
      "debilidad" to
        DictionaryEntry(
          description =
            "Fragilidad física, emocional o espiritual que recuerda al ser humano su dependencia total de Dios, convirtiéndose en escenario donde brilla la gracia de Cristo.",
          originalRootLine = "Griego asthéneia (ἀσθένεια): falta de fuerza propia que recibe poder divino.",
        ),
      "angustia" to
        DictionaryEntry(
          description =
            "Opresión interior o estrechez provocada por crisis, dolor o temor; en la Biblia es ocasión para clamar al Señor, quien escucha y ensancha el corazón.",
          originalRootLine = "Hebreo tsaráh (צָרָה) · Griego thlîpsis / stenochōría: estrechez y apremio.",
        ),
      "tribulacion" to
        DictionaryEntry(
          description =
            "Prueba intensa o presión externa que atraviesa el creyente en un mundo caído, usada por Dios para formar paciencia, carácter firme y esperanza probada.",
          originalRootLine = "Griego thlîpsis (θλῖψις): presión profunda que prueba y refina la fe.",
        ),
      "descanso" to
        DictionaryEntry(
          description =
            "Reposo del alma y alivio de las cargas que Jesucristo ofrece a quienes acuden a Él con fe, confiando en su cuidado soberano.",
          originalRootLine = "Hebreo menujáh (מְנוּחָה) · Griego anápausis (ἀνάπαυσις): quietud y alivio del alma.",
        ),
      "pastor" to
        DictionaryEntry(
          description =
            "Figura bíblica del cuidado tierno, provisión, guía y defensa de Dios por los suyos, cumplida perfectamente en Jesucristo, el Buen Pastor que da su vida por las ovejas.",
          originalRootLine = "Hebreo roéh (רֹעֶה) · Griego poimēn (ποιμήν): cuidador y guía del rebaño.",
        ),
      "paciencia" to
        DictionaryEntry(
          description =
            "Perseverancia serena ante las pruebas y longanimidad benigna con las faltas ajenas, fruto directo del Espíritu Santo en el carácter del creyente.",
          originalRootLine = "Griego hypomonē / makrothymía: resistencia firme y ánimo largo ante la prueba.",
        ),
      "mansedumbre" to
        DictionaryEntry(
          description =
            "Fuerza espiritual bajo control, trato apacible y disposición humilde que responde sin orgullo ni violencia, reflejando el carácter de Cristo.",
          originalRootLine = "Hebreo anaváh · Griego praýtēs (πραΰτης): fortaleza serena y humilde.",
        ),
      "bondad" to
        DictionaryEntry(
          description =
            "Rectitud generosa y disposición activa a hacer el bien a otros, reflejo de la naturaleza buena y compasiva de Dios.",
          originalRootLine = "Hebreo tob (טוֹב) · Griego agathōsýnē (ἀγαθωσύνη): excelencia moral generosa.",
        ),
      "benignidad" to
        DictionaryEntry(
          description =
            "Amabilidad sincera, ternura y trato compasivo hacia el prójimo, fruto del Espíritu que suaviza las relaciones en la familia y en la iglesia.",
          originalRootLine = "Griego chrēstótēs (χρηστότης): dulzura servicial y bondad en el trato.",
        ),
      "templanza" to
        DictionaryEntry(
          description =
            "Dominio propio y equilibrio espiritual gobernado por el Espíritu Santo sobre los impulsos, palabras y deseos del corazón.",
          originalRootLine = "Griego enkráteia (ἐγκράτεια): fuerza interior y gobierno de sí mismo.",
        ),
      "humildad" to
        DictionaryEntry(
          description =
            "Actitud sencilla y reverente que reconoce la grandeza de Dios y estima a los demás sin altivez, camino que el Señor honra y levanta.",
          originalRootLine = "Hebreo anaváh · Griego tapeinophrosýnē: bajeza voluntaria y mansedumbre.",
        ),
      "arrepentimiento" to
        DictionaryEntry(
          description =
            "Cambio profundo de mente, corazón y rumbo que se aparta del pecado para volverse a Dios con fe y recibir su perdón y restauración.",
          originalRootLine = "Hebreo teshubáh · Griego metánoia (μετάνοια): cambio de mentalidad y retorno a Dios.",
        ),
      "fruto" to
        DictionaryEntry(
          description =
            "Resultado visible y natural de una vida unida a Cristo, manifestado en virtudes espirituales como amor, gozo, paz, paciencia y buenas obras.",
          originalRootLine = "Hebreo perí (פְּרִי) · Griego karpós (καρπός): producto vivo de la comunión con Dios.",
        ),
      "cruz" to
        DictionaryEntry(
          description =
            "Instrumento de sacrificio en el que Cristo cargó nuestros pecados por amor y símbolo del discipulado que muere al yo para vivir para Dios.",
          originalRootLine = "Griego staurós (σταυρός): madero de redención y entrega total.",
        ),
      "iglesia" to
        DictionaryEntry(
          description =
            "Asamblea y familia espiritual de todos los redimidos por Cristo, cuerpo vivo llamado a adorar a Dios, edificarse en amor y anunciar el evangelio.",
          originalRootLine = "Griego ekklēsía (ἐκκλησία): asamblea convocada por el llamado de Dios.",
        ),
      "casa" to
        DictionaryEntry(
          description =
            "Tanto el hogar y la familia bajo la bendición del Señor como el templo y morada espiritual edificada por Dios cuando Él ocupa el primer lugar.",
          originalRootLine = "Hebreo báyit (בַּיִת) · Griego oîkos (οἶκος): morada, familia y linaje.",
        ),
      "roca" to
        DictionaryEntry(
          description =
            "Metáfora bíblica de la estabilidad inamovible, protección eterna y fidelidad segura de Dios y de la Palabra de Cristo como cimiento firme.",
          originalRootLine = "Hebreo tsur / séla · Griego pétra (πέτρα): peña firme e inconmovible.",
        ),
      "escudo" to
        DictionaryEntry(
          description =
            "Imagen de la defensa personal con la que el Señor protege al creyente y de la fe que apaga los ataques del desaliento y de la tentación.",
          originalRootLine = "Hebreo maguén (מָגֵן) · Griego thyreós (θυρεός): defensa y cobertura protectora.",
        ),
      "lampara" to
        DictionaryEntry(
          description =
            "Imagen de la Palabra de Dios que ilumina paso a paso las decisiones diarias del creyente para que no tropiece en la oscuridad.",
          originalRootLine = "Hebreo ner (נֵר) · Griego lýchnos (λύχνος): lumbrera cercana para la senda.",
        ),
      "socorro" to
        DictionaryEntry(
          description =
            "Auxilio oportuno, rescate pronto y ayuda eficaz que viene de Dios en el momento exacto de necesidad o vulnerabilidad.",
          originalRootLine = "Hebreo ézer (עֵזֶר) · Griego boētheia (βοήθεια): auxilio pronto y eficaz.",
        ),
      "amparo" to
        DictionaryEntry(
          description =
            "Refugio seguro y abrigo protector que Dios ofrece bajo sus alas en tiempos de tormenta, incertidumbre o aflicción.",
          originalRootLine = "Hebreo majaséh (מַחֲסֶה): lugar de refugio y resguardo seguro.",
        ),
      "redentor" to
        DictionaryEntry(
          description =
            "Aquel que paga el rescate para liberar al cautivo; en la Escritura señala a Dios y a Cristo, quien nos compró con su propia vida.",
          originalRootLine = "Hebreo goél (גֹּאֵל) · Griego lytrōtēs: pariente cercano que rescata.",
        ),
      "hermano" to
        DictionaryEntry(
          description =
            "Expresión de cercanía familiar y solidaridad espiritual entre quienes comparten la misma fe en Cristo y se acompañan en amor.",
          originalRootLine = "Hebreo aj (אָח) · Griego adelphós (ἀδελφός): vínculo fraterno en la fe.",
        ),
      "amigo" to
        DictionaryEntry(
          description =
            "Compañero leal que ama en todo tiempo y refleja la amistad fiel de Jesús, quien llamó amigos a sus discípulos.",
          originalRootLine = "Hebreo réa · Griego phílos (φίλος): compañero afectuoso y leal.",
        ),
      "servir" to
        DictionaryEntry(
          description =
            "Entrega voluntaria en adoración a Dios y en ayuda humilde al prójimo, siguiendo el ejemplo de Cristo, quien vino para servir.",
          originalRootLine = "Hebreo abád · Griego diakonéō / douleúō: servicio fiel y ministración.",
        ),
      "gracias" to
        DictionaryEntry(
          description =
            "Reconocimiento alegre y humilde de que toda buena dádiva desciende de Dios, actitud constante que fortalece la fe en toda circunstancia.",
          originalRootLine = "Hebreo todáh · Griego eucharistía (εὐχαριστία): acción de gracias y gratitud.",
        ),
      "sabio" to
        DictionaryEntry(
          description =
            "Persona que escucha la corrección, edifica su vida sobre la Palabra de Cristo y obra con temor de Dios y prudencia.",
          originalRootLine = "Hebreo jakám (חָכָם) · Griego sophós (σοφός): entendido y prudente en Dios.",
        ),
      "mente" to
        DictionaryEntry(
          description =
            "Facultad de pensamiento y entendimiento que el creyente consagra a Dios para ser renovado por su Palabra y discernir su buena voluntad.",
          originalRootLine = "Hebreo leb · Griego noûs / diánoia: entendimiento renovado por la verdad.",
        ),
      "fuerzas" to
        DictionaryEntry(
          description =
            "Energía renovada física y espiritualmente que Dios infunde como alas de águila a quienes esperan en Él con paciencia.",
          originalRootLine = "Hebreo kóaj (כֹּחַ) · Griego ischýs (ἰσχύς): vigor renovado por el Señor.",
        ),
      "tierras" to
        DictionaryEntry(
          description =
            "Ámbito de la creación y morada de las naciones donde Dios manifiesta su soberanía, su gloria y su propósito redentor.",
          originalRootLine = "Hebreo érets (אֶרֶץ) · Griego gē (γῆ): suelo y creación bajo el dominio de Dios.",
        ),
      "tierra" to
        DictionaryEntry(
          description =
            "La creación formada por Dios y escenario de la historia humana, llamada a llenarse del conocimiento de la gloria del Señor.",
          originalRootLine = "Hebreo érets (אֶרֶץ) · Griego gē (γῆ): mundo creado y heredad prometida.",
        ),
      "buscar" to
        DictionaryEntry(
          description =
            "Acudir a Dios con anhelo sincero mediante la oración y su Palabra, con la promesa de que todo el que busca de corazón le halla.",
          originalRootLine = "Hebreo baqásh / darash · Griego zēteō (ζητέω): procurar con diligencia y fe.",
        ),
      "creer" to
        DictionaryEntry(
          description =
            "Depositar la confianza del corazón en Dios y en la obra salvadora de Jesucristo, recibiendo vida nueva y seguridad en sus promesas.",
          originalRootLine = "Hebreo amán (אָמַן) · Griego pisteúō (πιστεύω): apoyarse firmemente y confiar.",
        ),
      "amar" to
        DictionaryEntry(
          description =
            "Responder al amor primero de Dios entregándose con fidelidad, ternura y servicio hacia Él y hacia quienes nos rodean.",
          originalRootLine = "Hebreo aháb · Griego agapáō (ἀγαπάω): querer el bien supremo del otro.",
        ),
      "orar" to
        DictionaryEntry(
          description =
            "Hablar con Dios con sencillez y perseverancia en todo lugar, entregándole nuestras cargas y recibiendo su paz.",
          originalRootLine = "Hebreo palál · Griego proseúchomai: elevar súplica y comunión al Padre.",
        ),
      "esperar" to
        DictionaryEntry(
          description =
            "Aguardar activamente el tiempo y la intervención de Dios sin desmayar, con el corazón fortalecido en su fidelidad.",
          originalRootLine = "Hebreo qaváh (קָוָה) · Griego apokaradokía: aguardar con expectación firme.",
        ),
      "guardar" to
        DictionaryEntry(
          description =
            "Atesorar la Palabra de Dios en el corazón y custodiar los pensamientos con cuidado, sabiendo que el Señor mismo guarda al creyente.",
          originalRootLine = "Hebreo shamár (שָׁמַר) · Griego tēréō / phylássō: custodiar y preservar fielmente.",
        ),
      "sanar" to
        DictionaryEntry(
          description =
            "Restauración física, emocional o espiritual obrada por el Señor, quien venda las heridas del corazón y perdona nuestras iniquidades.",
          originalRootLine = "Hebreo rafa (רָפָא) · Griego iáomai / sōzō: restaurar integridad y salud.",
        ),
      "enviar" to
        DictionaryEntry(
          description =
            "Misión encomendada por Dios —como el Padre envió al Hijo y el Hijo a sus discípulos— para llevar luz, paz y salvación.",
          originalRootLine = "Hebreo shaláj · Griego apostéllō / pémpō: comisionar con propósito divino.",
        ),
      "bendecir" to
        DictionaryEntry(
          description =
            "Invocar o derramar el bien de Dios sobre alguien, o bien agradecer y glorificar al Señor con todo el alma por sus beneficios.",
          originalRootLine = "Hebreo barák (בָּרַךְ) · Griego eulogéō: conferir bien o alabar con reverencia.",
        ),
      "camina" to
        DictionaryEntry(
          description =
            "Manera práctica de vivir cada día delante de Dios, andando por fe, en luz y en obediencia junto a Cristo.",
          originalRootLine = "Hebreo halák (הָלַךְ) · Griego peripatéō: conducir la vida paso a paso.",
        ),
      "obra" to
        DictionaryEntry(
          description =
            "Acción creadora y redentora de Dios a favor de los suyos, así como los frutos de servicio y amor que Él perfecciona en el creyente.",
          originalRootLine = "Hebreo maaséh · Griego érgon (ἔργον): labor, creación y fruto fiel.",
        ),
      "tiempo" to
        DictionaryEntry(
          description =
            "Estación y momento señalado bajo la soberanía de Dios, quien hace todas las cosas hermosas a su tiempo y acompaña cada etapa.",
          originalRootLine = "Hebreo et (עֵת) · Griego kairós / chrónos: momento oportuno de Dios.",
        ),
      "nino" to
        DictionaryEntry(
          description =
            "Imagen bíblica de sencillez, confianza abierta y valor precioso delante de Dios; el Señor llama a instruirlos en su camino y recibir el reino como ellos.",
          originalRootLine = "Hebreo yéled / náar · Griego paidíon (παιδίον): pequeño amado y confiado.",
        ),
      "puerta" to
        DictionaryEntry(
          description =
            "Acceso abierto a la salvación y comunión con el Señor; Jesús se presenta como la Puerta de las ovejas y quien llama con paciencia al corazón.",
          originalRootLine = "Hebreo pétaj · Griego thýra (θύρα): entrada segura y oportunidad de gracia.",
        ),
      "senda" to
        DictionaryEntry(
          description =
            "Ruta clara e iluminada por la Palabra de Dios que conduce a la vida, la justicia y el gozo en su presencia.",
          originalRootLine = "Hebreo óraj / natíb · Griego tríbos: vereda trazada por la verdad divina.",
        ),
      "alegria" to
        DictionaryEntry(
          description =
            "Expresión luminosa de júbilo en el Señor al experimentar su salvación, su presencia fiel y la comunión con su pueblo.",
          originalRootLine = "Hebreo simjáh / gîl · Griego chará / agallíasis: júbilo agradecido en Dios.",
        ),
      "eterno" to
        DictionaryEntry(
          description =
            "Aquello que no tiene principio ni fin y permanece inmutable más allá del tiempo, atributo propio de Dios y de la vida que promete.",
          originalRootLine = "Hebreo olám (עוֹלָם) · Griego aiónios (αἰώνιος): perdurable por los siglos.",
        ),
      "cantico" to
        DictionaryEntry(
          description =
            "Poema o himno elevado a Dios como respuesta agradecida tras experimentar su liberación, su fortaleza y su fidelidad.",
          originalRootLine = "Hebreo shir (שִׁיר) · Griego ōdē (ᾠδή): canto espiritual de gratitud.",
        ),
      "fiel" to
        DictionaryEntry(
          description =
            "Digno de absoluta confianza porque cumple lo que promete; describe primordialmente a Dios y al creyente perseverante en lo poco y en lo mucho.",
          originalRootLine = "Hebreo neémán · Griego pistós (πιστός): firme, veraz y digno de confianza.",
        ),
      "justo" to
        DictionaryEntry(
          description =
            "Quien camina en integridad delante de Dios por la fe y practica la rectitud, la verdad y la misericordia con su prójimo.",
          originalRootLine = "Hebreo tsaddíq (צַדִּיק) · Griego díkaios (δίκαιος): recto y justificado.",
        ),
      "bueno" to
        DictionaryEntry(
          description =
            "Cualidad esencial del carácter generoso y puro de Dios, cuya bondad desborda en misericordia y bendición constante sobre su creación.",
          originalRootLine = "Hebreo tob (טוֹב) · Griego agathós / kalós: benéfico, recto y excelente.",
        ),
    )

  private val ALIASES: Map<String, String> =
    mapOf(
      "amamos" to "amar",
      "aman" to "amar",
      "amaras" to "amar",
      "amado" to "amar",
      "ameis" to "amar",
      "ama" to "amar",
      "cree" to "creer",
      "creen" to "creer",
      "creyo" to "creer",
      "creemos" to "creer",
      "creed" to "creer",
      "corazones" to "corazon",
      "cielos" to "cielo",
      "pecados" to "pecado",
      "pecadores" to "pecado",
      "pecar" to "pecado",
      "fuerza" to "fuerzas",
      "fuerte" to "fortaleza",
      "fuertes" to "fortaleza",
      "fortaleceos" to "fortaleza",
      "esfuerces" to "fortaleza",
      "esfuerzate" to "fortaleza",
      "esforzaos" to "fortaleza",
      "esfuerzo" to "fortaleza",
      "misericordias" to "misericordia",
      "misericordiosos" to "misericordia",
      "orando" to "orar",
      "orad" to "orar",
      "oraciones" to "oracion",
      "rogativas" to "oracion",
      "salvo" to "salvacion",
      "salvos" to "salvacion",
      "salvar" to "salvacion",
      "salvara" to "salvacion",
      "bendice" to "bendecir",
      "bendecid" to "bendecir",
      "bendijo" to "bendecir",
      "bienaventurado" to "bendicion",
      "bienaventurados" to "bendicion",
      "gozosos" to "gozo",
      "gozaremos" to "gozo",
      "goza" to "gozo",
      "alegremos" to "alegria",
      "temas" to "temor",
      "temais" to "temor",
      "temer" to "temor",
      "temere" to "temor",
      "temores" to "temor",
      "atemorizarme" to "temor",
      "confia" to "confianza",
      "confiad" to "confianza",
      "confio" to "confianza",
      "confiare" to "confianza",
      "confiado" to "confianza",
      "confiadamente" to "confianza",
      "fiate" to "confianza",
      "justos" to "justo",
      "justificados" to "justicia",
      "justificado" to "justicia",
      "palabras" to "palabra",
      "promesas" to "promesa",
      "dichos" to "palabra",
      "almas" to "alma",
      "espiritus" to "espiritu",
      "hijos" to "hijo",
      "hijas" to "hijo",
      "hermanos" to "hermano",
      "nombres" to "nombre",
      "caminos" to "camino",
      "caminar" to "camina",
      "caminaran" to "camina",
      "veredas" to "senda",
      "sendas" to "senda",
      "obras" to "obra",
      "alabad" to "alabanza",
      "alabar" to "alabanza",
      "alabare" to "alabanza",
      "alabe" to "alabanza",
      "alabadle" to "alabanza",
      "aleluya" to "alabanza",
      "perdonador" to "perdon",
      "perdonando" to "perdon",
      "perdonarnos" to "perdon",
      "perdonar" to "perdon",
      "perdonara" to "perdon",
      "perdono" to "perdon",
      "tribulaciones" to "tribulacion",
      "angustias" to "angustia",
      "afliccion" to "angustia",
      "templanza" to "templanza",
      "benignos" to "benignidad",
      "humillarte" to "humildad",
      "humilde" to "humildad",
      "santos" to "santo",
      "santas" to "santo",
      "santa" to "santo",
      "vive" to "vida",
      "vivir" to "vida",
      "vivos" to "vida",
      "jesucristo" to "jesus",
      "omnipotente" to "dios",
      "altisimo" to "dios",
      "crucificado" to "cruz",
      "escrituras" to "escritura",
      "leyes" to "ley",
      "buscad" to "buscar",
      "busque" to "buscar",
      "buscan" to "buscar",
      "hallareis" to "buscar",
      "hallado" to "buscar",
      "pedid" to "orar",
      "pidiereis" to "orar",
      "pedimos" to "orar",
      "llamad" to "orar",
      "llamo" to "orar",
      "pacificadores" to "paz",
      "fieles" to "fidelidad",
      "eterna" to "eterno",
      "eternamente" to "eterno",
      "siempre" to "eterno",
      "buena" to "bueno",
      "buenas" to "bueno",
      "buenos" to "bueno",
      "lumbrera" to "luz",
      "tinieblas" to "luz",
      "serviremos" to "servir",
      "sirvais" to "servir",
      "ovejas" to "pastor",
      "ninos" to "nino",
      "nina" to "nino",
      "paciente" to "paciencia",
      "descansar" to "descanso",
      "vence" to "victoria",
      "vencido" to "victoria",
      "curados" to "sanar",
      "guardara" to "guardar",
      "guarda" to "guardar",
      "guardado" to "guardar",
      "guardes" to "guardar",
      "guardaras" to "guardar",
      "espera" to "esperar",
      "esperan" to "esperar",
      "esperais" to "esperar",
      "amigos" to "amigo",
      "casas" to "casa",
      "tiempos" to "tiempo",
      "poderoso" to "poder",
      "puertas" to "puerta",
      "agradecidos" to "gracias",
      "entendimiento" to "mente",
      "pensamiento" to "mente",
      "pensamientos" to "mente",
    )

  fun resolve(
    term: ConcordanceTermItem?,
    verses: List<ConcordanceVerseEntry>,
  ): ConcordanceBiblicalDefinition? {
    if (term == null) return null

    return runCatching {
      val normalized =
        ConcordanceTextUtils.extractSingleWordToken(term.normalizedTerm)
          .ifEmpty { ConcordanceTextUtils.extractSingleWordToken(term.displayTerm) }
      if (normalized.isEmpty()) return@runCatching null

      val wordDisplay = formatWordDisplay(term.displayTerm, normalized)
      val validVerses = verses.filter { it.text.isNotBlank() && it.bookName.isNotBlank() }
      val occurrenceCount = if (validVerses.isNotEmpty()) validVerses.size else term.count.coerceAtLeast(0)

      val entry = CURATED_ENTRIES[normalized] ?: ALIASES[normalized]?.let { CURATED_ENTRIES[it] }
      if (entry != null && entry.description.isNotBlank()) {
        return@runCatching ConcordanceBiblicalDefinition(
          wordDisplay = wordDisplay,
          occurrenceCount = occurrenceCount,
          description = entry.description,
          originalRootLine = entry.originalRootLine?.takeIf { it.isNotBlank() },
          isFromDictionary = true,
        )
      }

      buildFallbackDefinition(
        wordDisplay = wordDisplay,
        occurrenceCount = occurrenceCount,
        validVerses = validVerses,
      )
    }.getOrNull()
  }

  private fun buildFallbackDefinition(
    wordDisplay: String,
    occurrenceCount: Int,
    validVerses: List<ConcordanceVerseEntry>,
  ): ConcordanceBiblicalDefinition {
    val firstVerse = validVerses.firstOrNull()
    val distinctBooks = validVerses.map { it.bookName }.distinct().take(3)
    val booksMention =
      when {
        distinctBooks.size >= 2 -> " en libros como ${distinctBooks.joinToString(", ")}"
        distinctBooks.size == 1 -> " en el libro de ${distinctBooks.first()}"
        else -> ""
      }

    val summary =
      if (firstVerse != null) {
        val countText =
          if (occurrenceCount == 1) "1 pasaje registrado"
          else "$occurrenceCount pasajes registrados"
        "Término bíblico presente en $countText de la Escritura$booksMention. " +
          "Su primera referencia alfabética se encuentra en ${firstVerse.reference}, " +
          "donde el contexto resalta su enseñanza para la vida y fe del creyente."
      } else {
        "Palabra presente en las Sagradas Escrituras. Consulta su contexto bíblico para profundizar en el mensaje que transmite al pueblo de Dios."
      }

    return ConcordanceBiblicalDefinition(
      wordDisplay = wordDisplay,
      occurrenceCount = occurrenceCount,
      description = summary,
      originalRootLine = null,
      isFromDictionary = false,
    )
  }

  private fun formatWordDisplay(
    displayTerm: String,
    fallbackNormalized: String,
  ): String {
    val base = displayTerm.trim().ifEmpty { fallbackNormalized }
    if (base.isEmpty()) return ""
    val spanish = Locale.forLanguageTag("es")
    val lower = base.lowercase(spanish)
    return lower.replaceFirstChar { ch ->
      if (ch.isLowerCase()) ch.titlecase(spanish) else ch.toString()
    }
  }
}
