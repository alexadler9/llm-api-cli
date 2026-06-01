import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import config.AppConfig
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import llm.LlmClient
import llm.LlmRequestConfig
import llm.api.DeepSeekApi
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

fun main(args: Array<String>) {
    val okHttpClient = OkHttpClient()

    try {
        runBlocking {
            val prompt = args.joinToString(separator = " ")
                .takeIf { it.isNotBlank() }
                ?: "Explain in one sentence what an LLM API is"

            val json = Json {
                ignoreUnknownKeys = true
            }

            val retrofit = Retrofit.Builder()
                .baseUrl(AppConfig.BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(
                    json.asConverterFactory("application/json".toMediaType())
                )
                .build()

            val api = retrofit.create(DeepSeekApi::class.java)

            val llmClient = LlmClient(
                api = api,
                apiKey = AppConfig.apiKey,
            )

            val answer = llmClient.ask(
                prompt = prompt,
                config = LlmRequestConfig(
                    model = "deepseek-chat",
                    maxTokens = 80,
                ),
            )

            println("Prompt:")
            println(prompt)

            println()
            println("LLM response:")
            println(answer.content)

            answer.totalTokens?.let { totalTokens ->
                println()
                println("Total tokens used: $totalTokens")
            }
        }
    } finally {
        okHttpClient.dispatcher.executorService.shutdown()
        okHttpClient.connectionPool.evictAll()
    }
}