package com.example.data.model.electrical

/**
 * Comprehensive IEC 60617 engineering symbol catalog (30+ symbols across 7 categories)
 * and curated single-line/control schematic diagram guides.
 */
object SymbolsLibraryCatalog {

    private val baseSymbols: List<ElectricalSymbol> = listOf(
        // ---------------- 1. SWITCHES & BREAKERS ----------------
        ElectricalSymbol(
            id = "sym_mcb",
            nameAr = "قاطع تيار آلي (MCB)",
            nameEn = "Miniature Circuit Breaker",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-13",
            description = "مفتاح حماية ذو آليتين (حرارية لزيادة الحمل ومغناطيسية لقصر الدائرة) يفصل تلقائياً لحماية الكابلات والأحمال.",
            practicalUse = "يوضع على الخطوط الفرعية والرئيسية داخل لوحات التوزيع لتحديد تيار الحماية ومنحنى الفصل (B / C / D).",
            symbolType = "BREAKER",
            terminals = "دخل علوي (1/L1) ← خرج سفلي (2/T1) أو وفق تعليمات الشركة المصنعة",
            wiringNotes = "يتم اختيار سعة القاطع (مثل 10A، 16A، 20A) بناءً على مساحة مقطع السلك وسعة التحمل الحراري وليس الحمل فقط.",
            commonMistake = "تركيب قاطع بسعة أكبر من قدرة تحمل السلك يؤدي إلى احتراق العازل قبل فصل القاطع.",
            keySpecs = listOf("6A – 63A", "منحنى B / C / D", "DIN Rail")
        ),
        ElectricalSymbol(
            id = "sym_rcd",
            nameAr = "قاطع تفاضلي (RCD / RCCB)",
            nameEn = "Residual Current Device",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-15",
            description = "جهاز حماية يقارن بين تيار الفاز الداخل والتيار العائد عبر النيوترال، ويفصل فور حدوث تسرب أرضي أعلى من حد المعايرة.",
            practicalUse = "حماية الأرواح من الصعق الكهربائي في الحمامات والمطابخ والمقابس الخارجية ولوحات المنازل.",
            symbolType = "RCD",
            terminals = "فاز ونيوترال معاً (1-2 / N-N) — يمر السلكان عبر محول التيار التفاضلي",
            wiringNotes = "يجب ألا يُدمج خط النيوترال الخاص بدائرة محمية بـ RCD مع أي دائرة أخرى غير محمية وإلا سيفصل باستمرار.",
            commonMistake = "الاعتماد على RCD وحده ضد القصر الكهربائي؛ هو يحمي من التسرب فقط ويحتاج MCB قبله أو جهاز RCBO مدمج.",
            keySpecs = listOf("حساسية 30mA", "فصل 30–40ms", "نوع AC / A")
        ),
        ElectricalSymbol(
            id = "sym_relay_contactor",
            nameAr = "كونتاكتور / ريليه تحكم",
            nameEn = "Contactor / Control Relay",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-15",
            description = "مفتاح كهرومغناطيسي يحتوي على ملف تشغيل ونقاط تلامس قوى ومساعدة لوصل وفصل أحمال كبيرة عن بُعد.",
            practicalUse = "دوائر تشغيل المحركات، السخانات الصناعية، الإنارة المركزية، ولوحات التحويل التلقائي ATS.",
            symbolType = "CONTACTOR",
            terminals = "الملف: A1 / A2 · نقاط القوى: L1-T1, L2-T2, L3-T3 · المساعدة: 13-14 (NO), 21-22 (NC)",
            wiringNotes = "تأكد من مطابقة جهد ملف الكونتاكتور (24V DC أو 220V AC أو 380V AC) لجهد دائرة التحكم.",
            commonMistake = "توصيل ملف 24V على خط تحكم 220V يؤدي لاحتراق الملف فوراً.",
            keySpecs = listOf("AC-1 / AC-3", "A1/A2 Coil", "NO / NC")
        ),
        ElectricalSymbol(
            id = "sym_switch_1p",
            nameAr = "مفتاح إنارة أحادي القطب",
            nameEn = "Single-Pole Switch",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-11-14",
            description = "مفتاح تشغيل يدوي بسيط يقطع أو يوصل سلك الطور (الفاز) للتحكم في مصباح أو مجموعة إنارة من موقع واحد.",
            practicalUse = "مخططات الإنارة المنزلية والمكتبية للغرف والممرات الصغيرة.",
            symbolType = "SWITCH_1P",
            terminals = "COM أو L (دخل الفاز) ← L1 (راجع المصباح)",
            wiringNotes = "يُوصل دائماً على سلك الفاز (الحار) وليس النيوترال لضمان عدم بقاء المصباح تحت جهد عند إطفائه.",
            commonMistake = "قطع سلك النيوترال بالمفتاح يجعل دواية المصباح مكهربة حتى عندما يكون المفتاح مغلقاً.",
            keySpecs = listOf("10AX – 16A", "250V AC", "يركب على الفاز")
        ),
        ElectricalSymbol(
            id = "sym_switch_2way",
            nameAr = "مفتاح طرف سلم (دركسيون)",
            nameEn = "Two-Way / SPDT Switch",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-11-14",
            description = "مفتاح ذو ثلاث نقاط يتيح تحويل مسار التيار بين خطين للتحكم في نفس المصباح من مكانين مختلفين.",
            practicalUse = "السلالم والممرات الطويلة وغرف النوم (عند الباب وبجانب السرير).",
            symbolType = "SWITCH_2WAY",
            terminals = "COM (مشترك) · L1 · L2 (خطا الربط Travelers)",
            wiringNotes = "يدخل الفاز في COM للمفتاح الأول، ويخرج خطا L1/L2 متوازيان للمفتاح الثاني، ثم يخرج COM الثاني إلى المصباح.",
            commonMistake = "عكس أحد خطوط التبادل مع الطرف المشترك يجعل الدائرة تعمل في وضعية واحدة فقط.",
            keySpecs = listOf("3 أطراف", "SPDT", "تحكم من مكانين")
        ),
        ElectricalSymbol(
            id = "sym_push_no",
            nameAr = "ضاغط تشغيل (Push Button NO)",
            nameEn = "Normally Open Push Button",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-02",
            description = "مفتاح لحظي مفتوح في وضعه الطبيعي يغلق التلامس فقط طوال فترة الضغط عليه ثم يعود بالزنبرك.",
            practicalUse = "أزرار التشغيل الخضراء (START) في لوحات التحكم وأجراس الأبواب.",
            symbolType = "PUSH_NO",
            terminals = "طرفا التلامس القياسيان: 3 - 4 (أو 13 - 14)",
            wiringNotes = "يُوصَل على التوازي مع نقطة التثبيت الذاتي (13-14) في الكونتاكتور لاستمرار التشغيل بعد رفع الإصبع.",
            commonMistake = "نسيان توصيل نقطة الاستمرارية يجعل المحرك يتوقف بمجرد رفع اليد عن زر START.",
            keySpecs = listOf("أخضر START", "أطراف 3-4", "لحظي NO")
        ),
        ElectricalSymbol(
            id = "sym_estop_nc",
            nameAr = "زر طوارئ (Emergency Stop NC)",
            nameEn = "Latching Emergency Stop Button",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-07",
            description = "مفتاح أحمر عريض (رأس فطر) مغلق طبيعياً يفتح الدائرة عند الضغط ويبقى مقفلاً حتى يُدار لفك القفل.",
            practicalUse = "إيقاف الماكينات والخطوط الصناعية فوراً في حالات الخطر.",
            symbolType = "ESTOP_NC",
            terminals = "طرفا التلامس القياسيان: 1 - 2 (أو 11 - 12 NC)",
            wiringNotes = "يُوصَل دائماً على التوالي في بداية دائرة التحكم لفصل التغذية عن جميع ملفات التشغيل فوراً.",
            commonMistake = "استخدام نقطة NO بدلاً من NC لزر الطوارئ يُفقد النظام ميزة الأمان عند انقطاع السلك.",
            keySpecs = listOf("أحمر فطر", "أطراف 1-2", "قفل ميكانيكي")
        ),
        ElectricalSymbol(
            id = "sym_limit_switch",
            nameAr = "مفتاح نهاية شوط (Limit Switch)",
            nameEn = "Mechanical Limit Switch",
            category = SymbolCategory.SWITCHES_BREAKERS,
            standardCode = "IEC 60617-07-08",
            description = "حساس ميكانيكي يتحسس وصول جزء متحرك لموقع محدد ويبدّل نقاط التلامس لإيقاف أو عكس الحركة.",
            practicalUse = "المصاعد، البوابات الأوتوماتيكية، خطوط الإنتاج، وماكينات القص.",
            symbolType = "LIMIT_SWITCH",
            terminals = "NO (13-14) و NC (21-22)",
            wiringNotes = "تثبت الذراع الميكانيكية بحيث لا يتجاوز المشوار الأقصى للضاغط لتفادي كسر المفتاح.",
            commonMistake = "تركيب مفتاح نهاية الشوط دون حماية IP كافية في الأماكن الرطبة أو المليئة بالغبار.",
            keySpecs = listOf("IP65/IP67", "NO + NC", "ذراع بكرة")
        ),

        // ---------------- 2. PROTECTION & EARTH ----------------
        ElectricalSymbol(
            id = "sym_earth_ground",
            nameAr = "التأريض الوقائي (PE)",
            nameEn = "Protective Earth (Ground)",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-02-15",
            description = "مسار منخفض المقاومة يربط الأجسام المعدنية للأجهزة بالأرض لتفريغ تيارات التسرب وحماية الأشخاص.",
            practicalUse = "يرسم في لوحات التوزيع الرئيسية، المقابس المؤرضة، وهياكل المحركات والمكيفات.",
            symbolType = "EARTH",
            terminals = "بارة التأريض (PE Busbar) بسلك أخضر/أصفر",
            wiringNotes = "احرص على أن تكون مقاومة شبكة التأريض منخفضة (عادة أقل من 2–5 أوم حسب الكود المعتمد).",
            commonMistake = "ربط سلك التأريض مع النيوترال داخل المقابس (Bootleg Ground) يشكل خطراً قاتلاً.",
            keySpecs = listOf("أخضر / أصفر", "مقاومة منخفضة", "PE Busbar")
        ),
        ElectricalSymbol(
            id = "sym_fuse",
            nameAr = "فيوز / منصهر حماية",
            nameEn = "Cartridge Fuse",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-07-21",
            description = "عنصر حماية أحادي الاستخدام يحتوي على سلك معاير ينصهر سريعاً لقطع التيار عند تجاوزه القيمة المقننة.",
            practicalUse = "حماية دوائر التحكم، المحولات، اللوحات الإلكترونية، والأجهزة الحساسة.",
            symbolType = "FUSE",
            terminals = "طرفا توصيل على التوالي مع الخط المحمي",
            wiringNotes = "يوضع الفيوز قبل المفتاح أو دائرة التحكم على خط الطور فقط، ولا يوضع على النيوترال.",
            commonMistake = "استبدال الفيوز المنصهر بسلك نحاسي عشوائي يلغي الحماية بالكامل ويسبب الحرائق.",
            keySpecs = listOf("سريع gG / بطيء aM", "قدرة قطع عالية", "على التوالي")
        ),
        ElectricalSymbol(
            id = "sym_overload",
            nameAr = "مرحل زيادة الحمل الحراري (Overload)",
            nameEn = "Thermal Overload Relay",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-07-17",
            description = "حماية حرارية من ارتفاع التيار التدريجي للمحركات تعتمد على شرائح ثنائية المعدن تنحني بالحرارة وتفتح دائرة التحكم.",
            practicalUse = "يركب مباشرة أسفل الكونتاكتور لحماية المحركات ثلاثية الطور من الاحتراق أو سقوط أحد الأطوار.",
            symbolType = "OVERLOAD",
            terminals = "نقاط القوى: 2/T1-4/T2-6/T3 · نقطة الفصل: 95-96 (NC) · الإنذار: 97-98 (NO)",
            wiringNotes = "اضبط تدريج التيار على قيمة التيار المقنن للمحرك (FLA) المسجل على لوحة البيانات.",
            commonMistake = "ضبط الأوفرلود على أعلى قيمة دائماً يحرم المحرك من الحماية عند زيادة الحمل الميكانيكي.",
            keySpecs = listOf("95-96 NC", "97-98 NO", "قابل للمعايرة")
        ),
        ElectricalSymbol(
            id = "sym_spd",
            nameAr = "مانع زيادة الجهد (SPD)",
            nameEn = "Surge Protection Device",
            category = SymbolCategory.PROTECTION_EARTH,
            standardCode = "IEC 60617-07-22",
            description = "جهاز يمتص ويحوّل نبضات الجهد العابرة (الصواعق أو تبديل الشبكة) نحو الأرض لحماية الأجهزة الإلكترونية.",
            practicalUse = "مداخل لوحات التوزيع الرئيسية لحماية المكيفات الإنفرتر والشاشات والأجهزة الذكية.",
            symbolType = "SPD",
            terminals = "L1/L2/L3/N ← طرف التأريض الأرضي PE",
            wiringNotes = "كلما قصرت أسلاك توصيل الـ SPD مع البارة الأرضية (أقل من 50 سم) زادت كفاءة الحماية.",
            commonMistake = "إهمال فحص نافذة المؤشر اللوني (أخضر = سليم / أحمر = تالف) بعد العواصف الرعدية.",
            keySpecs = listOf("Type 1 / 2 / 3", "Imax 40kA", "تأريض قصير")
        ),

        // ---------------- 3. LOADS, LIGHTING & MOTORS ----------------
        ElectricalSymbol(
            id = "sym_lighting_point",
            nameAr = "مخرج إنارة (مصباح)",
            nameEn = "Lighting Point / Lamp",
            category = SymbolCategory.LOADS_MOTORS,
            standardCode = "IEC 60617-08-10",
            description = "نقطة توصيل لمصباح سقفي أو جداري أو كشاف سبوت لايت في مخططات التوزيع المعمارية.",
            practicalUse = "توزيع نقاط الإنارة وحساب الأحمال والمسارات داخل الغرف والممرات.",
            symbolType = "LIGHTING",
            terminals = "الراجع من المفتاح (L) + النيوترال (N) + التأريض للأجسام المعدنية",
            wiringNotes = "ترتبط مجموعة مصابيح عادة بخط واحد بمساحة مقطع 1.5 مم² وقاطع حماية 10A.",
            commonMistake = "توصيل عدد كبير من الكشافات العالية القدرة على خط إنارة واحد دون حساب التيار الكلي.",
            keySpecs = listOf("سلك 1.5 مم²", "قاطع 10A", "IEC X-Circle")
        ),
        ElectricalSymbol(
            id = "sym_socket_earth",
            nameAr = "مقبس حائط مؤرض (بريزة)",
            nameEn = "Socket Outlet with Earth",
            category = SymbolCategory.LOADS_MOTORS,
            standardCode = "IEC 60617-11-13",
            description = "مخرج كهربائي قياسي يحتوي على الفاز والنيوترال ومربط تأريض وقائي لحماية مستخدمي الأجهزة.",
            practicalUse = "مخططات القوى السكنية لتغذية الأجهزة المنزلية والمكتبية.",
            symbolType = "SOCKET_EARTH",
            terminals = "L (فاز) · N (نيوترال) · PE (أرضي بالمنتصف)",
            wiringNotes = "يُغذى خط المقابس العادية عادة بسلك 2.5 مم² وقاطع 16A، وتُفصل مقابس المطبخ والسخان بخطوط مستقلة.",
            commonMistake = "ترك خط التأريض غير متصل أو تغذية سخان ومكواة معاً من مقبس واحد عبر مشترك رديء.",
            keySpecs = listOf("سلك 2.5 مم²", "قاطع 16A", "مؤرض PE")
        ),
        ElectricalSymbol(
            id = "sym_motor_3p",
            nameAr = "محرك حثي ثلاثي الأطوار",
            nameEn = "Three-Phase Induction Motor",
            category = SymbolCategory.LOADS_MOTORS,
            standardCode = "IEC 60617-06-04",
            description = "محرك كهربائي يعمل بجهد ثلاثي الطور (380V/400V) لتوليد حركة دورانية مستمرة للمضخات والضواغط.",
            practicalUse = "مخططات القوى الصناعية، دوائر التشغيل المباشر DOL، وستار-دلتا.",
            symbolType = "MOTOR",
            terminals = "U1-V1-W1 و U2-V2-W2 + برغي التأريض الهيكلي",
            wiringNotes = "يمكن عكس اتجاه دوران المحرك ثلاثي الطور بتبديل أي فازين من أطراف التغذية.",
            commonMistake = "تشغيل المحرك بتوصيلة دلتا على جهد غير مناسب يؤدي إلى احتراق الملفات خلال ثوانٍ.",
            keySpecs = listOf("3~ 380/400V", "Star / Delta", "حماية حرارية")
        ),
        ElectricalSymbol(
            id = "sym_bell",
            nameAr = "جرس / صافرة تنبيه",
            nameEn = "Electric Bell / Buzzer",
            category = SymbolCategory.LOADS_MOTORS,
            standardCode = "IEC 60617-08-10",
            description = "مخرج صوتي للتنبيه أو الإخطار بوجود عطل أو وصول زائر عبر ضاغط أو دائرة إنذار.",
            practicalUse = "أجراس الأبواب ومنبهات أعطال اللوحات الكهربائية الصناعية.",
            symbolType = "BELL",
            terminals = "طرفا تغذية الملف (حسب الجهد 12V أو 220V)",
            wiringNotes = "في أجراس المنازل يُفضّل تغذيتها عبر محول خفض آمن (12V أو 24V) بعيداً عن جهد الشبكة المباشر.",
            commonMistake = "توصيل جرس 12V مباشرة على خط 220V دون محول يؤدي لتلفه فوراً.",
            keySpecs = listOf("12V / 220V", "دوائر إنذار", "نصف دائرة")
        ),
        ElectricalSymbol(
            id = "sym_heater",
            nameAr = "عنصر تسخين كهربائي (سخان)",
            nameEn = "Heating Element",
            category = SymbolCategory.LOADS_MOTORS,
            standardCode = "IEC 60617-04-01",
            description = "حمل مقاومي يحول الطاقة الكهربائية إلى حرارة مباشرة في السخانات والأفران الصناعية.",
            practicalUse = "مخططات السخانات، مجففات الهواء، وأجهزة التحكم في الحرارة (PID).",
            symbolType = "HEATER",
            terminals = "طرفا التغذية مع توصيل أرضي إلزامي للغلاف المعدني",
            wiringNotes = "يُصنّف السخان كحمل عالٍ يحتاج قاطعاً ومقطع سلك مستقلين (عادة 4 مم² لسخان المياه الكبير) مع قاطع تفاضلي.",
            commonMistake = "تشغيل السخان دون تأريض فعال أو دون مفتاح مزدوج القطب (DP Switch).",
            keySpecs = listOf("حمل مقاومي", "PF ≈ 1.0", "خط مستقل")
        ),

        // ---------------- 4. BASIC COMPONENTS ----------------
        ElectricalSymbol(
            id = "sym_transformer",
            nameAr = "محول كهربائي",
            nameEn = "Power / Control Transformer",
            category = SymbolCategory.COMPONENTS,
            standardCode = "IEC 60617-06-09",
            description = "جهاز كهرومغناطيسي يرفع أو يخفض الجهد المتردد (AC) عبر الحث المتبادل بين الملف الابتدائي والثانوي مع عزل كهربائي.",
            practicalUse = "محولات خفض دوائر التحكم (380/220V إلى 24V)، محولات الأجراس، وشبكات التوزيع.",
            symbolType = "TRANSFORMER",
            terminals = "الملف الابتدائي (Primary) · الملف الثانوي (Secondary)",
            wiringNotes = "يجب تأمين حماية منفصلة (فيوز أو قاطع) على كل من الجانب الابتدائي والجانب الثانوي.",
            commonMistake = "محاولة تشغيل المحول على تيار مستمر (DC) يؤدي لاحتراق ملفاته لغياب الممانعة الحثية.",
            keySpecs = listOf("AC فقط", "عزل غلفاني", "VA / kVA")
        ),
        ElectricalSymbol(
            id = "sym_resistor",
            nameAr = "مقاومة كهربائية ثابتة",
            nameEn = "Fixed Resistor",
            category = SymbolCategory.COMPONENTS,
            standardCode = "IEC 60617-04-01",
            description = "عنصر سلبي يعيق مرور التيار الكهربائي لتحديد شدته أو تقسيم الجهد داخل الدوائر.",
            practicalUse = "حماية الليدات (LED)، دوائر تقسيم الجهد، ومقاومات التحديد في بطاقات التحكم.",
            symbolType = "RESISTOR",
            terminals = "غير مستقطبة (يمكن تركيبها بأي اتجاه)",
            wiringNotes = "احسب القدرة المبددة دائماً (P = I² × R) واختر مقاومة ذات قدرة حرارية ضعف الناتج للأمان.",
            commonMistake = "اختيار قيمة أوم صحيحة لكن بقدرة واط صغيرة يؤدي إلى سخونتها واحتراقها.",
            keySpecs = listOf("Ω / kΩ / MΩ", "غير مستقطبة", "0.25W – 5W")
        ),
        ElectricalSymbol(
            id = "sym_potentiometer",
            nameAr = "مقاومة متغيرة (Potentiometer)",
            nameEn = "Potentiometer / Variable Resistor",
            category = SymbolCategory.COMPONENTS,
            standardCode = "IEC 60617-04-01",
            description = "مقاومة مزودة بمؤشر منزلق يسمح بتغيير قيمة المقاومة أو الجهد الخرج يدوياً بسلاسة.",
            practicalUse = "تغيير سرعة المحركات عبر الإنفرتر (VFD)، ضبط الصوت، ومعايرة دوائر التحكم.",
            symbolType = "POTENTIOMETER",
            terminals = "طرفان ثابتان (1-3) وطرف منزلق أوسط (2 - Wiper)",
            wiringNotes = "في دوائر الإنفرتر تُوصَل الأطراف الثلاثة إلى (+10V / AI1 / GND) للتحكم في التردد بسلاسة.",
            commonMistake = "استخدام مقاومة متغيرة كمنظم لحمل تيار عالٍ مباشرة يسبب تلفها وتصاعد الدخان.",
            keySpecs = listOf("3 أطراف", "5kΩ – 10kΩ", "تحكم تناظري")
        ),
        ElectricalSymbol(
            id = "sym_capacitor",
            nameAr = "مكثف كهربائي (Capacitor)",
            nameEn = "Capacitor",
            category = SymbolCategory.COMPONENTS,
            standardCode = "IEC 60617-04-02",
            description = "عنصر يخزن الطاقة مؤقتاً في مجال كهربائي لتصحيح معامل القدرة، بدء المحركات، أو تنعيم التيار.",
            practicalUse = "مكثفات تشغيل وإقلاع المحركات أحادية الطور، ولوحات تحسين معامل القدرة (PFC).",
            symbolType = "CAPACITOR",
            terminals = "لوحان متوازيان — انتبه للقطبية في المكثفات الكيميائية DC",
            wiringNotes = "قم بتفريغ المكثف بأمان بمقاومة تفريغ قبل لمسه أو قياسه بالملتيميتر.",
            commonMistake = "عكس قطبية المكثف الكيميائي أو تجاوز جهده المقنن قد يسبب انفجاره.",
            keySpecs = listOf("µF / mF", "400V–450V AC", "يحتاج تفريغ")
        ),
        ElectricalSymbol(
            id = "sym_inductor",
            nameAr = "ملف حث / محاثة (Inductor)",
            nameEn = "Inductor / Coil",
            category = SymbolCategory.COMPONENTS,
            standardCode = "IEC 60617-04-03",
            description = "عنصر يخزن الطاقة في مجال مغناطيسي ويعارض التغيرات المفاجئة في شدة التيار الكهربائي.",
            practicalUse = "مرشحات التنعيم، خانقات الإنارة الفلورسنت، ومحولات الدوائر التبديلية.",
            symbolType = "INDUCTOR",
            terminals = "طرفا ملف غير مستقطبين",
            wiringNotes = "عند فصل ملف يعمل بالتيار المستمر ينشأ جهد عكسي مرتفع؛ يُستخدم دايود حماية (Flyback).",
            commonMistake = "نسيان دايود الحماية مع الملفات يسبب تلف الترانزستورات أو مخارج الـ PLC.",
            keySpecs = listOf("mH / µH", "حقل مغناطيسي", "غير مستقطب")
        ),

        // ---------------- 5. ELECTRONICS & POWER ----------------
        ElectricalSymbol(
            id = "sym_diode",
            nameAr = "دايود / ثنائي تقويم",
            nameEn = "Rectifier Diode",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-05-03",
            description = "عنصر شبه موصل يسمح بمرور التيار في اتجاه واحد فقط (من الأنود إلى الكاثود) ويمنعه في العكس.",
            practicalUse = "تحويل التيار المتردد إلى مستمر وحماية الدوائر من عكس القطبية.",
            symbolType = "DIODE",
            terminals = "الأنود (+) ← الكاثود (-) المميّز بشريط فضي",
            wiringNotes = "يهبط الجهد بحوالي 0.7V عبر دايود السيليكون عند التوصيل الأمامي.",
            commonMistake = "عكس اتجاه الدايود في دوائر الحماية يتسبب في قصر مباشر عند تشغيل المصدر.",
            keySpecs = listOf("0.7V هبوط", "مستقطب", "1N4007 شائع")
        ),
        ElectricalSymbol(
            id = "sym_led",
            nameAr = "ثنائي باعث للضوء (LED)",
            nameEn = "Light Emitting Diode",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-05-03",
            description = "دايود يبعث ضوءاً عند انحيازه أمامياً بكفاءة عالية واستهلاك طاقة منخفض جداً.",
            practicalUse = "لمبات البيان والإشارة على اللوحات، الإضاءة الحديثة، والشاشات.",
            symbolType = "LED",
            terminals = "الطرف الأطول: أنود (+) · الطرف الأقصر/الحافة المسطحة: كاثود (-)",
            wiringNotes = "يحتاج دائماً مقاومة على التوالي لتحديد التيار (عادة 10–20mA)؛ استخدم حاسبة قانون أوم بالمتطبيق!",
            commonMistake = "توصيل الليد مباشرة بمصدر 5V أو 12V دون مقاومة يحرقه خلال أجزاء من الثانية.",
            keySpecs = listOf("1.8V–3.3V", "10–20mA", "مستقطب")
        ),
        ElectricalSymbol(
            id = "sym_zener",
            nameAr = "دايود زينر (Zener Diode)",
            nameEn = "Zener Voltage Reference Diode",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-05-03",
            description = "ثنائي خاص مصمم للعمل في منطقة الانحياز العكسي لتثبيت الجهد عند قيمة دقيقة محددة.",
            practicalUse = "منظمات الجهد البسيطة وحماية مداخل الحساسات الدقيقة من ارتفاع الجهد.",
            symbolType = "ZENER",
            terminals = "يعمل عادة بانحياز عكسي مع مقاومة تحديد تيار",
            wiringNotes = "يُوصَل على التوازي مع الحمل المطلوب تثبيت جهده، ومسبوقاً بمقاومة تسلسلية.",
            commonMistake = "تركيبه دون مقاومة تحديد تيار يؤدي لتلفه بسبب مرور تيار عكسي مفرط.",
            keySpecs = listOf("تثبيت الجهد", "انحياز عكسي", "3.3V–24V")
        ),
        ElectricalSymbol(
            id = "sym_transistor",
            nameAr = "ترانزستور ثنائي القطب (NPN)",
            nameEn = "NPN Bipolar Transistor",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-05-04",
            description = "مفتاح إلكتروني ومضخم تيار يتحكم في تيار كبير بين المجمع والباعث بواسطة تيار صغير على القاعدة.",
            practicalUse = "تشغيل الريليهات من المتحكمات الدقيقة (Arduino / PLC) وتضخيم الإشارات.",
            symbolType = "TRANSISTOR_NPN",
            terminals = "القاعدة B · المجمع C · الباعث E (السهم خارجاً)",
            wiringNotes = "أضف مقاومة على طرف القاعدة لحماية مخرج المتحكم وتحديد تيار التشبع.",
            commonMistake = "الخلط بين ترتيب أرجل الترانزستور (EBC vs CBE) حسب رقم القطعة.",
            keySpecs = listOf("B / C / E", "مفتاح / مضخم", "سهم للخارج")
        ),
        ElectricalSymbol(
            id = "sym_bridge",
            nameAr = "قنطرة تقويم (Bridge Rectifier)",
            nameEn = "Full-Wave Bridge Rectifier",
            category = SymbolCategory.ELECTRONICS,
            standardCode = "IEC 60617-05-03",
            description = "وحدة تضم 4 دايودات لتحويل الموجة الكاملة من التيار المتردد AC إلى تيار مستمر نابض DC.",
            practicalUse = "مزودات الطاقة (Power Supplies)، شواحن البطاريات، ومغذيات ملفات الفرامل.",
            symbolType = "BRIDGE",
            terminals = "دخلي متردد (~ / ~) · خرجي مستمر (+ / -)",
            wiringNotes = "يُتبع عادة بمكثف تنعيم كبير لتقليل التموج (Ripple) في جهد الخرج المستمر.",
            commonMistake = "عكس توصيل أطراف التيار المتردد مع خرج + و - يتلف القنطرة فوراً.",
            keySpecs = listOf("AC ← DC", "4 دايودات", "مع مكثف تنعيم")
        ),

        // ---------------- 6. SOURCES & METERS ----------------
        ElectricalSymbol(
            id = "sym_ac_source",
            nameAr = "مصدر جهد متردد (AC)",
            nameEn = "AC Voltage Source",
            category = SymbolCategory.SOURCES_METERS,
            standardCode = "IEC 60617-02-02",
            description = "مصدر طاقة تتبدل قطبيته بشكل دوري جيبي بتردد ثابت (50Hz أو 60Hz) كشبكة الكهرباء العامة.",
            practicalUse = "بداية مخططات التغذية الكهربائية واللوحات والمحولات.",
            symbolType = "AC_SOURCE",
            terminals = "L (فاز) + N (نيوترال) أو L1/L2/L3 ثلاثي الطور",
            wiringNotes = "تُحدد قيمة الجهد الفعال (RMS) والتردد بجانب الرمز مثل 220V / 50Hz.",
            commonMistake = "إهمال التحقق من فرق التردد (50Hz مقابل 60Hz) عند تشغيل المحركات المستوردة.",
            keySpecs = listOf("50 / 60 Hz", "220V / 380V", "موجة جيبية")
        ),
        ElectricalSymbol(
            id = "sym_dc_source",
            nameAr = "مصدر جهد مستمر / بطارية (DC)",
            nameEn = "DC Battery / Power Source",
            category = SymbolCategory.SOURCES_METERS,
            standardCode = "IEC 60617-06-15",
            description = "مصدر طاقة ذو قطبية ثابتة (+ / -) لتغذية الإلكترونيات وأنظمة الطاقة الشمسية والبطاريات.",
            practicalUse = "دوائر التحكم 24V DC، أنظمة الإنذار الاحتياطية، والسيارات.",
            symbolType = "DC_SOURCE",
            terminals = "الخط الأطول: موجب (+) · الخط الأقصر السميك: سالب (-)",
            wiringNotes = "التحقق من القطبية إلزامي قبل التشغيل واستخدام فيوز DC مخصص.",
            commonMistake = "استخدام قاطع AC عادي على دوائر DC ذات الجهد العالي يسبب استمرار القوس الكهربائي.",
            keySpecs = listOf("قطبية ثابتة", "12V / 24V / 48V", "فيوز DC")
        ),
        ElectricalSymbol(
            id = "sym_voltmeter",
            nameAr = "جهاز قياس الجهد (فولتميتر V)",
            nameEn = "Voltmeter",
            category = SymbolCategory.SOURCES_METERS,
            standardCode = "IEC 60617-08-01",
            description = "عداد لقياس فرق الجهد الكهربائي بين نقطتين داخل الدائرة أو بين أطوار اللوحة الرئيسية.",
            practicalUse = "واجهات لوحات التوزيع الرئيسية ومراقبة استقرار جهد التغذية.",
            symbolType = "VOLTMETER",
            terminals = "يُوصَل على التوازي (Parallel) عبر النقطتين المراد قياسهما",
            wiringNotes = "يفضّل إضافة فيوز صغير أو مفتاح اختيار (Selector Switch) قبل الفولتميتر.",
            commonMistake = "توصيل الفولتميتر على التوالي يوقف عمل الحمل بالكامل.",
            keySpecs = listOf("توصيل توازي", "رمز V", "AC / DC")
        ),
        ElectricalSymbol(
            id = "sym_ammeter",
            nameAr = "جهاز قياس التيار (أميتر A)",
            nameEn = "Ammeter",
            category = SymbolCategory.SOURCES_METERS,
            standardCode = "IEC 60617-08-01",
            description = "عداد لقياس شدة التيار المار في الدائرة أو الحمل، وغالباً يُربط عبر محول تيار (CT) في اللوحات الكبيرة.",
            practicalUse = "متابعة حمل المحركات واللوحات الرئيسية لمنع زيادة التحميل.",
            symbolType = "AMMETER",
            terminals = "يُوصَل على التوالي (Series) أو عبر أطراف S1/S2 لمحول التيار CT",
            wiringNotes = "لا تترك الدائرة الثانوية لمحول التيار CT مفتوحة أبداً أثناء مرور تيار رئيسي.",
            commonMistake = "توصيل الأميتر مباشرة على التوازي مع المصدر يسبب قفلة خطيرة وتلف الجهاز.",
            keySpecs = listOf("توصيل توالي", "رمز A", "مع CT للكبار")
        ),
        ElectricalSymbol(
            id = "sym_energy_meter",
            nameAr = "عداد استهلاك الطاقة (kWh)",
            nameEn = "Kilowatt-Hour Energy Meter",
            category = SymbolCategory.SOURCES_METERS,
            standardCode = "IEC 60617-08-04",
            description = "جهاز يقيس إجمالي الطاقة الكهربائية المستهلكة مع الزمن بوحدة الكيلوواط ساعة.",
            practicalUse = "نقطة الدخول الرئيسية قبل لوحة التوزيع لقياس الاستهلاك المنزلي أو الصناعي.",
            symbolType = "ENERGY_METER",
            terminals = "دخل من الشبكة ← خرج نحو القاطع الرئيسي",
            wiringNotes = "تأكد من عدم عكس أطراف الدخل والخرج أو تخطي العداد لأسباب فنية وقانونية.",
            commonMistake = "عدم شد مسامير التوصيل الرئيسية بالعداد يسبب ذوبان الغلاف البلاستيكي من الحرارة.",
            keySpecs = listOf("kWh", "أحادي / ثلاثي", "نقطة الدخول")
        ),

        // ---------------- 7. PANELS & SCHEMATICS ----------------
        ElectricalSymbol(
            id = "sym_db_panel",
            nameAr = "لوحة توزيع كهربائية (DB)",
            nameEn = "Distribution Board / Panel",
            category = SymbolCategory.PANELS_SCHEMATICS,
            standardCode = "IEC 60617-11-01",
            description = "المجمع الرئيسي أو الفرعي الذي يستقبل الكابل المغذي ويوزعه عبر القواطع على دوائر الإنارة والمقابس والأحمال.",
            practicalUse = "المساقط المعمارية والمخططات الأحادية (Single-Line Diagrams) لتحديد موقع التغذية.",
            symbolType = "DB_PANEL",
            terminals = "تضم القاطع الرئيسي + RCD + قواطع فرعية + بارة N و PE",
            wiringNotes = "احتفظ دائماً بدليل مطبوع (Panel Schedule) يوضح كل قاطع والدائرة التي يغذيها.",
            commonMistake = "حشو اللوحة بالأسلاك دون قنوات تنظيم أو عدم ترك مساحة احتياطية 20% للتوسعات.",
            keySpecs = listOf("مخطط أحادي", "قواطع + بارات", "ملصقات دوائر")
        ),
        ElectricalSymbol(
            id = "sym_junction_box",
            nameAr = "بواط تجميع وتفريع (Junction Box)",
            nameEn = "Junction / Pull Box",
            category = SymbolCategory.PANELS_SCHEMATICS,
            standardCode = "IEC 60617-11-02",
            description = "صندوق عازل أو معدني تُجمع داخله وصلات الأسلاك أو تتفرع منه المسارات نحو المفاتيح والمخارج.",
            practicalUse = "التمديدات الجدارية والسقفية لتسهيل الصيانة وسحب الأسلاك مستقبلاً.",
            symbolType = "JUNCTION_BOX",
            terminals = "تُربط الأسلاك داخله بروابط معزولة (Wago / Terminal Blocks)",
            wiringNotes = "يجب أن يكون البواط قابلاً للوصول دائماً للصيانة وألا يُدفن تماماً خلف الديكور المغلق.",
            commonMistake = "تكديس الأسلاك وعمل وصلات بشريط لاصق رديء بدلاً من الموصلات المعتمدة.",
            keySpecs = listOf("IP44 / IP65", "قابل للوصول", "روابط Wago")
        )
    )

