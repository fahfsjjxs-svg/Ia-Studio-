package com.example

import com.example.data.McpBridgeConfig
import com.example.data.McpBridgeGenerator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Studio3dUnitTest {
    @Test
    fun `mcp bridge generator includes selected engines and port`() {
        val code = McpBridgeGenerator.buildPythonServer(
            McpBridgeConfig(
                includeBlender = true,
                includeRoblox = true,
                includeRuStudio = false,
                port = 9090,
                requireAuthToken = true
            )
        )
        assertTrue(code.contains("def blender_run_bpy"))
        assertTrue(code.contains("def roblox_sync_luau"))
        assertFalse(code.contains("def rustudio_dispatch_scene"))
        assertTrue(code.contains("port=9090"))
        assertTrue(code.contains("verify_token"))
        assertTrue(code.contains("app.mount(\"/mcp\", mcp.streamable_http_app())"))
    }
}
