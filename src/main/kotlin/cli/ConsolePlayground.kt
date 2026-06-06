package cli

import llm.LlmClient
import llm.LlmRequestConfig
import llm.ResponseControlConfig
import modelcomparison.ModelComparisonResult
import modelcomparison.ModelComparisonRunner
import prompting.PromptingStrategiesRunner
import prompting.PromptingStrategyResult
import result.TemperatureComparisonResult
import result.TemperatureComparisonRunner

class ConsolePlayground(
    private val llmClient: LlmClient,
    private val openRouterClient: LlmClient,
    private val consoleInput: ConsoleInput = ConsoleInput(),
) {

    suspend fun start() {
        while (true) {
            printMainMenu()

            when (readRequiredLine("Выберите пункт: ")) {
                "1" -> startChatWithoutRestrictions()
                "2" -> startChatWithSettings()
                "3" -> compareBothModes()
                "4" -> comparePromptingStrategies()
                "5" -> compareTemperatures()
                "6" -> compareModels()
                "0" -> {
                    println("Выход из программы")
                    return
                }
                else -> println("Неизвестный пункт меню. Попробуйте еще раз")
            }

            println()
        }
    }

    private suspend fun startChatWithoutRestrictions() {
        println()
        println("Режим: чат без ограничений")
        println("Введите сообщение. Чтобы вернуться в меню, используйте $EXIT_COMMAND")

        while (true) {
            val prompt = readUserPrompt() ?: return

            val answer = llmClient.ask(
                prompt = prompt,
                requestConfig = LlmRequestConfig(),
            )

            printAnswer(answer.content, answer.totalTokens)
        }
    }

    private suspend fun startChatWithSettings() {
        println()
        println("Режим: чат с настройками")

        val chatSettings = readChatSettings()

        println()
        println("Введите сообщение. Чтобы вернуться в меню, используйте $EXIT_COMMAND")

        while (true) {
            val prompt = readUserPrompt() ?: return

            val answer = llmClient.ask(
                prompt = prompt,
                requestConfig = LlmRequestConfig(
                    maxTokens = chatSettings.maxTokens,
                    temperature = chatSettings.temperature,
                    systemPrompt = chatSettings.systemPrompt,
                ),
                responseControlConfig = ResponseControlConfig(
                    formatInstruction = chatSettings.formatInstruction,
                    completionInstruction = chatSettings.completionInstruction,
                ),
            )

            printAnswer(answer.content, answer.totalTokens)
        }
    }

    private suspend fun compareBothModes() {
        println()
        println("Режим: сравнение двух вариантов")
        println("Введите один запрос. Он будет отправлен дважды: без ограничений и с ограничениями")
        println("Чтобы вернуться в меню, используйте $EXIT_COMMAND")

        val prompt = readUserPrompt() ?: return
        val controlledSettings = readControlledSettings()

        println()
        println("=== Ответ без ограничений ===")

        val unrestrictedAnswer = llmClient.ask(
            prompt = prompt,
            requestConfig = LlmRequestConfig(),
        )

        printAnswer(unrestrictedAnswer.content, unrestrictedAnswer.totalTokens)

        println()
        println("=== Ответ с ограничениями ===")
        println("- Формат: ${controlledSettings.formatInstruction}")
        println("- Максимум токенов: ${controlledSettings.maxTokens}")
        println("- Завершение: ${controlledSettings.completionInstruction}")

        val controlledAnswer = llmClient.ask(
            prompt = prompt,
            requestConfig = LlmRequestConfig(
                maxTokens = controlledSettings.maxTokens,
            ),
            responseControlConfig = ResponseControlConfig(
                formatInstruction = controlledSettings.formatInstruction,
                completionInstruction = controlledSettings.completionInstruction,
            ),
        )

        printAnswer(controlledAnswer.content, controlledAnswer.totalTokens)
    }

    private fun readControlledSettings(): ControlledSettings {
        println()
        println("Инструкция по формату ответа")
        println("Нажмите Enter, чтобы использовать значение по умолчанию:")
        println(DEFAULT_FORMAT_INSTRUCTION)

        val formatInstruction = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }
            ?: DEFAULT_FORMAT_INSTRUCTION

        println()
        println("Максимальное количество output-токенов")
        println("Нажмите Enter, чтобы использовать значение по умолчанию: $DEFAULT_MAX_TOKENS")

        val maxTokens = readOptionalLine("> ")
            .toIntOrNull()
            ?: DEFAULT_MAX_TOKENS

        println()
        println("Инструкция по завершению ответа")
        println("Нажмите Enter, чтобы использовать значение по умолчанию:")
        println(DEFAULT_COMPLETION_INSTRUCTION)

        val completionInstruction = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }
            ?: DEFAULT_COMPLETION_INSTRUCTION

        return ControlledSettings(
            formatInstruction = formatInstruction,
            maxTokens = maxTokens,
            completionInstruction = completionInstruction,
        )
    }

    private fun readChatSettings(): ChatSettings {
        println()
        println("System prompt")
        println("Нажмите Enter, чтобы использовать значение по умолчанию:")
        println(LlmRequestConfig.DEFAULT_SYSTEM_PROMPT)

        val systemPrompt = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }
            ?: LlmRequestConfig.DEFAULT_SYSTEM_PROMPT

        println()
        println("Max tokens")
        println("Нажмите Enter, чтобы не задавать ограничение:")

        val maxTokens = readOptionalLine("> ")
            .toIntOrNull()

        println()
        println("Temperature")
        println("Нажмите Enter, чтобы использовать значение модели по умолчанию.")
        println("Рекомендуемый диапазон для задания: 0, 0.7, 1.2")
        println("Чем выше значение, тем больше креативность и ниже предсказуемость.")

        val temperature = readOptionalLine("> ")
            .replace(',', '.')
            .toDoubleOrNull()

        println()
        println("Инструкция по формату ответа")
        println("Нажмите Enter, чтобы не задавать:")

        val formatInstruction = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }

        println()
        println("Инструкция по завершению ответа")
        println("Нажмите Enter, чтобы не задавать:")

        val completionInstruction = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }

        return ChatSettings(
            systemPrompt = systemPrompt,
            maxTokens = maxTokens,
            temperature = temperature,
            formatInstruction = formatInstruction,
            completionInstruction = completionInstruction,
        )
    }

    private suspend fun comparePromptingStrategies() {
        println()
        println("Режим: сравнение стратегий промптинга")
        println("Будет решена одна задача четырьмя способами:")
        println("1. Прямой ответ без дополнительных инструкций")
        println("2. Инструкция решать пошагово")
        println("3. Метапромптинг: сначала создать prompt, потом решить задачу")
        println("4. Группа экспертов: Android engineer, QA engineer, Critical reviewer")
        println()

        println("Введите задачу или нажмите Enter, чтобы использовать задачу по умолчанию:")
        println(DEFAULT_DAY_3_TASK)

        val task = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }
            ?: DEFAULT_DAY_3_TASK

        val runner = PromptingStrategiesRunner(
            llmClient = llmClient,
        )

        println()
        println("Отправляю запросы в LLM API...")

        val results = runner.run(task)

        println()
        println("=== Задача ===")
        println(task)

        results.forEach { result ->
            printPromptingStrategyResult(result)
        }
    }

    private suspend fun compareTemperatures() {
        println()
        println("Режим: сравнение temperature")
        println("Один и тот же запрос будет отправлен с temperature = 0, 0.7, 1.2 и 2.0")
        println()

        println("Введите запрос или нажмите Enter, чтобы использовать запрос по умолчанию:")
        println(DEFAULT_TEMPERATURE_TASK)

        val prompt = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }
            ?: DEFAULT_TEMPERATURE_TASK

        val runner = TemperatureComparisonRunner(
            llmClient = llmClient,
        )

        println()
        println("Отправляю запросы в LLM API...")

        val results = runner.run(prompt)

        println()
        println("=== Запрос ===")
        println(prompt)

        results.forEach { result ->
            printTemperatureComparisonResult(result)
        }
    }

    private suspend fun compareModels() {
        println()
        println("Режим: сравнение моделей")
        println("Один и тот же запрос будет отправлен на слабую, среднюю и сильную модель OpenRouter.")
        println("Используются free-модели, поэтому расчетная стоимость равна $0.")
        println()

        println("Введите запрос или нажмите Enter, чтобы использовать запрос по умолчанию:")
        println(DEFAULT_MODEL_COMPARISON_TASK)

        val prompt = readOptionalLine("> ")
            .takeIf { it.isNotBlank() }
            ?: DEFAULT_MODEL_COMPARISON_TASK

        val runner = ModelComparisonRunner(
            llmClient = openRouterClient,
        )

        println()
        println("Отправляю запросы в OpenRouter API...")

        val results = runner.run(prompt)

        println()
        println("=== Запрос ===")
        println(prompt)

        results.forEach { result ->
            printModelComparisonResult(result)
        }

        printModelComparisonSummary(results)
    }

    private fun printPromptingStrategyResult(result: PromptingStrategyResult) {
        println()
        println("========================================")
        println(result.title)
        println("========================================")

        println()
        println("Промпт:")
        println(result.prompt)

        println()
        println("Ответ модели:")
        println(result.answer)

        result.totalTokens?.let {
            println()
            println("Использовано токенов: $it")
        }
    }

    private fun printTemperatureComparisonResult(result: TemperatureComparisonResult) {
        println()
        println("========================================")
        println("Temperature = ${result.temperature}")
        println("========================================")

        println()
        println("Ответ модели:")
        println(result.answer)

        result.totalTokens?.let {
            println()
            println("Использовано токенов: $it")
        }
    }

    private fun printModelComparisonResult(result: ModelComparisonResult) {
        println()
        println("========================================")
        println("${result.label} model")
        println("========================================")
        println("Model ID: ${result.modelId}")

        result.errorMessage?.let { errorMessage ->
            println()
            println("Ошибка:")
            println(errorMessage)
            return
        }

        println("Response time: ${result.responseTimeMs} ms")

        println()
        println("Tokens:")
        println("- Prompt tokens: ${result.promptTokens ?: "unknown"}")
        println("- Completion tokens: ${result.completionTokens ?: "unknown"}")
        println("- Total tokens: ${result.totalTokens ?: "unknown"}")

        println()
        println("Estimated cost:")
        println("$${"%.8f".format(result.estimatedCostUsd ?: 0.0)}")

        println()
        println("Ответ модели:")
        println(result.answer)
    }

    private fun printModelComparisonSummary(results: List<ModelComparisonResult>) {
        println()
        println("=== Сводная таблица ===")
        println(
            "| ${"Модель".padEnd(8)} " +
                    "| ${"Время".padEnd(10)} " +
                    "| ${"Prompt".padEnd(8)} " +
                    "| ${"Answer".padEnd(8)} " +
                    "| ${"Total".padEnd(8)} " +
                    "| ${"Cost".padEnd(12)} |"
        )
        println("|----------|------------|----------|----------|----------|--------------|")

        results.forEach { result ->
            val model = result.label.padEnd(8)
            val time = result.responseTimeMs
                ?.let { "$it ms" }
                ?: "error"
            val promptTokens = result.promptTokens?.toString() ?: "-"
            val completionTokens = result.completionTokens?.toString() ?: "-"
            val totalTokens = result.totalTokens?.toString() ?: "-"
            val cost = "$${"%.8f".format(result.estimatedCostUsd ?: 0.0)}"

            println(
                "| $model " +
                        "| ${time.padEnd(10)} " +
                        "| ${promptTokens.padEnd(8)} " +
                        "| ${completionTokens.padEnd(8)} " +
                        "| ${totalTokens.padEnd(8)} " +
                        "| ${cost.padEnd(12)} |"
            )
        }
    }

    private fun readUserPrompt(): String? {
        while (true) {
            val prompt = readRequiredLine("Вы: ")

            if (prompt == EXIT_COMMAND) {
                return null
            }

            if (prompt.isNotBlank()) {
                return prompt
            }

            println("Сообщение пустое. Введите текст запроса")
        }
    }

    private fun readRequiredLine(prompt: String): String {
        return consoleInput.readLine(prompt).orEmpty()
    }

    private fun readOptionalLine(prompt: String): String {
        return consoleInput.readLine(prompt).orEmpty()
    }

    private fun printMainMenu() {
        println("=== LLM API Playground ===")
        println("1. Чат без ограничений")
        println("2. Чат с настройками")
        println("3. Сравнить оба режима")
        println("4. Сравнить стратегии промптинга")
        println("5. Сравнить temperature")
        println("6. Сравнить модели")
        println("0. Выход")
    }

    private fun printAnswer(
        content: String,
        totalTokens: Int?,
    ) {
        println()
        println("Ответ модели:")
        println(content)

        totalTokens?.let {
            println()
            println("Использовано токенов: $it")
        }
    }

    private companion object {
        const val EXIT_COMMAND = "/exit"

        const val DEFAULT_FORMAT_INSTRUCTION =
            "Ответь ровно 3 пунктами. Каждый пункт должен быть не длиннее 12 слов"

        const val DEFAULT_MAX_TOKENS = 80

        const val DEFAULT_COMPLETION_INSTRUCTION =
            "Заверши ответ сразу после третьего пункта. Не добавляй вывод или заключение"

        const val DEFAULT_DAY_3_TASK =
            "В Android-приложении экран деталей товара иногда показывает устаревшие данные после pull-to-refresh. " +
                    "Предложи возможные причины проблемы и план диагностики."

        const val DEFAULT_TEMPERATURE_TASK =
            "Придумай 5 способов использовать обычный кирпич в фэнтези-мире"

        const val DEFAULT_MODEL_COMPARISON_TASK =
            "У Марины в комнате было 6 свечей. Она задула 2 свечи. " +
                    "Через час остальные свечи полностью сгорели. Сколько свечей осталось? " +
                    "Ответь кратко и объясни логику."
    }
}

private data class ControlledSettings(
    val formatInstruction: String,
    val maxTokens: Int,
    val completionInstruction: String,
)

private data class ChatSettings(
    val systemPrompt: String,
    val maxTokens: Int?,
    val temperature: Double?,
    val formatInstruction: String?,
    val completionInstruction: String?,
)