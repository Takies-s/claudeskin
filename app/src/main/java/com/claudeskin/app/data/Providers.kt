package com.claudeskin.app.data

/** OpenRouter's default model; also the app's first-run default. */
const val OPENROUTER_DEFAULT_MODEL = "anthropic/claude-sonnet-5.5"

/** Wire protocol a provider speaks. */
enum class ApiStyle { OpenAI, Anthropic }

/**
 * A provider ClaudeSkin can talk to. Everything except [OpenRouter] is spoken to
 * directly with your own key for that vendor; [Ollama] and [Custom] can run
 * without a key because local servers usually don't want one.
 */
enum class Provider(
    val id: String,
    val label: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val keyPrefix: String,
    val keyUrl: String,
    val blurb: String,
    val style: ApiStyle = ApiStyle.OpenAI,
    val requiresKey: Boolean = true,
    /** OpenRouter is the only one whose catalog carries list prices. */
    val billsAccount: Boolean = false,
    val supportsEffort: Boolean = false,
    val allowsCustomBaseUrl: Boolean = false,
    /** False when the vendor has no listable catalog (Perplexity ships fixed Sonar models). */
    val hasModelCatalog: Boolean = true,
) {
    OpenRouter(
        id = "openrouter",
        label = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = OPENROUTER_DEFAULT_MODEL,
        keyPrefix = "sk-or-",
        keyUrl = "https://openrouter.ai/keys",
        blurb = "One key, hundreds of models. Paid models bill your OpenRouter credits.",
        billsAccount = true,
        supportsEffort = true,
    ),
    Anthropic(
        id = "anthropic",
        label = "Anthropic",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-sonnet-4-5",
        keyPrefix = "sk-ant-",
        keyUrl = "https://console.anthropic.com/settings/keys",
        blurb = "Claude models straight from Anthropic's Messages API.",
        style = ApiStyle.Anthropic,
    ),
    OpenAI(
        id = "openai",
        label = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-4o",
        keyPrefix = "sk-",
        keyUrl = "https://platform.openai.com/api-keys",
        blurb = "GPT models from your own OpenAI project key.",
    ),
    Gemini(
        id = "google",
        label = "Google Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
        defaultModel = "gemini-2.5-flash",
        keyPrefix = "AIza",
        keyUrl = "https://aistudio.google.com/apikey",
        blurb = "Gemini through Google's OpenAI-compatible endpoint.",
    ),
    Groq(
        id = "groq",
        label = "Groq",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        keyPrefix = "gsk_",
        keyUrl = "https://console.groq.com/keys",
        blurb = "Very fast open models on Groq's LPUs.",
    ),
    Mistral(
        id = "mistral",
        label = "Mistral",
        defaultBaseUrl = "https://api.mistral.ai/v1",
        defaultModel = "mistral-large-latest",
        keyPrefix = "",
        keyUrl = "https://console.mistral.ai/api-keys",
        blurb = "Mistral and Codestral models.",
    ),
    DeepSeek(
        id = "deepseek",
        label = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
        keyPrefix = "sk-",
        keyUrl = "https://platform.deepseek.com/api_keys",
        blurb = "DeepSeek V3 and reasoning models.",
    ),
    Xai(
        id = "xai",
        label = "xAI",
        defaultBaseUrl = "https://api.x.ai/v1",
        defaultModel = "grok-4",
        keyPrefix = "xai-",
        keyUrl = "https://console.x.ai",
        blurb = "Grok models from xAI.",
    ),
    Together(
        id = "together",
        label = "Together",
        defaultBaseUrl = "https://api.together.xyz/v1",
        defaultModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        keyPrefix = "",
        keyUrl = "https://api.together.ai/settings/api-keys",
        blurb = "Hosted open models with per-token pricing.",
    ),
    Cerebras(
        id = "cerebras",
        label = "Cerebras",
        defaultBaseUrl = "https://api.cerebras.ai/v1",
        defaultModel = "llama3.3-70b",
        keyPrefix = "cs-",
        keyUrl = "https://cloud.cerebras.ai",
        blurb = "Wafer-scale speed on open models like Llama and GPT-OSS.",
    ),
    Fireworks(
        id = "fireworks",
        label = "Fireworks AI",
        defaultBaseUrl = "https://api.fireworks.ai/inference/v1",
        defaultModel = "accounts/fireworks/models/llama-v3p3-70b-instruct",
        keyPrefix = "",
        keyUrl = "https://fireworks.ai/account/api-keys",
        blurb = "Fast serving for hundreds of open models.",
    ),
    HuggingFace(
        id = "huggingface",
        label = "Hugging Face",
        defaultBaseUrl = "https://router.huggingface.co/v1",
        defaultModel = "meta-llama/Llama-3.3-70B-Instruct",
        keyPrefix = "hf_",
        keyUrl = "https://huggingface.co/settings/tokens",
        blurb = "The Inference Providers router over thousands of open models.",
    ),
    Moonshot(
        id = "moonshot",
        label = "Moonshot Kimi",
        defaultBaseUrl = "https://api.moonshot.ai/v1",
        defaultModel = "kimi-k2-turbo-preview",
        keyPrefix = "sk-",
        keyUrl = "https://platform.moonshot.ai",
        blurb = "Kimi models from Moonshot AI.",
    ),
    Qwen(
        id = "qwen",
        label = "Alibaba Qwen",
        defaultBaseUrl = "https://dashscope-intl.aliyuncs.com/compatible-mode/v1",
        defaultModel = "qwen-plus",
        keyPrefix = "sk-",
        keyUrl = "https://bailian.console.alibabacloud.com",
        blurb = "Qwen models via DashScope's OpenAI-compatible mode.",
    ),
    Nvidia(
        id = "nvidia",
        label = "NVIDIA NIM",
        defaultBaseUrl = "https://integrate.api.nvidia.com/v1",
        defaultModel = "meta/llama-3.3-70b-instruct",
        keyPrefix = "nvapi-",
        keyUrl = "https://build.nvidia.com",
        blurb = "NVIDIA's hosted catalogue of open models.",
    ),
    Cohere(
        id = "cohere",
        label = "Cohere",
        defaultBaseUrl = "https://api.cohere.ai/compatibility/v1",
        defaultModel = "command-a-03-2025",
        keyPrefix = "",
        keyUrl = "https://dashboard.cohere.com/api-keys",
        blurb = "Command models through Cohere's OpenAI-compatible surface.",
    ),
    SambaNova(
        id = "sambanova",
        label = "SambaNova",
        defaultBaseUrl = "https://api.sambanova.ai/v1",
        defaultModel = "Meta-Llama-3.3-70B-Instruct",
        keyPrefix = "",
        keyUrl = "https://cloud.sambanova.ai",
        blurb = "Fast open-model inference on SambaNova's RDU stack.",
    ),
    Perplexity(
        id = "perplexity",
        label = "Perplexity",
        defaultBaseUrl = "https://api.perplexity.ai",
        defaultModel = "sonar",
        keyPrefix = "pplx-",
        keyUrl = "https://www.perplexity.ai/settings/api",
        blurb = "Sonar models that search the live web and cite sources.",
        hasModelCatalog = false,
    ),
    Zai(
        id = "zai",
        label = "Z.ai (GLM)",
        defaultBaseUrl = "https://api.z.ai/api/paas/v4",
        defaultModel = "glm-4.6",
        keyPrefix = "",
        keyUrl = "https://z.ai/manage-apikey/apikey-list",
        blurb = "Zhipu's GLM family through Z.ai's OpenAI-compatible endpoint.",
    ),
    DeepInfra(
        id = "deepinfra",
        label = "DeepInfra",
        defaultBaseUrl = "https://api.deepinfra.com/v1/openai",
        defaultModel = "deepseek-ai/DeepSeek-V3.1",
        keyPrefix = "",
        keyUrl = "https://deepinfra.com/dash/api_keys",
        blurb = "Cheap serverless hosting for open and Claude models.",
    ),
    Ollama(
        id = "ollama",
        label = "Ollama",
        defaultBaseUrl = "http://10.0.2.2:11434/v1",
        defaultModel = "llama3.2",
        keyPrefix = "",
        keyUrl = "https://ollama.com/download",
        blurb = "A server on your own machine. No key, no bill.",
        requiresKey = false,
        allowsCustomBaseUrl = true,
    ),
    Custom(
        id = "custom",
        label = "Custom endpoint",
        defaultBaseUrl = "",
        defaultModel = "",
        keyPrefix = "",
        keyUrl = "",
        blurb = "Any OpenAI-compatible server: vLLM, LM Studio, LiteLLM, a proxy.",
        requiresKey = false,
        allowsCustomBaseUrl = true,
    ),
    ;

    val isOpenRouter: Boolean get() = this == OpenRouter

    /** Ollama's Android emulator alias is useless on a real phone. */
    fun suggestedBaseUrl(): String = when (this) {
        Ollama -> "http://192.168.1.10:11434/v1"
        else -> defaultBaseUrl
    }

    companion object {
        fun fromId(id: String?): Provider =
            entries.firstOrNull { it.id == id } ?: OpenRouter
    }
}

