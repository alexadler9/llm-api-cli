package config

object AppConfig {

    const val BASE_URL = "https://api.deepseek.com/"
    const val OPEN_ROUTER_BASE_URL = "https://openrouter.ai/api/v1/"

    val apiKey: String
        get() = System.getenv("DEEPSEEK_API_KEY")
            ?: error(
                "DEEPSEEK_API_KEY is not set. " +
                        "Please set it as an environment variable."
            )

    val openRouterApiKey: String
        get() = System.getenv("OPENROUTER_API_KEY")
            ?: error(
                "OPENROUTER_API_KEY is not set. " +
                        "Please set it as an environment variable."
            )
}