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

        val messages = buildList {
            requestConfig.systemPrompt
                ?.takeIf { it.isNotBlank() }
                ?.let { systemPrompt ->
                    add(
                        ChatMessageDto(
                            role = "system",
                            content = systemPrompt,
                        )
                    )
                }

            add(
                ChatMessageDto(
                    role = "user",
                    content = userContent,
                )
            )
        }

        val request = ChatCompletionRequestDto(
            model = requestConfig.model,
            messages = messages,
            stream = false,
            maxTokens = requestConfig.maxTokens,
            temperature = requestConfig.temperature,
        )

        val httpResponse = api.createChatCompletion(
            authorization = "Bearer ${apiKey.trim()}",
            request = request,
        )

        if (!httpResponse.isSuccessful) {
            val errorBody = httpResponse.errorBody()?.string()
            error("HTTP ${httpResponse.code()}: ${errorBody.orEmpty()}")
        }

        val response = httpResponse.body()
            ?: error("Empty response body")

        val answer = response.choices
            .firstOrNull()
            ?.message
            ?.content
            ?: error("Response does not contain assistant message")

        return LlmAnswer(
            content = answer,
            promptTokens = response.usage?.promptTokens,
            completionTokens = response.usage?.completionTokens,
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
}

data class LlmAnswer(
    val content: String,
    val promptTokens: Int?,
    val completionTokens: Int?,
    val totalTokens: Int?,
)