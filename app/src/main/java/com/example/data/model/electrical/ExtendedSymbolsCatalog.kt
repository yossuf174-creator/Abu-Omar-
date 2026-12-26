package com.example.data.model.electrical

/**
 * Extended approved electrical engineering symbols (automation, industrial protection,
 * logic gates, power electronics, and solar PV), 4 extra full schematics, and
 * side-by-side IEC 60617 vs ANSI/IEEE standard comparisons.
 */
object ExtendedSymbolsCatalog {

    val ansiCodeBySymbolId: Map<String, String> = mapOf(
        "sym_mcb" to "ANSI 52 / IEEE 315",
        "sym_rcd" to "GFCI / UL 943",
        "sym_relay_contactor" to "NEMA K / CR",
        "sym_switch_1p" to "SPST / IEEE 315",
        "sym_switch_2way" to "SPDT / 3-Way",
        "sym_push_no" to "PB-NO / NEMA",
        "sym_estop_nc" to "E-STOP NC",
        "sym_limit_switch" to "LS / NEMA",
        "sym_earth_ground" to "NEC GND / IEEE 315",
        "sym_fuse" to "ANSI FU / IEEE 315",
        "sym_overload" to "ANSI 49 / OL",
        "sym_spd" to "TVSS / UL 1449",
        "sym_lighting_point" to "IEEE Lamp",
        "sym_socket_earth" to "NEC Duplex",
        "sym_motor_3p" to "NEMA M / 3Φ",
        "sym_bell" to "IEEE Bell",
        "sym_heater" to "ANSI HTR",
        "sym_transformer" to "IEEE XFMR / T",
        "sym_resistor" to "IEEE Zigzag R",
        "sym_potentiometer" to "IEEE POT",
        "sym_capacitor" to "IEEE Curved C",
        "sym_inductor" to "IEEE Coil L",
        "sym_diode" to "IEEE Diode D",
        "sym_led" to "IEEE LED",
        "sym_zener" to "IEEE Zener Z",
        "sym_transistor" to "IEEE NPN Q",
        "sym_bridge" to "IEEE Bridge BR",
        "sym_ac_source" to "IEEE AC Src",
        "sym_dc_source" to "IEEE Battery",
        "sym_voltmeter" to "ANSI V / VM",
        "sym_ammeter" to "ANSI A / AM",
        "sym_energy_meter" to "ANSI kWh",
        "sym_db_panel" to "NEC Panelboard",
        "sym_junction_box" to "NEC J-Box"
    )

