package com.codeair.mhe.ui

import com.codeair.mhe.data.GEMINI_API_DEFAULT_MODEL
import com.codeair.mhe.data.GEMINI_API_MODELS
import com.codeair.mhe.model.ProviderKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 19: every provider default and every recommended ID must be a real,
 * currently offered model ID, verified against the providers' own docs
 * on 4 Dec 2026. These tests pin the verified IDs so a stale or retired
 * ID (gpt-5-codex, deepseek-chat, moonshot-v1-*) cannot creep back in.
 */
class AgentScreenModelIdsTest {

    @Test
    fun `provider defaults are verified real model ids`() {
        assertEquals("claude-sonnet-4-6", ProviderKind.ANTHROPIC.defaultModel)
        // OpenRouter "~...-latest" alias route, listed in the OpenRouter catalog.
        assertEquals("~anthropic/claude-sonnet-latest", ProviderKind.LLM_ROUTER.defaultModel)
        assertEquals("deepseek-v4-flash", ProviderKind.DEEPSEEK.defaultModel)
        assertEquals("kimi-k2.6", ProviderKind.KIMI.defaultModel)
        assertEquals("deepseek-v4-flash", ProviderKind.OPENCODE_ZEN.defaultModel)
        assertEquals(
            "nvidia/llama-3.1-nemotron-70b-instruct",
            ProviderKind.NVIDIA_NIM.defaultModel,
        )
        // gpt-5-codex is shut down on the OpenAI API; the current Codex
        // default is gpt-6.2-sol (Codex CLI 0.171.0, OpenAI model guide).
        assertEquals("gpt-6.2-sol", ProviderKind.OPENAI.defaultModel)
    }

    @Test
    fun `antigravity fallback list holds only real CLI slugs`() {
        assertEquals(
            listOf(
                "gemini-3.8-flash-high",
                "gemini-3.8-flash-medium",
                "gemini-3.6-flash-high",
                "gemini-3.6-flash-medium",
                "gemini-3.6-flash-low",
                "gemini-3.1-pro-high",
                "gemini-3.1-pro-low",
                "claude-sonnet-4-6",
                "claude-opus-4-6-thinking",
                "gpt-oss-120b-medium",
            ),
            ANTIGRAVITY_FALLBACK_MODELS,
        )
        // Every fallback slug has an explicit display label (no generic
        // title-cased fallback), so the sheet never shows a raw slug.
        val labels = mapOf(
            "gemini-3.8-flash-high" to "Gemini 3.8 Flash (High)",
            "gemini-3.8-flash-medium" to "Gemini 3.8 Flash",
            "gemini-3.6-flash-high" to "Gemini 3.6 Flash (High)",
            "gemini-3.6-flash-medium" to "Gemini 3.6 Flash",
            "gemini-3.6-flash-low" to "Gemini 3.6 Flash (Low)",
            "gemini-3.1-pro-high" to "Gemini 3.1 Pro (High)",
            "gemini-3.1-pro-low" to "Gemini 3.1 Pro (Low)",
            "claude-sonnet-4-6" to "Claude Sonnet 4.6",
            "claude-opus-4-6-thinking" to "Claude Opus 4.6 (Thinking)",
            "gpt-oss-120b-medium" to "GPT-OSS 120B",
        )
        ANTIGRAVITY_FALLBACK_MODELS.forEach { id ->
            assertEquals(labels.getValue(id), formatAntigravityModelName(id))
        }
    }

    @Test
    fun `anthropic recommended list offers current models, not superseded dated ids`() {
        val ids = defaultModelsForProvider(ProviderKind.ANTHROPIC).map { it.id }
        assertEquals(
            listOf("claude-sonnet-4-6", "claude-opus-4-6", "claude-haiku-4-5-20251001"),
            ids,
        )
    }

    @Test
    fun `deepseek recommended list has no retired chat-reasoner aliases`() {
        val ids = defaultModelsForProvider(ProviderKind.DEEPSEEK).map { it.id }
        assertEquals(listOf("deepseek-v4-flash", "deepseek-v4-pro"), ids)
        assertFalse(ids.contains("deepseek-chat"))
        assertFalse(ids.contains("deepseek-reasoner"))
    }

    @Test
    fun `kimi recommended list has no sunset moonshot v1 ids`() {
        val ids = defaultModelsForProvider(ProviderKind.KIMI).map { it.id }
        assertEquals(listOf("kimi-k2.6", "kimi-k3"), ids)
    }

    @Test
    fun `openrouter recommended claude entry is the current sonnet`() {
        val ids = defaultModelsForProvider(ProviderKind.LLM_ROUTER).map { it.id }
        assertTrue(ids.contains("anthropic/claude-sonnet-4.6"))
        assertFalse(ids.contains("anthropic/claude-3.7-sonnet"))
    }

    @Test
    fun `gemini api models use real api ids`() {
        // Gemini 3.1 Pro's API ID carries the -preview suffix; the bare
        // "gemini-3.1-pro" is not an API model ID.
        assertEquals(
            listOf("gemini-4-argon", "gemini-3.8-flash", "gemini-3.1-pro-preview"),
            GEMINI_API_MODELS.map { it.first },
        )
        assertTrue(GEMINI_API_MODELS.any { it.first == GEMINI_API_DEFAULT_MODEL })
    }
}
