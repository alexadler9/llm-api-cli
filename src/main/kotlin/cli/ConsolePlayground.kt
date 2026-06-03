package cli

import llm.LlmClient
import llm.LlmRequestConfig
import llm.ResponseControlConfig
import prompting.PromptingStrategiesRunner
import prompting.PromptingStrategyResult

class ConsolePlayground(
    private val llmClient: LlmClient,
    private val consoleInput: ConsoleInput = ConsoleInput(),
) {

    suspend fun start() {
        while (true) {
            printMainMenu()

            when (readRequiredLine("Выберите пункт: ")) {
                "1" -> startChatWithoutRestrictions()
                "2" -> startChatWithRestrictions()
                "3" -> compareBothModes()
                "4" -> comparePromptingStrategies()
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

    private suspend fun startChatWithRestrictions() {
        println()
        println("Режим: чат с ограничениями")

        val controlledSettings = readControlledSettings()

        println()
        println("Введите сообщение. Чтобы вернуться в меню, используйте $EXIT_COMMAND")

        while (true) {
            val prompt = readUserPrompt() ?: return

            val answer = llmClient.ask(
                prompt = prompt,
                requestConfig = LlmRequestConfig(
                    maxTokens = controlledSettings.maxTokens,
                ),
                responseControlConfig = ResponseControlConfig(
                    formatInstruction = controlledSettings.formatInstruction,
                    completionInstruction = controlledSettings.completionInstruction,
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
        println("2. Чат с ограничениями")
        println("3. Сравнить оба режима")
        println("4. Сравнить стратегии промптинга")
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
    }
}

private data class ControlledSettings(
    val formatInstruction: String,
    val maxTokens: Int,
    val completionInstruction: String,
)