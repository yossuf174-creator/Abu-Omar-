package com.example.data.model

enum class QuizTopic(
    val titleAr: String,
    val descriptionAr: String,
    val promptTopic: String
) {
    MIXED(
        titleAr = "شامل ومتنوع",
        descriptionAr = "مزيج من الحسابات والتمديدات والتحكم والسلامة",
        promptTopic = "مزيج شامل من الهندسة الكهربائية العملية والنظرية (قانون أوم، القدرة، التمديدات، المحركات، الحماية، والمقاومات)"
    ),
    OHMS_POWER(
        titleAr = "قانون أوم والقدرة",
        descriptionAr = "الجهد، التيار، المقاومة، AC/DC ومعامل القدرة",
        promptTopic = "قانون أوم وحسابات القدرة والطاقة (DC و AC أحادي الطور وثلاثي الطور، معامل القدرة PF، والقدرة الظاهرية والفعالة)"
    ),
    RESIDENTIAL_WIRING(
        titleAr = "التمديدات واللوحات",
        descriptionAr = "مقاسات الكابلات، القواطع، هبوط الجهد، والتأريض",
        promptTopic = "التمديدات الكهربائية المنزلية والصناعية ولوحات التوزيع (اختيار مقاس السلك mm²، القواطع MCB/RCD/RCBO، هبوط الجهد، ونظام التأريض PE)"
    ),
    MOTORS_CONTROL(
        titleAr = "المحركات والتحكم",
        descriptionAr = "DOL، ستار دلتا، الكونتاكتور، الأوفرلود، وPLC",
        promptTopic = "المحركات الكهربائية الحثية ودوائر التحكم الكلاسيكي وPLC (البدء المباشر DOL، ستار دلتا Star-Delta، عكس الحركة، الكونتاكتور، والأوفرلود الحراري)"
    ),
    PROTECTION_SAFETY(
        titleAr = "الحماية والسلامة",
        descriptionAr = "قواعد LOTO، معايير IEC/NEC، ومعدات الوقاية",
        promptTopic = "السلامة الكهربائية وإجراءات الحماية القياسية (LOTO، معدات الوقاية الشخصية PPE، القاطع التفاضلي 30mA، مانع الصواعق SPD، ومسافات الأمان)"
    ),
    RESISTORS_ELECTRONICS(
        titleAr = "المقاومات والإلكترونيات",
        descriptionAr = "ألوان المقاومات، المكثفات، الدايود، والقياسات",
        promptTopic = "قراءة ألوان المقاومات، التوصيل على التوالي والتوازي، المكثفات، الملتيميتر وقياس الاستمرارية، وأساسيات الإلكترونيات الكهربائية"
    )
}

enum class QuizDifficulty(
    val titleAr: String,
    val levelDesc: String,
    val promptHint: String
) {
    BEGINNER(
        titleAr = "طالب / مبتدئ",
        levelDesc = "أساسيات ومفاهيم مباشرة",
        promptHint = "مستوى مبتدئ (طالب كهرباء): أسئلة واضحة ومباشرة في الأساسيات والمفاهيم الجوهرية وحسابات بسيطة بدون تعقيد."
    ),
    TECHNICIAN(
        titleAr = "فني محترف",
        levelDesc = "تطبيق عملي وأعطال ميدانية",
        promptHint = "مستوى فني كهرباء محترف: سيناريوهات عملية ميدانية، اختيار قواطع وأسلاك، قراءة رموز، وتشخيص أعطال شائعة."
    ),
    ENGINEER(
        titleAr = "مهندس متقدم",
        levelDesc = "تصميم وحسابات AC ومعايير IEC",
        promptHint = "مستوى مهندس كهرباء متقدم: حسابات ثلاثية الطور، معامل قدرة، حماية تفاضلية، معايير IEC/NEC، وتصاميم دوائر تحكم دقيقة."
    )
}

data class QuizQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val formulaHint: String = "",
    val safetyNote: String = ""
)

data class GeneratedQuizPayload(
    val quizTitle: String,
    val questions: List<QuizQuestion>,
    val modelLabel: String
)

data class QuizAnswerRecord(
    val question: QuizQuestion,
    val selectedIndex: Int,
    val isCorrect: Boolean
)
