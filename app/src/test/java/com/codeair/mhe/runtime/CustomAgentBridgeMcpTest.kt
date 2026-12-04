package com.codeair.mhe.runtime

import com.codeair.mhe.model.ChatMessage
import com.codeair.mhe.model.ProjectKind
import com.codeair.mhe.model.ProviderKind
import com.codeair.mhe.model.ProviderProfile
import com.codeair.mhe.model.RuntimeEvent
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 18: the Custom bridge declares list_mcp_tools / call_mcp_tool as
 * native model tools and executes them in-app. A raw-socket fake endpoint
 * (com.sun.net.httpserver is not on the unit-test classpath) answers the
 * first turn with a tool call and the second turn with final text.
 */
class CustomAgentBridgeMcpTest {

    @Test
    fun `collector rebuilds a fragmented anthropic tool call`() {
        val collector = StreamingToolCollector(CustomAgentBridge.ApiType.ANTHROPIC)
        collector.onEvent(
            JSONObject(
                """{"type":"content_block_start","index":1,"content_block":{"type":"tool_use","id":"toolu_1","name":"call_mcp_tool","input":{}}}""",
            ),
        )
        collector.onEvent(
            JSONObject(
                """{"type":"content_block_delta","index":1,"delta":{"type":"input_json_delta","partial_json":"{\"server_id\": \"fs\""}}""",
            ),
        )
        collector.onEvent(
            JSONObject(
                """{"type":"content_block_delta","index":1,"delta":{"type":"input_json_delta","partial_json":", \"tool_name\": \"read\"}"}}""",
            ),
        )
        collector.onEvent(JSONObject("""{"type":"content_block_stop","index":1}"""))
        val calls = collector.finish()
        assertEquals(1, calls.size)
        assertEquals("toolu_1", calls[0].id)
        assertEquals("call_mcp_tool", calls[0].name)
        assertEquals(JSONObject("""{"server_id":"fs","tool_name":"read"}""").toString(), JSONObject(calls[0].argumentsJson).toString())
    }

    @Test
    fun `collector rebuilds a fragmented openai tool call`() {
        val collector = StreamingToolCollector(CustomAgentBridge.ApiType.OPENAI)
        collector.onEvent(
            JSONObject(
                """{"choices":[{"delta":{"tool_calls":[{"index":0,"id":"call_1","function":{"name":"list_mcp_tools","arguments":""}}]}}]}""",
            ),
        )
        collector.onEvent(
            JSONObject(
                """{"choices":[{"delta":{"tool_calls":[{"index":0,"function":{"arguments":"{}"}}]}}]}""",
            ),
        )
        val calls = collector.finish()
        assertEquals(1, calls.size)
        assertEquals("call_1", calls[0].id)
        assertEquals("list_mcp_tools", calls[0].name)
    }

    @Test
    fun `collector ignores text only events`() {
        val collector = StreamingToolCollector(CustomAgentBridge.ApiType.ANTHROPIC)
        collector.onEvent(JSONObject("""{"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"hi"}}"""))
        assertTrue(collector.finish().isEmpty())
    }

