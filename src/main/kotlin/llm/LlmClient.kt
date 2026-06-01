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
        config: LlmRequestConfig = LlmRequestConfig(),
    ): LlmAnswer {
        val request = ChatCompletionRequestDto(
            model = config.model,
            messages = listOf(
                ChatMessageDto(
                    role = "system",
                    content = "Answer briefly in English. Maximum 2 sentences.",
                ),
                ChatMessageDto(
                    role = "user",
                    content = prompt,
                ),
            ),
            stream = false,
            maxTokens = config.maxTokens,
        )

        val response = api.createChatCompletion(
            authorization = "Bearer $apiKey",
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
}

data class LlmAnswer(
    val content: String,
    val totalTokens: Int?,
)