package result

import llm.LlmClient
import llm.LlmRequestConfig

class TemperatureComparisonRunner(
    private val llmClient: LlmClient,
) {

    suspend fun run(prompt: String): List<TemperatureComparisonResult> {
        return TEMPERATURE_VALUES.map { temperature ->
            val answer = llmClient.ask(
                prompt = prompt,
                requestConfig = LlmRequestConfig(
                    temperature = temperature,
                    systemPrompt = null,
                ),
            )

            TemperatureComparisonResult(
                temperature = temperature,
                prompt = prompt,
                answer = answer.content,
                totalTokens = answer.totalTokens,
            )
        }
    }

    private companion object {
        val TEMPERATURE_VALUES = listOf(0.0, 0.7, 1.2, 2.0)
    }
}