    private val schematicDiagramsBase: List<SchematicDiagram> = listOf(
        SchematicDiagram(
            id = "sch_single_light",
            titleAr = "دائرة إنارة بمفتاح أحادي القطب",
            titleEn = "Single-Pole Lighting Circuit",
            standardRef = "IEC 60617",
            summary = "أبسط مخطط إنارة عملي للتحكم في مصباح واحد من مكان واحد مع وضع المفتاح على سلك الفاز.",
            diagramType = "SINGLE_LIGHT",
            symbolIds = listOf("sym_mcb", "sym_switch_1p", "sym_lighting_point", "sym_earth_ground"),
            steps = listOf(
                "يخرج سلك الفاز (أحمر/بني) من قاطع الإنارة MCB (10A) مباشرة إلى طرف الدخل (L) في المفتاح.",
                "يخرج سلك الراجع من طرف (L1) بالمفتاح ويتصل مباشرة بطرف المصباح.",
                "يتصل سلك النيوترال (أزرق) من بارة التوزيع مباشرة إلى الطرف الآخر للمصباح دون المرور بالمفتاح.",
                "يُوصل سلك التأريض (أخضر/أصفر) بالهيكل المعدني للمصباح إن وجد."
            ),
            notes = "مقطع السلك القياسي 1.5 مم² نحاس، وتأكد دائماً من اختبار انطفاء الجهد على الدواية عند فصل المفتاح."
        ),
        SchematicDiagram(
            id = "sch_two_way",
            titleAr = "دائرة طرف سلم (تحكم من مكانين)",
            titleEn = "Two-Way Staircase Switching",
            standardRef = "IEC 60617",
            summary = "تشغيل وإطفاء نفس المصباح من نقطتين مختلفتين (أسفل وأعلى السلم أو طرفي الممر).",
            diagramType = "TWO_WAY",
            symbolIds = listOf("sym_mcb", "sym_switch_2way", "sym_lighting_point"),
            steps = listOf(
                "يدخل سلك الفاز القادم من القاطع في الطرف المشترك (COM) للمفتاح الأول.",
                "يُوصل خطا الربط (L1 مع L1) و(L2 مع L2) مباشرة بين المفتاح الأول والمفتاح الثاني.",
                "يخرج الطرف المشترك (COM) من المفتاح الثاني إلى طرف المصباح.",
                "يعود النيوترال من المصباح مباشرة إلى بارة النيوترال في اللوحة."
            ),
            notes = "استخدم ألوان أسلاك واضحة ومميزة لخطوط التبادل (Travelers) لتسهيل تتبع الدائرة عند الصيانة."
        ),
        SchematicDiagram(
            id = "sch_dol_motor",
            titleAr = "دائرة تحكم تشغيل محرك مباشر (DOL)",
            titleEn = "Direct-On-Line Motor Control",
            standardRef = "IEC 60617",
            summary = "دائرة التحكم الكلاسيكية لتشغيل وإيقاف محرك عبر كونتاكتور وحماية حرارية وزر طوارئ.",
            diagramType = "DOL_CONTROL",
            symbolIds = listOf("sym_fuse", "sym_estop_nc", "sym_overload", "sym_push_no", "sym_relay_contactor"),
            steps = listOf(
                "يمر خط التحكم عبر فيوز حماية صغير ثم نقطة (95-96 NC) في الأوفرلود الحراري.",
                "بعدها يمر عبر زر الطوارئ أو الإيقاف الأحمر (STOP NC) على التوالي.",
                "يدخل إلى زر التشغيل الأخضر (START NO) الموصول على التوازي مع نقطة التثبيت الذاتي (13-14 NO).",
                "يغذي خرج الزرين ملف الكونتاكتور (A1)، بينما يتصل (A2) بالنيوترال أو طرف التحكم الآخر."
            ),
            notes = "تُستخدم هذه الدائرة للمحركات الصغيرة والمتوسطة، وللمحركات الكبيرة يُفضّل ستار-دلتا أو سوفت ستارتر."
        ),
        SchematicDiagram(
            id = "sch_home_db",
            titleAr = "مخطط أحادي للوحة توزيع منزلية",
            titleEn = "Single-Phase DB Single-Line Diagram",
            standardRef = "IEC 60617",
            summary = "البنية القياسية للوحة التوزيع المنزلية من عداد الطاقة حتى قواطع الإنارة والمقابس والتأريض.",
            diagramType = "HOME_DB",
            symbolIds = listOf("sym_energy_meter", "sym_mcb", "sym_rcd", "sym_spd", "sym_earth_ground"),
            steps = listOf(
                "يصل كابل التغذية الرئيسي من عداد الطاقة (kWh) إلى القاطع الرئيسي للوحة.",
                "يمر التيار عبر مانع الصواعق والجهد الزائد (SPD) المربوط بأقصر مسار مع بارة التأريض PE.",
                "يُوزع الخط إلى قواطع تفاضلية (RCD 30mA) لحماية المقابس والمناطق الرطبة.",
                "تتفرع القواطع الفرعية (MCB): 10A للإنارة، 16A للمقابس، 20A–32A للمكيفات والسخان."
            ),
            notes = "اترك 20% من فراغات اللوحة احتياطية للتوسعات المستقبلية وثبّت ملصق تعريف واضحاً لكل قاطع."
        )
    )

    private val baseDiagrams: List<SchematicDiagram> = schematicDiagramsBase

    val allSymbols: List<ElectricalSymbol> by lazy {
        val enriched = baseSymbols.map { sym ->
            if (sym.ansiCode.isBlank()) {
                sym.copy(ansiCode = ExtendedSymbolsCatalog.ansiCodeBySymbolId[sym.id].orEmpty())
            } else sym
        }
        enriched + ExtendedSymbolsCatalog.extraSymbols
    }

    val schematicDiagrams: List<SchematicDiagram> by lazy {
        baseDiagrams + ExtendedSymbolsCatalog.extraDiagrams
    }

    fun findById(id: String): ElectricalSymbol? = allSymbols.firstOrNull { it.id == id }
}
