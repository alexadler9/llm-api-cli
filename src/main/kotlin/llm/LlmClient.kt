package llm

import llm.api.DeepSeekApi
import llm.api.dto.ChatCompletionRequestDto
import llm.api.dto.ChatMessageDto

class LlmClient(
    private val api: DeepSeekApi,
    private val apiKey: String,
) {

    suspend fun ask(
        prompt: String,
        requestConfig: LlmRequestConfig = LlmRequestConfig(),
        responseControlConfig: ResponseControlConfig = ResponseControlConfig(),
    ): LlmAnswer {
        val userContent = buildUserContent(
            prompt = prompt,
            responseControlConfig = responseControlConfig,
        )

        val request = ChatCompletionRequestDto(
            model = requestConfig.model,
            messages = listOf(
                ChatMessageDto(
                    role = "system",
                    content = DEFAULT_SYSTEM_PROMPT,
                ),
                ChatMessageDto(
                    role = "user",
                    content = userContent,
                ),
            ),
            stream = false,
            maxTokens = requestConfig.maxTokens,
        )

        val response = api.createChatCompletion(
            authorization = "Bearer ${apiKey.trim()}",
            request = request,
        )

        val answer = response.choices
            .firstOrNull()
            ?.message
            ?.content
            ?: error("Response does not contain assistant message")

        return LlmAnswer(
            content = answer,
            totalTokens = response.usage?.totalTokens,
        )
    }

    private fun buildUserContent(
        prompt: String,
        responseControlConfig: ResponseControlConfig,
    ): String {
        val hasFormatInstruction = !responseControlConfig.formatInstruction.isNullOrBlank()
        val hasCompletionInstruction = !responseControlConfig.completionInstruction.isNullOrBlank()

        if (!hasFormatInstruction && !hasCompletionInstruction) {
            return prompt
        }

        return buildString {
            appendLine(prompt)
            appendLine()
            appendLine("Response rules:")

            responseControlConfig.formatInstruction
                ?.takeIf { it.isNotBlank() }
                ?.let { formatInstruction ->
                    appendLine("- Format: $formatInstruction")
                }

            responseControlConfig.completionInstruction
                ?.takeIf { it.isNotBlank() }
                ?.let { completionInstruction ->
                    appendLine("- Completion: $completionInstruction")
                }
        }
    }

    private companion object {

        const val DEFAULT_SYSTEM_PROMPT =
            "You are a tired software developer with dry humor. " +
                    "Be concise, witty, and technically meaningful."
    }
}

data class LlmAnswer(
    val content: String,
    val totalTokens: Int?,
)