    val extraSymbols: List<ElectricalSymbol> = listOf(
        // Industrial Switches & Automation
        ElectricalSymbol(
            id = "sym_mccb",
            nameAr = "قاطع مقولب صناعي (MCCB)",
            nameEn = "Molded Case Circuit Breaker",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-13",
            ansiCode = "ANSI 52 / UL 489",
            description = "قاطع حماية صناعي عالي السعة يفصل تيارات القصر الضخمة والأحمال الرئيسية في اللوحات الفرعية والعمومية.",
            practicalUse = "اللوحات الرئيسية للمصانع والمباني التجارية والمحولات وتغذية لوحات التحكم الكبيرة.",
            symbolType = "MCCB",
            terminals = "دخل علوي L1/L2/L3 ← خرج سفلي T1/T2/T3 عبر مرابط نحاسية (Lugs)",
            wiringNotes = "يمكن معايرة تيار الفصل الحراري (Ir) والمغناطيسي (Im) في الموديلات القابلة للضبط.",
            commonMistake = "استخدام قاطع بقدرة قطع Icu أقل من تيار القصر المتاح بالمحول يؤدي لتلف وانفجار القاطع.",
            keySpecs = listOf("100A – 1600A", "Icu 25–70kA", "قابل للمعايرة")
        ),
        ElectricalSymbol(
            id = "sym_ats",
            nameAr = "مفتاح تحويل تلقائي (ATS)",
            nameEn = "Automatic Transfer Switch",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-14",
            ansiCode = "UL 1008 / ATS",
            description = "مفتاح مزدوج يحوّل التغذية تلقائياً بين مصدر الشبكة العامة والمولد الاحتياطي عند انقطاع الكهرباء.",
            practicalUse = "المستشفيات، مراكز البيانات، المصانع، والمباني التي تتطلب استمرارية تغذية دون انقطاع.",
            symbolType = "ATS_SWITCH",
            terminals = "مدخل شبكة (S1) · مدخل مولد (S2) · مخرج الحمل المشترك (Load)",
            wiringNotes = "يلزم وجود قفل ميكانيكي وكهربائي (Interlock) يمنع توصيل الشبكة والمولد معاً في آنٍ واحد.",
            commonMistake = "تجاهل القفل الميكانيكي يعرض المولد والشبكة لتصادم فازي مدمر.",
            keySpecs = listOf("3P / 4P", "Interlock", "تحويل تلقائي")
        ),
        ElectricalSymbol(
            id = "sym_timer_on",
            nameAr = "مؤقت زمني تأخير تشغيل (ON-Delay)",
            nameEn = "On-Delay Timer Relay",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-15",
            ansiCode = "NEMA TON / TR",
            description = "ريليه زمني يبدأ العد التنازلي فور تغذية ملفه، وبعد انتهاء الزمن المحدد يبدّل نقاط التلامس.",
            practicalUse = "التبديل بين النجمة والدلتا (Star-Delta) وتشغيل المضخات المتعاقبة لمنع تيار الإقلاع العالي.",
            symbolType = "TIMER_ON",
            terminals = "الملف: A1/A2 · مشترك: 15 · مغلق: 16 (NC) · مفتوح: 18 (NO)",
            wiringNotes = "في دائرة ستار-دلتا يُضبط الزمن عادةً بين 5 إلى 10 ثوانٍ حسب عزم وحجم المحرك.",
            commonMistake = "ضبط زمن التبديل أطول أو أقصر بكثير من وصول المحرك إلى 75–80% من سرعته الاسمية.",
            keySpecs = listOf("0.1s – 100h", "15-16-18", "Star-Delta")
        ),
        ElectricalSymbol(
            id = "sym_timer_off",
            nameAr = "مؤقت زمني تأخير فصل (OFF-Delay)",
            nameEn = "Off-Delay Timer Relay",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-15",
            ansiCode = "NEMA TOF / TR",
            description = "يبدّل تلامساته فوراً عند تغذية الملف، ويحتفظ بوضعه لفترة زمنية محددة بعد فصل إشارة التغذية.",
            practicalUse = "مراوح التبريد بعد إيقاف الفرن، إنارة الممرات والسلالم، وإيقاف السيور المتتابع.",
            symbolType = "TIMER_OFF",
            terminals = "A1/A2 للتغذية المستمرة · إشارة تشغيل B1/S · تلامس 15-16-18",
            wiringNotes = "تأكد من بقاء التغذية الرئيسية متصلة بالتايمر حتى يعمل عدّ التأخير بعد زوال إشارة التحكم.",
            commonMistake = "قطع التغذية الرئيسية بدلاً من إشارة التحكم (Trigger) يلغي زمن التأخير تماماً.",
            keySpecs = listOf("تأخير فصل", "مراوح تبريد", "إنارة ممرات")
        ),
        // Sensors & Protection
        ElectricalSymbol(
            id = "sym_prox_sensor",
            nameAr = "حساس تقاربي حثي (Inductive Sensor)",
            nameEn = "Inductive Proximity Sensor",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-07-09",
            ansiCode = "IEEE Prox SW",
            description = "حساس إلكتروني بدون تلامس ميكانيكي يكشف اقتراب الأجسام المعدنية باستخدام مجال كهرومغناطيسي عالي التردد.",
            practicalUse = "خطوط الإنتاج الآلية، عدّ القطع المعدنية، ومراقبة موقع الأسطوانات والتروس مع PLC.",
            symbolType = "PROXIMITY_SENSOR",
            terminals = "بني (+24V DC) · أزرق (0V GND) · أسود (Signal Out PNP/NPN)",
            wiringNotes = "حدد نوع خرج الحساس (PNP شائع أوروبياً أم NPN) ليتطابق مع بطاقة دخل الـ PLC.",
            commonMistake = "تجاوز مسافة الكشف المقننة (Sn) أو تركيبه ملتصقاً بجدار معدني دون اختيار نوع Shielded.",
            keySpecs = listOf("10–30V DC", "PNP / NPN", "كشف معادن")
        ),
        ElectricalSymbol(
            id = "sym_photo_sensor",
            nameAr = "حساس ضوئي (Photoelectric Sensor)",
            nameEn = "Photoelectric Sensor",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-07-09",
            ansiCode = "IEEE Photo Eye",
            description = "حساس يرسل حزمة ضوئية أو أشعة تحت حمراء لاكتشاف وجود الأجسام غير المعدنية والشفافة عن بُعد.",
            practicalUse = "أبواب المصاعد والمداخل الأوتوماتيكية، خطوط التعبئة، وكشف العلب البلاستيكية.",
            symbolType = "PHOTO_SENSOR",
            terminals = "تغذية (+V / 0V) + خرج إشارة NO/NC (بني / أزرق / أسود / أبيض)",
            wiringNotes = "اضبط حساسية الشعاع ونظّف العدسة دورياً في بيئات الغبار والأبخرة.",
            commonMistake = "توجيه الحساس نحو ضوء الشمس المباشر يسبب إشارات خاطئة متكررة.",
            keySpecs = listOf("عاكس / مباشر", "حتى 10م", "أجسام عامة")
        ),
        ElectricalSymbol(
            id = "sym_ct",
            nameAr = "محول تيار للقياس والحماية (CT)",
            nameEn = "Current Transformer",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-06-10",
            ansiCode = "ANSI CT",
            description = "محول يُخفض التيارات العالية (مثل 400A) إلى تيار قياسي آمن (5A أو 1A) لتغذية العدادات ومرحلات الحماية.",
            practicalUse = "لوحات الجهد المنخفض والمتوسط، عدادات الطاقة الذكية، وأجهزة تصحيح معامل القدرة.",
            symbolType = "CURRENT_TRANSFORMER",
            terminals = "جهة المصدر P1 ← جهة الحمل P2 · الثانوي S1 و S2",
            wiringNotes = "قم بتأريض أحد أطراف الثانوي (S2) وتجنب فتح دائرة الثانوي أبداً أثناء مرور التيار الرئيسي.",
            commonMistake = "ترك أطراف S1-S2 مفتوحة تحت حمل يولد جهداً خطيراً جداً يؤدي لصعق وتلف العازل.",
            keySpecs = listOf("مثلاً 400/5A", "Class 0.5 / 1", "يُمنع فتح الثانوي")
        ),
        ElectricalSymbol(
            id = "sym_phase_monitor",
            nameAr = "مرحل مراقبة وحماية الأطوار",
            nameEn = "Phase Failure / Sequence Relay",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-07-17",
            ansiCode = "ANSI 47 / 27 / 59",
            description = "جهاز يحمي المحركات والضواغط من سقوط أحد الفازات، انعكاس الترتيب، أو انخفاض/ارتفاع الجهد.",
            practicalUse = "لوحات المصاعد، أنظمة التكييف المركزي، والمضخات ثلاثية الطور الحساسة.",
            symbolType = "PHASE_MONITOR",
            terminals = "مداخل القياس L1/L2/L3 (و N إن وجد) · تلامس خرج 11-12-14",
            wiringNotes = "تُوصَل نقطة الخرج (NO) على التوالي في بداية دائرة التحكم لفصل الكونتاكتورات عند أي خلل.",
            commonMistake = "الالتفاف على تلامس حماية الأطوار بسلك جسر يعرّض المحركات للاحتراق خلال دقائق.",
            keySpecs = listOf("L1/L2/L3", "سقوط وعكس فاز", "تأخير زمني")
        ),
        // Loads & Actuators
        ElectricalSymbol(
            id = "sym_solenoid",
            nameAr = "صمام كهرومغناطيسي (Solenoid Valve)",
            nameEn = "Electromagnetic Solenoid Actuator",
            category = SymbolCategory.LOADS_MOTORS,
            standardCode = "IEC 60617-07-15",
            ansiCode = "NEMA SOL",
            description = "ملف كهرومغناطيسي يحرّك قلباً حديدياً لفتح أو غلق تدفق المياه أو الهواء المضغوط أو الغاز كهربائياً.",
            practicalUse = "أنظمة الري الآلي، النيوماتيك الصناعي، غسالات الملابس، وخطوط التبريد.",
            symbolType = "SOLENOID_VALVE",
            terminals = "طرفا تغذية الملف (1-2) مع طرف تأريض هيكلي",
            wiringNotes = "أضف دايود حماية مع صمامات DC أو RC Snubber مع AC لحماية مخارج الـ PLC.",
            commonMistake = "تشغيل الصمام الجاف لفترة طويلة أو تركيب اتجاه التدفق بعكس السهم المرسوم على الجسم.",
            keySpecs = listOf("24V DC / 220V AC", "NO / NC", "نيوماتيك/مياه")
        ),
        ElectricalSymbol(
            id = "sym_thermistor",
            nameAr = "مقاومة حرارية (NTC / PTC)",
            nameEn = "Thermistor Temperature Sensor",
            category = SymbolCategory.COMPONENTS,
            standardCode = "IEC 60617-04-01",
            ansiCode = "IEEE RT / NTC",
            description = "مقاومة تتغير قيمتها بدرجة كبيرة مع الحرارة لقياس درجة ملفات المحركات أو الحماية من بدء التيار العالي.",
            practicalUse = "حساسات ملفات المحركات الكبيرة، مزودات الطاقة (SMPS)، ودوائر التكييف.",
            symbolType = "THERMISTOR",
            terminals = "طرفان غير مستقطبين متصلان بمدخل الحساس أو لوحة التحكم",
            wiringNotes = "تُوصَل أسلاك حساس الحرارة بعيداً عن كابلات القوى لتجنب التشويش الكهرومغناطيسي.",
            commonMistake = "الخلط بين مقاومة NTC (تقل بالحرارة) و PTC (تزيد بالحرارة) يسبب قراءات معكوسة.",
            keySpecs = listOf("NTC / PTC", "استشعار حرارة", "غير مستقطب")
        ),
        // Electronics, Logic Gates & Renewable Energy
        ElectricalSymbol(
            id = "sym_mosfet",
            nameAr = "ترانزستور MOSFET قناة N",
            nameEn = "N-Channel Enhancement MOSFET",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-05-05",
            ansiCode = "IEEE N-MOSFET",
            description = "مفتاح إلكتروني فائق السرعة يُتحكم فيه عبر الجهد على البوابة (Gate) بكفاءة عالية وفقدان حرارة منخفض.",
            practicalUse = "محولات القدرة، الإنفرتر، التحكم في سرعة محركات DC (PWM)، وشواحن الطاقة الشمسية.",
            symbolType = "MOSFET_N",
            terminals = "البوابة G · المصرف D · المصدر S",
            wiringNotes = "ضع مقاومة سحب للأسفل (Pull-down) بقيمة 10kΩ بين G و S لمنع التشغيل العشوائي.",
            commonMistake = "تشغيل MOSFET عادي بجهد 3.3V غير كافٍ للفتح الكامل فيسخن بشدة؛ اختر Logic-Level عند اللزوم.",
            keySpecs = listOf("G / D / S", "تحكم بالجهد", "PWM عالي السرعة")
        ),
        ElectricalSymbol(
            id = "sym_opamp",
            nameAr = "مضخم عمليات (Op-Amp)",
            nameEn = "Operational Amplifier",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-13-02",
            ansiCode = "IEEE Op-Amp",
            description = "دارة متكاملة لتكبير الإشارات التناظرية، المقارنة، الترشيح، وتحويل إشارات الحساسات الدقيقة.",
            practicalUse = "بطاقات القياس، مقارنات الجهد، منظمات الحرارة، ومكبرات الصوت.",
            symbolType = "OP_AMP",
            terminals = "مدخل غير عاكس (+) · مدخل عاكس (-) · خرج (Out) · تغذية ±V",
            wiringNotes = "غالباً تُحاط بمقاومات تغذية راجعة سالبة (Negative Feedback) لضبط معامل الكسب بدقة.",
            commonMistake = "ترك أحد المداخل عائماً (غير متصل) يسبب ذبذبات غير مستقرة في جهد الخرج.",
            keySpecs = listOf("IN+ / IN- / OUT", "كسب عالٍ", "LM358 شائع")
        ),
        ElectricalSymbol(
            id = "sym_and_gate",
            nameAr = "بوابة منطقية (AND)",
            nameEn = "Logic AND Gate",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-12-02",
            ansiCode = "ANSI/IEEE AND",
            description = "بوابة رقمية تعطي خرجاً منطقياً عالياً (1) فقط عندما تكون جميع مداخلها في حالة تشغيل (1) معاً.",
            practicalUse = "برمجة الـ PLC، دوائر التداخل الشرطي، وأنظمة الأمان التي تتطلب تحقق شرطين متزامنين.",
            symbolType = "AND_GATE",
            terminals = "المداخل A, B ← الخرج Q = A · B",
            wiringNotes = "في المخططات السلمية للـ PLC تمثلها نقطتا تلامس مفتوحتان موصولتان على التوالي.",
            commonMistake = "افتراض أن خرج البوابة يعمل مع تحقق مدخل واحد فقط (تلك وظيفة بوابة OR).",
            keySpecs = listOf("Q = A · B", "توالي منطقي", "PLC / رقمي")
        ),
        ElectricalSymbol(
            id = "sym_or_gate",
            nameAr = "بوابة منطقية (OR)",
            nameEn = "Logic OR Gate",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-12-02",
            ansiCode = "ANSI/IEEE OR",
            description = "بوابة رقمية تعطي خرجاً عالياً (1) بمجرد تحقق أحد مداخلها على الأقل أو جميعها معاً.",
            practicalUse = "تشغيل مضخة أو إنذار من أكثر من نقطة أو حساس داخل لوحات PLC.",
            symbolType = "OR_GATE",
            terminals = "المداخل A, B ← الخرج Q = A + B",
            wiringNotes = "في لغة السلم (Ladder Logic) تمثلها نقطتا تلامس مفتوحتان موصولتان على التوازي.",
            commonMistake = "الخلط بينها وبين بوابة XOR التي تعطي خرجاً فقط عند اختلاف المدخلين.",
            keySpecs = listOf("Q = A + B", "توازي منطقي", "PLC / رقمي")
        ),
        // Renewable Sources & Drives
        ElectricalSymbol(
            id = "sym_solar_pv",
            nameAr = "لوح طاقة شمسية (Solar PV)",
            nameEn = "Photovoltaic Solar Panel",
            category = SymbolCategory.SOURCES_METERS,
            standardCode = "IEC 60617-06-15",
            ansiCode = "NEC 690 PV",
            description = "وحدة كهروضوئية تحوّل الإشعاع الشمسي مباشرة إلى تيار كهربائي مستمر (DC).",
            practicalUse = "محطات الطاقة الشمسية المنزلية والتجارية وأنظمة الضخ الشمسي المستقلة.",
            symbolType = "SOLAR_PANEL",
            terminals = "موجب (+ DC) · سالب (- DC) عبر موصلات MC4 · تأريض الإطار",
            wiringNotes = "اربط الألواح على التوالي لرفع الجهد (Voc) أو على التوازي لرفع التيار مع مراعاة حد الإنفرتر.",
            commonMistake = "فصل موصلات MC4 تحت الحمل الشمسي المباشر يولّد قوساً كهربائياً خطيراً جداً.",
            keySpecs = listOf("DC Output", "MC4", "توالي / توازي")
        ),
        ElectricalSymbol(
            id = "sym_inverter_vfd",
            nameAr = "عاكس قدرة / مغير سرعة (Inverter / VFD)",
            nameEn = "DC/AC Inverter & Variable Frequency Drive",
            category = SymbolCategory.PANELS_SCHEMATICS,
            standardCode = "IEC 60617-06-14",
            ansiCode = "IEEE DC/AC VFD",
            description = "جهاز إلكترونيات قدرة يحوّل التيار المستمر إلى متردد أو يتحكم في سرعة المحركات بتغيير التردد والجهد.",
            practicalUse = "أنظمة الطاقة الشمسية، التحكم الموفر للطاقة في المضخات والمراوح، وخطوط الإنتاج.",
            symbolType = "INVERTER_DC_AC",
            terminals = "دخل (L/N أو L1/L2/L3 أو PV±) · خرج محرك (U/V/W) · مقاومة كبح",
            wiringNotes = "انتظر دائماً 5–10 دقائق بعد فصل التغذية لتفريغ مكثفات DC-Bus قبل فتح الغطاء.",
            commonMistake = "تركيب قاطع أو كونتاكتور بين مخرج الـ VFD والمحرك وفتحه أثناء دوران المحرك.",
            keySpecs = listOf("AC/DC ↔ AC", "توفير طاقة", "تفريغ المكثفات")
        )
    )

