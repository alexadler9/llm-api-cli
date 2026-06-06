package modelcomparison

data class ModelComparisonResult(
    val label: String,
    val modelId: String,
    val answer: String?,
    val responseTimeMs: Long?,
    val promptTokens: Int?,
    val completionTokens: Int?,
    val totalTokens: Int?,
    val estimatedCostUsd: Double?,
    val errorMessage: String?,
)

data class ModelProfile(
    val label: String,
    val modelId: String,
    val inputPricePerMillionTokens: Double,
    val outputPricePerMillionTokens: Double,
)