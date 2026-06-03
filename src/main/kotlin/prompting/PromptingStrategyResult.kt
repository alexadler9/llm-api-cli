package prompting

data class PromptingStrategyResult(
    val title: String,
    val prompt: String,
    val answer: String,
    val totalTokens: Int?,
)