    val extraDiagrams: List<SchematicDiagram> = listOf(
        SchematicDiagram(
            id = "sch_star_delta",
            titleAr = "مخطط تشغيل محرك ستار-دلتا (Star-Delta)",
            titleEn = "Star-Delta Reduced Voltage Starter",
            standardRef = "IEC 60617 / 60947",
            summary = "تخفيض تيار إقلاع المحركات الكبيرة (7.5 kW فأكثر) بالبدء بتوصيلة نجمة ثم التحويل تلقائياً لدلتا.",
            diagramType = "STAR_DELTA",
            symbolIds = listOf("sym_mcb", "sym_relay_contactor", "sym_timer_on", "sym_overload", "sym_motor_3p"),
            steps = listOf(
                "عند الضغط على زر التشغيل يعمل الكونتاكتور الرئيسي (KM) وكونتاكتور النجمة (KS) والمؤقت الزمني (KT) معاً.",
                "يتلقى المحرك جهداً منخفضاً لكل ملف (÷√3) فينخفض تيار الإقلاع إلى الثلث تقريباً.",
                "بعد انتهاء زمن التبديل (5–10 ثوانٍ)، يفصل كونتاكتور النجمة (KS) تلقائياً.",
                "يعمل بعدها كونتاكتور الدلتا (KD) عبر القفل الكهربائي المتبادل ليعمل المحرك بكامل عزمه وقدرته."
            ),
            notes = "يلزم توفر قفل كهربائي (NC) متبادل بين KS و KD لمنع قصر ثلاثي الأطوار عند التبديل."
        ),
        SchematicDiagram(
            id = "sch_fwd_rev",
            titleAr = "مخطط عكس اتجاه دوران محرك ثلاثي الطور",
            titleEn = "Forward / Reverse Motor Control",
            standardRef = "IEC 60617",
            summary = "دائرة كونتاكتورين (يمين/يسار) مع قفل حماية متبادل لعكس دوران المحركات بآمان.",
            diagramType = "FWD_REV",
            symbolIds = listOf("sym_fuse", "sym_estop_nc", "sym_push_no", "sym_relay_contactor", "sym_motor_3p"),
            steps = listOf(
                "يمر الكونتاكتور الأول (KF) بالأطوار L1-L2-L3 مباشرة للمحرك للدوران الأمامي.",
                "يعكس الكونتاكتور الثاني (KR) أي طورين فقط (مثل L1 مع L3) لعكس اتجاه المجال المغناطيسي.",
                "تمر دائرة ملف KF عبر نقطة مغلقة (21-22 NC) من KR والعكس كقفل أمان كهربائي.",
                "يوصى بوجود قفل ميكانيكي إضافي بين الكونتاكتورين وإيقاف المحرك قبل عكس الاتجاه."
            ),
            notes = "تُستخدم بكثرة في الونشات، البوابات الصناعية، والسيور الناقلة ثنائية الاتجاه."
        ),
        SchematicDiagram(
            id = "sch_ats_gen",
            titleAr = "مخطط التحويل التلقائي بين الشبكة والمولد (ATS)",
            titleEn = "Automatic Transfer Switch (Grid / Generator)",
            standardRef = "IEC 60617 / 60947-6",
            summary = "تغذية احتياطية ذكية تراقب الشبكة العامة وتُشغّل المولد وتبدّل الأحمال تلقائياً عند الانقطاع.",
            diagramType = "ATS_GEN",
            symbolIds = listOf("sym_mccb", "sym_phase_monitor", "sym_ats", "sym_relay_contactor", "sym_db_panel"),
            steps = listOf(
                "في الحالة العادية يغلق قاطع الشبكة (KM-Grid) لتغذية لوحة الأحمال الحرجة.",
                "عند انقطاع أو اختلال جهد الشبكة يرسل مرحل المراقبة إشارة تشغيل للمولد الاحتياطي.",
                "بعد استقرار جهد وتردد المولد، يفصل KM-Grid أولاً ثم يُغلق KM-Gen بقفل متبادل.",
                "عند عودة الشبكة واستقرارها لفترة تأخير، يعود التحويل للشبكة ويتوقف المولد بعد تبريده."
            ),
            notes = "لا تجمع أبداً بين مصدرين غير متزامنين في نفس اللحظة؛ اختبر القفل الميكانيكي شهرياً."
        ),
        SchematicDiagram(
            id = "sch_solar_pv",
            titleAr = "مخطط نظام الطاقة الشمسية الهجين (Solar PV)",
            titleEn = "Hybrid Solar PV Single-Line Diagram",
            standardRef = "IEC 62548 / NEC 690",
            summary = "مسار الطاقة الكامل من مصفوفة الألواح الشمسية والبطاريات عبر الإنفرتر الهجين نحو لوحة الأحمال والشبكة.",
            diagramType = "SOLAR_PV",
            symbolIds = listOf("sym_solar_pv", "sym_spd", "sym_dc_source", "sym_inverter_vfd", "sym_db_panel", "sym_earth_ground"),
            steps = listOf(
                "تتصل الألواح الشمسية في سلاسل (Strings) إلى قاطع DC ومانع صواعق SPD مخصص للتيار المستمر.",
                "يدخل الخط إلى منظم MPPT داخل الإنفرتر الهجين مع بطارية تخزين محمية بفيوز DC.",
                "يحوّل الإنفرتر الطاقة المستمرة إلى جهد متردد (220V/380V AC) متوافق مع الشبكة.",
                "يُؤرض إطار الألواح وجسم الإنفرتر بخط التأريض الوقائي PE وتُوزع الأحمال عبر لوحة DB."
            ),
            notes = "استخدم قواطع وفيوزات مصنّفة صراحةً للتيار المستمر (DC) ولا تستخدم قواطع AC على خط الألواح أو البطاريات."
        )
    )

