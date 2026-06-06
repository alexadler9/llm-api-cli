import cli.ConsolePlayground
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
import java.time.Duration

fun main(args: Array<String>) {
    val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(Duration.ofSeconds(30))
        .readTimeout(Duration.ofSeconds(120))
        .writeTimeout(Duration.ofSeconds(60))
        .callTimeout(Duration.ofSeconds(180))
        .build()

    try {
        runBlocking {
            val json = Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }

            val retrofit = Retrofit.Builder()
                .baseUrl(AppConfig.BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(
                    json.asConverterFactory("application/json".toMediaType())
                )
                .build()

            val openRouterRetrofit = Retrofit.Builder()
                .baseUrl(AppConfig.OPEN_ROUTER_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(
                    json.asConverterFactory("application/json".toMediaType())
                )
                .build()

            val api = retrofit.create(DeepSeekApi::class.java)

            val openRouterApi = openRouterRetrofit.create(DeepSeekApi::class.java)

            val llmClient = LlmClient(
                api = api,
                apiKey = AppConfig.apiKey,
            )

            val openRouterClient = LlmClient(
                api = openRouterApi,
                apiKey = AppConfig.openRouterApiKey,
            )

            ConsolePlayground(
                llmClient = llmClient,
                openRouterClient = openRouterClient,
            ).start()
        }
    } finally {
        okHttpClient.dispatcher.executorService.shutdown()
        okHttpClient.connectionPool.evictAll()
    }
}