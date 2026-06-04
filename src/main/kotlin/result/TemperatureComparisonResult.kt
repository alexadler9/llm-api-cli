package result

data class TemperatureComparisonResult(
    val temperature: Double,
    val prompt: String,
    val answer: String,
    val totalTokens: Int?,
)