    val standardComparisons: List<StandardComparisonItem> = listOf(
        StandardComparisonItem(
            id = "cmp_resistor",
            nameAr = "المقاومة الثابتة",
            nameEn = "Fixed Resistor",
            iecCode = "IEC 60617",
            ansiCode = "ANSI / IEEE 315",
            iecSymbolType = "RESISTOR",
            ansiSymbolType = "ANSI_RESISTOR",
            keyDifference = "في معيار IEC تُرسم كمستطيل بسيط، بينما في المعيار الأمريكي ANSI تُرسم كخط متعرج (Zigzag)."
        ),
        StandardComparisonItem(
            id = "cmp_capacitor",
            nameAr = "المكثف الكهربائي",
            nameEn = "Capacitor",
            iecCode = "IEC 60617",
            ansiCode = "ANSI / IEEE 315",
            iecSymbolType = "CAPACITOR",
            ansiSymbolType = "ANSI_CAPACITOR",
            keyDifference = "يرسم IEC لوحين متوازيين متساويين، بينما يميز ANSI المكثف المستقطب أو العام بلوح مستقيم وآخر منحني."
        ),
        StandardComparisonItem(
            id = "cmp_fuse",
            nameAr = "المنصهر / الفيوز",
            nameEn = "Fuse",
            iecCode = "IEC 60617",
            ansiCode = "ANSI / IEEE 315",
            iecSymbolType = "FUSE",
            ansiSymbolType = "ANSI_FUSE",
            keyDifference = "يرسم IEC مستطيلاً يمر بداخله الخط مباشرة، بينما يرسم ANSI موجة S صغيرة متصلة بطرفين."
        ),
        StandardComparisonItem(
            id = "cmp_transformer",
            nameAr = "المحول الكهربائي",
            nameEn = "Transformer",
            iecCode = "IEC 60617",
            ansiCode = "ANSI / IEEE 315",
            iecSymbolType = "TRANSFORMER",
            ansiSymbolType = "ANSI_TRANSFORMER",
            keyDifference = "تعتمد IEC دائرتين متداخلتين لملفي المحول، بينما ترسم ANSI ملفين لولبيين متقابلين يفصلهما خطا القلب."
        ),
        StandardComparisonItem(
            id = "cmp_breaker",
            nameAr = "قاطع الدورة",
            nameEn = "Circuit Breaker",
            iecCode = "IEC 60617",
            ansiCode = "ANSI 52",
            iecSymbolType = "BREAKER",
            ansiSymbolType = "ANSI_BREAKER",
            keyDifference = "يميز IEC القاطع بعلامة X فوق نقطة التلامس المفتوحة، بينما يستخدم ANSI قوساً منحنياً فوق التلامس."
        ),
        StandardComparisonItem(
            id = "cmp_inductor",
            nameAr = "الملف / المحاثة",
            nameEn = "Inductor",
            iecCode = "IEC 60617",
            ansiCode = "ANSI / IEEE 315",
            iecSymbolType = "INDUCTOR",
            ansiSymbolType = "ANSI_INDUCTOR",
            keyDifference = "قد يُرسم في IEC كمستطيل مصمت أو أقواس، بينما يلتزم ANSI دائماً بحلقات لولبية متتابعة."
        ),
        StandardComparisonItem(
            id = "cmp_contact_no",
            nameAr = "نقطة تلامس مفتوحة (NO)",
            nameEn = "Normally Open Contact",
            iecCode = "IEC 60617",
            ansiCode = "NEMA Ladder",
            iecSymbolType = "PUSH_NO",
            ansiSymbolType = "ANSI_CONTACT_NO",
            keyDifference = "ترسم المخططات الأوروبية IEC المسار عمودياً بذراع مائل، بينما ترسم NEMA خطين عموديين متوازيين أفقياً."
        ),
        StandardComparisonItem(
            id = "cmp_earth",
            nameAr = "الأرضي الوقائي",
            nameEn = "Protective Earth",
            iecCode = "IEC 60617",
            ansiCode = "NEC / IEEE 315",
            iecSymbolType = "EARTH",
            ansiSymbolType = "ANSI_EARTH",
            keyDifference = "يرسم المعياران 3 خطوط متناقصة؛ غالباً تحيط IEC الرمز بدائرة للتمييز الواضح كأرضي وقائي PE."
        )
    )
}
