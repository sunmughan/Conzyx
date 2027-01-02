package com.codeair.mhe.runtime

import com.codeair.mhe.model.ProviderUsage
import org.json.JSONObject

/**
 * Reads token and cost usage out of provider payloads, only where the
 * provider actually sent it. A payload without a usage object, or with
 * zero or missing counts, yields null so the meter shows a dash instead
 * of a made up number. Cost is read only from a cost field the provider
 * sent itself (Claude Code total_cost_usd, OpenRouter usage.cost);
 * Conzyx holds no price table and never computes cost from tokens.
 */
object ProviderUsageParser {

    /** Claude Code stream json result event: usage plus total_cost_usd. */
    fun claudeResult(root: JSONObject): ProviderUsage? =
        fromUsageObject(root.optJSONObject("usage"), "Claude Code", root)

    /** Codex exec json turn.completed event: usage object when present. */
    fun codexTurnCompleted(root: JSONObject): ProviderUsage? =
        fromUsageObject(root.optJSONObject("usage"), "Codex", root)

    /** OpenAI compatible response or stream chunk carrying usage. */
    fun openAi(root: JSONObject): ProviderUsage? =
        fromUsageObject(root.optJSONObject("usage"), "Provider", root)

    /** Anthropic Messages response carrying usage. */
    fun anthropic(root: JSONObject): ProviderUsage? =
        fromUsageObject(root.optJSONObject("usage"), "Provider", root)

    /**
     * One usage object in either naming scheme: Anthropic and Codex use
     * input_tokens and output_tokens, OpenAI uses prompt_tokens and
     * completion_tokens. Total comes from total_tokens when sent, else
     * the sum of the two reported counts. Cached token counts are part
     * of the input count the provider already reported, so they are not
     * added again.
     */
    fun fromUsageObject(usage: JSONObject?, source: String, root: JSONObject? = null): ProviderUsage? {
        if (usage == null) return null
        val input = positiveLong(usage, "input_tokens") ?: positiveLong(usage, "prompt_tokens")
        val output = positiveLong(usage, "output_tokens") ?: positiveLong(usage, "completion_tokens")
        val total = positiveLong(usage, "total_tokens")
            ?: if (input != null && output != null) input + output else null
        val cost = costField(usage, "cost")
            ?: root?.let { costField(it, "total_cost_usd") }
            ?: root?.let { costField(it, "cost") }
        val parsed = ProviderUsage(
            inputTokens = input,
            outputTokens = output,
            totalTokens = total,
            costUsd = cost,
            source = source,
        )
        return parsed.takeUnless { it.isEmpty }
    }

    private fun positiveLong(json: JSONObject, key: String): Long? {
        if (!json.has(key) || json.isNull(key)) return null
        val value = json.optLong(key, 0L)
        return value.takeIf { it > 0L }
    }

    /** A reported cost of exactly zero is real (free tier), so zero is
     * kept; a missing or negative cost is unknown. */
    private fun costField(json: JSONObject, key: String): Double? {
        if (!json.has(key) || json.isNull(key)) return null
        val value = json.optDouble(key, Double.NaN)
        return value.takeIf { !it.isNaN() && it >= 0.0 }
    }
}
