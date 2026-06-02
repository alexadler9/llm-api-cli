package llm

data class ResponseControlConfig(
    val formatInstruction: String? = null,
    val completionInstruction: String? = null,
)