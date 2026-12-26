package com.example.data.model

import android.graphics.Bitmap
import java.util.UUID

enum class MessageSender {
    USER,
    GEMINI
}

enum class ChatSpecialtyMode(
    val labelAr: String,
    val promptHint: String
) {
    GENERAL(
        labelAr = "عام",
        promptHint = ""
    ),
    CALCULATIONS(
        labelAr = "حسابات الدوائر",
        promptHint = "سياق التخصص: حسابات الدوائر الكهربائية. اعرض الحل بخطوات منظمة: المعطيات ← القانون المستخدم ← التعويض الرقمي ← النتيجة النهائية بالوحدة القياسية ← ملاحظة عملية أو تحقق من السلامة."
    ),
    TROUBLESHOOTING(
        labelAr = "تشخيص الأعطال",
        promptHint = "سياق التخصص: تشخيص الأعطال الكهربائية. رتب الأسباب المحتملة، ابدأ بإجراءات السلامة والعزل (LOTO)، ثم خطوات الفحص بأدوات القياس والحل الجذري."
    ),
    CONTROL_PLC(
        labelAr = "التحكم وPLC",
        promptHint = "سياق التخصص: دوائر التحكم الكلاسيكي وPLC والمحركات. وضّح مكونات دائرة القدرة والتحكم، وظيفة كل عنصر، ونصائح الحماية والتشغيل."
    )
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val modelLabel: String? = null,
    val attachedImage: Bitmap? = null,
    val failedPrompt: String? = null,
    val failedMode: ChatSpecialtyMode = ChatSpecialtyMode.GENERAL
)