    @Test
    fun `openai loop executes the tool call and finishes with the follow up text`() {
        val serverSocket = ServerSocket(0, 0, InetAddress.getByName("127.0.0.1"))
        val port = serverSocket.localPort
        val requestBodies = mutableListOf<String>()
        val seenToolCalls = mutableListOf<Triple<String, String, String>>()
        thread(isDaemon = true, name = "custom-mcp-test-server") {
            try {
                repeat(2) { turn ->
                    serverSocket.accept().use { socket ->
                        val reader = socket.getInputStream().bufferedReader()
                        var contentLength = 0
                        var line: String?
                        do {
                            line = reader.readLine()
                            if (line != null && line.startsWith("Content-Length: ")) {
                                contentLength = line.removePrefix("Content-Length: ").trim().toIntOrNull() ?: 0
                            }
                        } while (line != null && line.isNotEmpty())
                        val bodyChars = CharArray(contentLength)
                        var readSoFar = 0
                        while (readSoFar < contentLength) {
                            val read = reader.read(bodyChars, readSoFar, contentLength - readSoFar)
                            if (read < 0) break
                            readSoFar += read
                        }
                        val body = String(bodyChars, 0, readSoFar)
                        synchronized(requestBodies) { requestBodies.add(body) }
                        val out = socket.getOutputStream()
                        val responseBody = if (turn == 0) {
                            // First turn: the model calls call_mcp_tool (non-streamed).
                            """{"choices":[{"message":{"role":"assistant","content":null,"tool_calls":[{"id":"call_1","type":"function","function":{"name":"call_mcp_tool","arguments":"{\"server_id\":\"fs\",\"tool_name\":\"read\",\"arguments\":{}}"}}]}}]}"""
                        } else {
                            // Second turn: final text after the tool result.
                            """{"choices":[{"message":{"role":"assistant","content":"The file says hello."}}]}"""
                        }
                        out.write(
                            ("HTTP/1.1 200 OK\r\nContent-Type: application/json\r\n" +
                                "Content-Length: ${responseBody.length}\r\nConnection: close\r\n\r\n$responseBody").toByteArray(),
                        )
                        out.flush()
                    }
                }
            } catch (_: Exception) {
                // Client went away: nothing to do.
            }
        }
        try {
            val tools = object : McpAgentTools {
                override fun listTools(projectId: String?): String = "fs: read — read a file"
                override fun callTool(serverId: String, toolName: String, arguments: JSONObject, projectId: String?): String {
                    synchronized(seenToolCalls) { seenToolCalls.add(Triple(serverId, toolName, arguments.toString())) }
                    return "hello"
                }
            }
            val provider = ProviderProfile(
                kind = ProviderKind.CUSTOM,
                baseUrl = "http://127.0.0.1:$port",
                model = "test-model",
                dshApi = "openai-completions",
            )
            val bridge = CustomAgentBridge(secretFor = { "key" }, mcpTools = tools)
            val terminalRef = AtomicReference<RuntimeEvent>()
            val text = StringBuilder()
            val doneLatch = CountDownLatch(1)
            thread(isDaemon = true) {
                runBlocking {
                    bridge.events.collect { event ->
                        when (event) {
                            is RuntimeEvent.AssistantDelta -> text.append(event.text)
                            is RuntimeEvent.SessionCompleted,
                            is RuntimeEvent.SessionFailed -> {
                                terminalRef.set(event)
                                doneLatch.countDown()
                            }
                            else -> Unit
                        }
                    }
                }
            }
            val sessionThread = thread {
                runBlocking {
                    bridge.startSession(
                        projectId = "proj",
                        projectSlug = "proj",
                        projectKind = ProjectKind.PROJECT,
                        prompt = "Read the file.",
                        conversationHistory = emptyList<ChatMessage>(),
                        provider = provider,
                    )
                }
            }
            assertTrue(doneLatch.await(30, TimeUnit.SECONDS))
            sessionThread.join(10_000)
            assertTrue(terminalRef.get() is RuntimeEvent.SessionCompleted)
            assertTrue(text.toString().contains("The file says hello."))
            // The tool really ran, with the server and tool the model asked for.
            assertEquals(1, seenToolCalls.size)
            assertEquals("fs", seenToolCalls[0].first)
            assertEquals("read", seenToolCalls[0].second)
            // The first request declared the MCP tools; the second carried the result back.
            assertEquals(2, requestBodies.size)
            assertTrue(JSONObject(requestBodies[0]).getJSONArray("tools").length() == 2)
            assertTrue(requestBodies[1].contains("\"role\":\"tool\""))
            assertTrue(requestBodies[1].contains("hello"))
        } finally {
            runCatching { serverSocket.close() }
        }
    }
}