/**
 * A model in one provider's catalog. [promptPerMillion] and
 * [completionPerMillion] are in USD per million tokens when the provider
 * publishes list prices (OpenRouter only).
 */
data class ProviderModel(
    val id: String,
    val name: String,
    val provider: String,
    val contextLength: Int? = null,
    val isFree: Boolean = false,
    val supportsImages: Boolean = false,
    val promptPerMillion: Double? = null,
    val completionPerMillion: Double? = null,
    /** OpenRouter reasoning effort levels this model accepts, e.g. ["max","high","medium","low"]. */
    val supportedEfforts: List<String> = emptyList(),
    /** The provider's default effort, e.g. "high". */
    val defaultEffort: String? = null,
) {
    /** True for models that advertise the deepest "max" effort level. */
    val supportsMaxEffort: Boolean
        get() = supportedEfforts.any { it.equals("max", ignoreCase = true) }
    /** "$3 / $15 per M" or null when the provider doesn't publish prices. */
    val priceLabel: String?
        get() {
            if (isFree) return "Free"
            val prompt = promptPerMillion ?: return null
            val completion = completionPerMillion
            return buildString {
                append(money(prompt))
                if (completion != null && completion != prompt) {
                    append(" in · ")
                    append(money(completion))
                    append(" out")
                } else {
                    append(" per M")
                }
            }
        }

    /** True when picking this model will cost money. */
    val isPaid: Boolean get() = !isFree

    private fun money(value: Double): String {
        if (value == 0.0) return "$0"
        val rounded = if (value >= 1.0) {
            String.format(java.util.Locale.US, "%.2f", value)
        } else {
            String.format(java.util.Locale.US, "%.3f", value)
        }
        return "$" + rounded.trimEnd('0').trimEnd('.')
    }
}
