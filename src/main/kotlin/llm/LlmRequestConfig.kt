package llm

data class LlmRequestConfig(
    val model: String = "deepseek-chat",
    val maxTokens: Int? = null,
)