package prompting

import llm.LlmClient

class PromptingStrategiesRunner(
    private val llmClient: LlmClient,
) {

    suspend fun run(task: String): List<PromptingStrategyResult> {
        val results = mutableListOf<PromptingStrategyResult>()

        results += runDirectAnswer(task)
        results += runStepByStep(task)
        results += runMetaPrompting(task)
        results += runExpertGroup(task)

        return results
    }

    private suspend fun runDirectAnswer(task: String): PromptingStrategyResult {
        val prompt = task

        val answer = llmClient.ask(
            prompt = prompt,
        )

        return PromptingStrategyResult(
            title = "1. Прямой ответ",
            prompt = prompt,
            answer = answer.content,
            totalTokens = answer.totalTokens,
        )
    }

    private suspend fun runStepByStep(task: String): PromptingStrategyResult {
        val prompt = """
            $task
            
            Решай задачу пошагово:
            1. Сначала определи наиболее вероятные причины.
            2. Затем предложи план диагностики.
            3. В конце перечисли, что нужно проверить вручную.
        """.trimIndent()

        val answer = llmClient.ask(
            prompt = prompt,
        )

        return PromptingStrategyResult(
            title = "2. Решение пошагово",
            prompt = prompt,
            answer = answer.content,
            totalTokens = answer.totalTokens,
        )
    }

    private suspend fun runMetaPrompting(task: String): PromptingStrategyResult {
        val promptGenerationRequest = """
            Составь эффективный промпт для решения этой задачи:
            
            $task
            
            Требования к промпту:
            - он должен ограничивать слишком длинные рассуждения.
            
            Верни только улучшенный промпт, без дополнительных объяснений.
        """.trimIndent()

        val generatedPromptAnswer = llmClient.ask(
            prompt = promptGenerationRequest,
        )

        val improvedPrompt = generatedPromptAnswer.content.trim()

        val finalAnswer = llmClient.ask(
            prompt = improvedPrompt,
        )

        val combinedPromptForReport = buildString {
            appendLine("Шаг 1. Запрос на создание улучшенного промпта:")
            appendLine(promptGenerationRequest)
            appendLine()
            appendLine("Шаг 2. Сгенерированный промпт:")
            appendLine(improvedPrompt)
        }.trim()

        val totalTokens = listOfNotNull(
            generatedPromptAnswer.totalTokens,
            finalAnswer.totalTokens,
        ).sum()

        return PromptingStrategyResult(
            title = "3. Метапромптинг",
            prompt = combinedPromptForReport,
            answer = finalAnswer.content,
            totalTokens = totalTokens.takeIf { it > 0 },
        )
    }

    private suspend fun runExpertGroup(task: String): PromptingStrategyResult {
        val prompt = """
            $task
            
            Реши эту задачу как группа экспертов:
            1. Android-разработчик
            2. QA-инженер
            3. Критик решения
        
            Каждый эксперт должен дать свой краткий анализ.
            Затем дай итоговую объединенную рекомендацию.
        """.trimIndent()

        val answer = llmClient.ask(
            prompt = prompt,
        )

        return PromptingStrategyResult(
            title = "4. Группа экспертов",
            prompt = prompt,
            answer = answer.content,
            totalTokens = answer.totalTokens,
        )
    }

    private companion object {

//        val DIRECT_REQUEST_CONFIG = LlmRequestConfig(
//            maxTokens = 650,
//        )
//
//        val STEP_BY_STEP_REQUEST_CONFIG = LlmRequestConfig(
//            maxTokens = 850,
//        )
//
//        val META_PROMPT_REQUEST_CONFIG = LlmRequestConfig(
//            maxTokens = 350,
//        )
//
//        val META_FINAL_REQUEST_CONFIG = LlmRequestConfig(
//            maxTokens = 850,
//        )
//
//        val EXPERT_GROUP_REQUEST_CONFIG = LlmRequestConfig(
//            maxTokens = 1_100,
//        )
    }
}