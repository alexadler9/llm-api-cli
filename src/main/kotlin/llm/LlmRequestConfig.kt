package llm

data class LlmRequestConfig(
    val model: String = "deepseek-chat",
    val maxTokens: Int? = null,
    val temperature: Double? = null,
    val systemPrompt: String? = DEFAULT_SYSTEM_PROMPT,
) {

    companion object {
        const val DEFAULT_SYSTEM_PROMPT =
            "Ты полезный технический ассистент. " +
                    "Отвечай на русском языке. " +
                    "Давай практичные, точные и проверяемые ответы."
    }
}