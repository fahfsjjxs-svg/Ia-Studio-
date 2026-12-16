package com.example.data

data class McpBridgeConfig(
    val includeBlender: Boolean = true,
    val includeRoblox: Boolean = true,
    val includeRuStudio: Boolean = true,
    val port: Int = 8000,
    val requireAuthToken: Boolean = false
)

object McpBridgeGenerator {
    fun buildInstallCommand(): String =
        "pip install fastapi uvicorn[standard] mcp pydantic"

    fun buildPythonServer(config: McpBridgeConfig): String {
        val enabledTargets = buildList {
            if (config.includeBlender) add("Blender (bpy)")
            if (config.includeRoblox) add("Roblox Studio")
            if (config.includeRuStudio) add("RuStudio")
        }.ifEmpty { listOf("Studio 3D") }

        return buildString {
            appendLine("# studio3d_mcp_server.py")
            appendLine("# Gerado por Studio 3D & GameDev AI — Servidor FastAPI + MCP (FastMCP)")
            appendLine("# Conectores ativos: ${enabledTargets.joinToString(", ")}")
            appendLine("# Execute: uvicorn studio3d_mcp_server:app --host 0.0.0.0 --port ${config.port}")
            appendLine()
            appendLine("import os")
            appendLine("import uuid")
            appendLine("from collections import deque")
            appendLine("from datetime import datetime, timezone")
            appendLine("from typing import Any, Literal")
            appendLine()
            appendLine("import uvicorn")
            appendLine("from fastapi import FastAPI, Header, HTTPException")
            appendLine("from fastapi.middleware.cors import CORSMiddleware")
            appendLine("from mcp.server.fastmcp import FastMCP")
            appendLine("from pydantic import BaseModel, Field")
            appendLine()
            if (config.requireAuthToken) {
                appendLine("BRIDGE_TOKEN = os.getenv(\"MCP_BRIDGE_TOKEN\", \"troque-este-token\")")
                appendLine()
            }
            appendLine("class BridgeCommand(BaseModel):")
            appendLine("    id: str = Field(default_factory=lambda: str(uuid.uuid4()))")
            appendLine("    target: Literal[\"blender\", \"roblox\", \"rustudio\"]")
            appendLine("    action: str")
            appendLine("    payload: dict[str, Any] = Field(default_factory=dict)")
            appendLine("    created_at: str = Field(default_factory=lambda: datetime.now(timezone.utc).isoformat())")
            appendLine()
            appendLine("class ExecutionAck(BaseModel):")
            appendLine("    command_id: str")
            appendLine("    target: str")
            appendLine("    success: bool")
            appendLine("    output: str = \"\"")
            appendLine()
            appendLine("# Fila de comandos por engine conectada")
            appendLine("COMMAND_QUEUES: dict[str, deque[BridgeCommand]] = {")
            appendLine("    \"blender\": deque(maxlen=100),")
            appendLine("    \"roblox\": deque(maxlen=100),")
            appendLine("    \"rustudio\": deque(maxlen=100),")
            appendLine("}")
            appendLine("EXECUTION_LOGS: deque[ExecutionAck] = deque(maxlen=100)")
            appendLine()
            appendLine("mcp = FastMCP(\"Studio3DGameDevMCP\")")
            appendLine()

            if (config.includeBlender) {
                appendLine("@mcp.tool()")
                appendLine("def blender_run_bpy(code: str, object_name: str = \"GeneratedAsset\") -> dict[str, Any]:")
                appendLine("    \"\"\"Envia um script Python (bpy) para o plugin MCP do Blender executar na cena atual.\"\"\"")
                appendLine("    cmd = BridgeCommand(")
                appendLine("        target=\"blender\",")
                appendLine("        action=\"exec_bpy\",")
                appendLine("        payload={\"code\": code, \"object_name\": object_name},")
                appendLine("    )")
                appendLine("    COMMAND_QUEUES[\"blender\"].append(cmd)")
                appendLine("    return {\"queued\": True, \"command_id\": cmd.id, \"target\": \"blender\"}")
                appendLine()
                appendLine("@mcp.tool()")
                appendLine("def blender_import_glb(glb_url: str, auto_rig_check: bool = True) -> dict[str, Any]:")
                appendLine("    \"\"\"Solicita ao Blender importar um modelo .GLB/.FBX gerado pela Tripo3D com ossos.\"\"\"")
                appendLine("    cmd = BridgeCommand(")
                appendLine("        target=\"blender\",")
                appendLine("        action=\"import_model\",")
                appendLine("        payload={\"url\": glb_url, \"auto_rig_check\": auto_rig_check},")
                appendLine("    )")
                appendLine("    COMMAND_QUEUES[\"blender\"].append(cmd)")
                appendLine("    return {\"queued\": True, \"command_id\": cmd.id, \"url\": glb_url}")
                appendLine()
            }

            if (config.includeRoblox) {
                appendLine("@mcp.tool()")
                appendLine("def roblox_sync_luau(script_name: str, script_type: Literal[\"Script\", \"LocalScript\", \"ModuleScript\"], source: str, parent_path: str = \"StarterGui\") -> dict[str, Any]:")
                appendLine("    \"\"\"Cria ou atualiza um script Luau / ScreenGui dentro do Roblox Studio via plugin HTTP.\"\"\"")
                appendLine("    cmd = BridgeCommand(")
                appendLine("        target=\"roblox\",")
                appendLine("        action=\"upsert_luau_script\",")
                appendLine("        payload={")
                appendLine("            \"name\": script_name,")
                appendLine("            \"class_name\": script_type,")
                appendLine("            \"source\": source,")
                appendLine("            \"parent_path\": parent_path,")
                appendLine("        },")
                appendLine("    )")
                appendLine("    COMMAND_QUEUES[\"roblox\"].append(cmd)")
                appendLine("    return {\"queued\": True, \"command_id\": cmd.id, \"target\": \"roblox\"}")
                appendLine()
            }

            if (config.includeRuStudio) {
                appendLine("@mcp.tool()")
                appendLine("def rustudio_dispatch_scene(scene_node: str, luau_code: str, metadata: dict[str, Any] | None = None) -> dict[str, Any]:")
                appendLine("    \"\"\"Envia nós 3D e scripts Luau para o ambiente RuStudio via ponte MCP.\"\"\"")
                appendLine("    cmd = BridgeCommand(")
                appendLine("        target=\"rustudio\",")
                appendLine("        action=\"sync_scene_node\",")
                appendLine("        payload={")
                appendLine("            \"scene_node\": scene_node,")
                appendLine("            \"luau_code\": luau_code,")
                appendLine("            \"metadata\": metadata or {},")
                appendLine("        },")
                appendLine("    )")
                appendLine("    COMMAND_QUEUES[\"rustudio\"].append(cmd)")
                appendLine("    return {\"queued\": True, \"command_id\": cmd.id, \"target\": \"rustudio\"}")
                appendLine()
            }

            appendLine("@mcp.resource(\"studio3d://status\")")
            appendLine("def get_bridge_status() -> str:")
            appendLine("    return f\"Queues -> blender={len(COMMAND_QUEUES['blender'])}, roblox={len(COMMAND_QUEUES['roblox'])}, rustudio={len(COMMAND_QUEUES['rustudio'])}\"")
            appendLine()
            appendLine("app = FastAPI(title=\"Studio 3D & GameDev MCP Bridge\", version=\"1.0.0\")")
            appendLine("app.add_middleware(")
            appendLine("    CORSMiddleware,")
            appendLine("    allow_origins=[\"*\"],")
            appendLine("    allow_methods=[\"*\"],")
            appendLine("    allow_headers=[\"*\"],")
            appendLine(")")
            appendLine("# Endpoint Streamable HTTP do MCP para clientes de IA (Claude, Cursor, Gemini, etc.)")
            appendLine("app.mount(\"/mcp\", mcp.streamable_http_app())")
            appendLine()
            if (config.requireAuthToken) {
                appendLine("def verify_token(authorization: str | None):")
                appendLine("    if authorization != f\"Bearer {BRIDGE_TOKEN}\":")
                appendLine("        raise HTTPException(status_code=401, detail=\"Token MCP inválido\")")
                appendLine()
            }
            appendLine("@app.get(\"/health\")")
            appendLine("async def health() -> dict[str, Any]:")
            appendLine("    return {")
            appendLine("        \"status\": \"online\",")
            appendLine("        \"targets\": ${enabledTargets.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }},")
            appendLine("        \"pending\": {k: len(v) for k, v in COMMAND_QUEUES.items()},")
            appendLine("    }")
            appendLine()
            appendLine("@app.get(\"/bridge/poll/{target}\")")
            if (config.requireAuthToken) {
                appendLine("async def poll_commands(target: Literal[\"blender\", \"roblox\", \"rustudio\"], authorization: str | None = Header(default=None)) -> dict[str, Any]:")
                appendLine("    verify_token(authorization)")
            } else {
                appendLine("async def poll_commands(target: Literal[\"blender\", \"roblox\", \"rustudio\"]) -> dict[str, Any]:")
            }
            appendLine("    \"\"\"Plugins do Blender, Roblox Studio e RuStudio consultam esta rota para buscar comandos pendentes.\"\"\"")
            appendLine("    queue = COMMAND_QUEUES[target]")
            appendLine("    items = [queue.popleft().model_dump() for _ in range(len(queue))]")
            appendLine("    return {\"target\": target, \"commands\": items}")
            appendLine()
            appendLine("@app.post(\"/bridge/ack\")")
            if (config.requireAuthToken) {
                appendLine("async def ack_command(ack: ExecutionAck, authorization: str | None = Header(default=None)) -> dict[str, str]:")
                appendLine("    verify_token(authorization)")
            } else {
                appendLine("async def ack_command(ack: ExecutionAck) -> dict[str, str]:")
            }
            appendLine("    EXECUTION_LOGS.append(ack)")
            appendLine("    return {\"status\": \"recorded\", \"command_id\": ack.command_id}")
            appendLine()
            appendLine("@app.get(\"/bridge/logs\")")
            appendLine("async def list_logs() -> list[dict[str, Any]]:")
            appendLine("    return [entry.model_dump() for entry in EXECUTION_LOGS]")
            appendLine()
            appendLine("if __name__ == \"__main__\":")
            appendLine("    uvicorn.run(\"studio3d_mcp_server:app\", host=\"0.0.0.0\", port=${config.port}, reload=True)")
        }.trimEnd()
    }
}
