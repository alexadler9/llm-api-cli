package modelcomparison

import llm.LlmClient
import llm.LlmRequestConfig
import kotlin.system.measureTimeMillis

class ModelComparisonRunner(
    private val llmClient: LlmClient,
) {

    suspend fun run(prompt: String): List<ModelComparisonResult> {
        return MODEL_PROFILES.map { modelProfile ->
            runForModel(
                modelProfile = modelProfile,
                prompt = prompt,
            )
        }
    }

    private suspend fun runForModel(
        modelProfile: ModelProfile,
        prompt: String,
    ): ModelComparisonResult {
        var measuredAnswer: llm.LlmAnswer? = null

        return try {
            val responseTimeMs = measureTimeMillis {
                measuredAnswer = llmClient.ask(
                    prompt = prompt,
                    requestConfig = LlmRequestConfig(
                        model = modelProfile.modelId,
                        maxTokens = MAX_TOKENS,
                        systemPrompt = null,
                    ),
                )
            }

            val answer = measuredAnswer
                ?: error("Model returned empty answer")

            ModelComparisonResult(
                label = modelProfile.label,
                modelId = modelProfile.modelId,
                answer = answer.content,
                responseTimeMs = responseTimeMs,
                promptTokens = answer.promptTokens,
                completionTokens = answer.completionTokens,
                totalTokens = answer.totalTokens,
                estimatedCostUsd = calculateCost(
                    promptTokens = answer.promptTokens,
                    completionTokens = answer.completionTokens,
                    modelProfile = modelProfile,
                ),
                errorMessage = null,
            )
        } catch (e: Exception) {
            ModelComparisonResult(
                label = modelProfile.label,
                modelId = modelProfile.modelId,
                answer = null,
                responseTimeMs = null,
                promptTokens = null,
                completionTokens = null,
                totalTokens = null,
                estimatedCostUsd = null,
                errorMessage = e.message ?: e::class.simpleName,
            )
        }
    }

    private fun calculateCost(
        promptTokens: Int?,
        completionTokens: Int?,
        modelProfile: ModelProfile,
    ): Double? {
        if (promptTokens == null || completionTokens == null) {
            return null
        }

        val inputCost = promptTokens / TOKENS_IN_MILLION * modelProfile.inputPricePerMillionTokens
        val outputCost = completionTokens / TOKENS_IN_MILLION * modelProfile.outputPricePerMillionTokens

        return inputCost + outputCost
    }

    private companion object {

        const val MAX_TOKENS = 3_000
        const val TOKENS_IN_MILLION = 1_000_000.0

        val MODEL_PROFILES = listOf(
            ModelProfile(
                label = "Weak",
                modelId = "openai/gpt-oss-20b:free",
                inputPricePerMillionTokens = 0.0,
                outputPricePerMillionTokens = 0.0,
            ),
            ModelProfile(
                label = "Medium",
                modelId = "z-ai/glm-4.5-air:free",
                inputPricePerMillionTokens = 0.0,
                outputPricePerMillionTokens = 0.0,
            ),
            ModelProfile(
                label = "Strong",
                modelId = "nvidia/nemotron-3-super-120b-a12b:free",
                inputPricePerMillionTokens = 0.0,
                outputPricePerMillionTokens = 0.0,
            ),
        )
    }
}