import base64
import io
import json
import tempfile
import unittest
import zipfile
from datetime import datetime, timezone
from pathlib import Path
from unittest.mock import patch

import app as server


class ServerPersistenceTests(unittest.TestCase):
    def setUp(self):
        self.temporary_directory = tempfile.TemporaryDirectory()
        self.data_directory = Path(self.temporary_directory.name)
        self.data_patch = patch.object(server, "DATA_DIR", self.data_directory)
        self.data_patch.start()
        self.client = server.app.test_client()

    def tearDown(self):
        self.data_patch.stop()
        self.temporary_directory.cleanup()

    def test_page_health_and_current_resources(self):
        page = self.client.get("/")
        self.assertEqual(page.status_code, 200)
        page.close()
        self.assertTrue(self.client.get("/api/health").json["ok"])

        values = {
            "dhikr/dailyTotals": {"2026-10-23": 12},
            "hadiths/favorites": ["favorite-1"],
            "hadiths/custom": [{"id": "custom-1", "text": "test"}],
            "dua/readings": [{"duaId": "dua-1", "day": "2026-10-27", "readAt": "2026-10-27T09:00:00Z"}],
            "shares/items": [{"id": "shared-1", "title": "مشاركة"}],
            "quran/favorites": [{"id": "2:255", "surah": "البقرة", "ayah": 255, "text": "آية"}],
            "daily-plan/plan": {"tasks": [], "days": {}},
            "private-worship/night-sessions": [],
            "usage/records": {"sessions": []},
            "settings/preferences": {"theme": "dark"},
        }
        for resource, value in values.items():
            with self.subTest(resource=resource):
                response = self.client.put(f"/api/data/{resource}", json=value)
                self.assertEqual(response.status_code, 200)
                self.assertEqual(self.client.get(f"/api/data/{resource}").json, value)

    def test_unknown_resource_is_rejected(self):
        response = self.client.put("/api/data/unknown/resource", json=[])
        self.assertEqual(response.status_code, 404)

    def test_ai_key_is_local_and_never_returned_in_app_state(self):
        key = "test-gemini-key-not-for-production"
        saved = self.client.put("/api/ai/key", json={"key": key})
        self.assertEqual(saved.status_code, 200)
        self.assertEqual(saved.json, {"configured": True, "model": "gemini-3.1-flash-lite"})
        self.assertTrue(self.client.get("/api/ai/status").json["configured"])
        self.assertNotIn(key, json.dumps(self.client.get("/api/state").json))
        exported = self.client.get("/api/export.zip")
        with zipfile.ZipFile(io.BytesIO(exported.data)) as archive:
            self.assertNotIn("settings/gemini-key.json", archive.namelist())
        self.assertEqual(self.client.delete("/api/ai/key").status_code, 200)
        self.assertFalse(self.client.get("/api/ai/status").json["configured"])

    def test_ai_endpoints_reject_non_local_clients(self):
        response = self.client.get("/api/ai/status", environ_base={"REMOTE_ADDR": "192.0.2.10"})
        self.assertEqual(response.status_code, 403)
        cross_origin = self.client.get("/api/ai/status", headers={"Origin": "https://attacker.example"})
        self.assertEqual(cross_origin.status_code, 403)

    def test_gemini_connection_test_uses_exact_model_and_keeps_key_server_side(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        model_catalog = {"models": [{
            "name": "models/gemini-3.1-flash-lite",
            "displayName": "Gemini 3.1 Flash-Lite",
            "supportedGenerationMethods": ["generateContent"],
        }]}
        reply = {"candidates": [{"content": {"parts": [{"text": "جاهز"}]}}]}
        mocked_responses = [
            MockGeminiResponse(json.dumps(model_catalog).encode("utf-8")),
            MockGeminiResponse(json.dumps(reply).encode("utf-8")),
        ]
        with patch.object(server, "urlopen", side_effect=mocked_responses) as request_model:
            response = self.client.post("/api/ai/test")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["model"], "gemini-3.1-flash-lite")
        self.assertTrue(response.json["ok"])
        outgoing = request_model.call_args_list[1].args[0]
        self.assertIn("/models/gemini-3.1-flash-lite:generateContent", outgoing.full_url)
        self.assertEqual(outgoing.get_header("X-goog-api-key"), "test-key")

    def test_available_models_only_include_gemini_generate_content_models(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        catalog = {"models": [
            {"name": "models/gemini-3.8-flash", "displayName": "Gemini 3.8 Flash", "supportedGenerationMethods": ["generateContent"]},
            {"name": "models/gemini-3.8-flash-tts", "displayName": "Gemini 3.8 Flash TTS", "supportedGenerationMethods": ["generateContent"]},
            {"name": "models/gemini-nano-banana-2.1", "displayName": "Nano Banana 2.1", "supportedGenerationMethods": ["generateContent"]},
            {"name": "models/gemini-image", "displayName": "Gemini Image", "supportedGenerationMethods": ["predict"]},
            {"name": "models/embedding-1", "displayName": "Embedding", "supportedGenerationMethods": ["embedContent"]},
        ]}
        with patch.object(server, "urlopen", return_value=MockGeminiResponse(json.dumps(catalog).encode("utf-8"))) as request_models:
            response = self.client.get("/api/ai/models")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["models"], [{"id": "gemini-3.8-flash", "displayName": "Gemini 3.8 Flash"}])
        self.assertNotIn("test-key", response.get_data(as_text=True))
        self.assertIn("/v1beta/models?pageSize=1000", request_models.call_args.args[0].full_url)

    def test_gemini_test_turns_network_timeout_into_actionable_response(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        model_catalog = {"models": [{"name": "models/gemini-3.1-flash-lite", "supportedGenerationMethods": ["generateContent"]}]}
        with patch.object(server, "urlopen", side_effect=[
            MockGeminiResponse(json.dumps(model_catalog).encode("utf-8")),
            TimeoutError("timed out"),
        ]):
            response = self.client.post("/api/ai/test", json={"model": "gemini-3.1-flash-lite"})

        self.assertEqual(response.status_code, 502)
        self.assertIn("انتهت مهلة انتظار رد Gemini", response.json["error"])

    def test_gemini_agent_uses_requested_model_and_confirms_resource_changes(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        self.client.put("/api/data/dhikr/counters", json=[{"id": "existing", "count": 1}])
        function_call = {
            "candidates": [{"content": {"role": "model", "parts": [{"functionCall": {
                "name": "propose_resource_update",
                "args": {
                    "resource": "dhikr/counters",
                    "value_json": '[{"id":"changed","count":2}]',
                    "reason": "تعديل العداد بناء على طلب المستخدم",
                },
            }}]}}],
        }
        final_answer = {"candidates": [{"content": {"role": "model", "parts": [{"text": "أعددت التعديل للمراجعة."}]}}]}
        mocked_responses = [
            MockGeminiResponse(json.dumps(function_call).encode("utf-8")),
            MockGeminiResponse(json.dumps(final_answer).encode("utf-8")),
        ]
        with patch.object(server, "urlopen", side_effect=mocked_responses) as request_model:
            response = self.client.post("/api/ai/chat", data={
                "chatId": "chat-test",
                "history": json.dumps([{"role": "user", "text": "عدّل العداد"}], ensure_ascii=False),
            })

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["model"], "gemini-3.1-flash-lite")
        self.assertEqual(len(response.json["pendingActions"]), 1)
        self.assertIn('"id": "changed"', response.json["pendingActions"][0]["preview"])
        outgoing = request_model.call_args_list[0].args[0]
        self.assertIn("/models/gemini-3.1-flash-lite:generateContent", outgoing.full_url)
        self.assertEqual(outgoing.get_header("X-goog-api-key"), "test-key")
        self.assertEqual(self.client.get("/api/data/dhikr/counters").json, [{"id": "existing", "count": 1}])

        action_id = response.json["pendingActions"][0]["id"]
        applied = self.client.post("/api/ai/action", json={"actionId": action_id, "chatId": "chat-test", "approve": True})
        self.assertEqual(applied.status_code, 200)
        self.assertEqual(self.client.get("/api/data/dhikr/counters").json, [{"id": "changed", "count": 2}])

    def test_ai_agent_scope_blocks_unapproved_resource_writes(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        saved = self.client.put("/api/ai/agents", json={"agents": [{
            "id": "reader",
            "name": "قارئ",
            "model": "gemini-3.1-flash-lite",
            "goal": "اقرأ فقط",
            "readResources": ["dhikr/counters"],
            "writeResources": [],
        }]})
        self.assertEqual(saved.status_code, 200)

        function_call = {"candidates": [{"content": {"role": "model", "parts": [{"functionCall": {
            "name": "propose_resource_update",
            "args": {"resource": "dhikr/counters", "value_json": "[]", "reason": "طلب تعديل"},
        }}]}}]}
        final_answer = {"candidates": [{"content": {"role": "model", "parts": [{"text": "لا أملك صلاحية الكتابة."}]}}]}
        with patch.object(server, "urlopen", side_effect=[
            MockGeminiResponse(json.dumps(function_call).encode("utf-8")),
            MockGeminiResponse(json.dumps(final_answer).encode("utf-8")),
        ]) as gemini_calls:
            response = self.client.post("/api/ai/chat", data={
                "chatId": "reader-chat",
                "agentId": "reader",
                "history": json.dumps([{"role": "user", "text": "عدّل البيانات"}], ensure_ascii=False),
            })

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["pendingActions"], [])
        self.assertEqual(self.client.get("/api/data/dhikr/counters").json, [])
        payload = json.loads(gemini_calls.call_args_list[0].args[0].data)
        declarations = payload["tools"][0]["functionDeclarations"]
        update_tool = next(tool for tool in declarations if tool["name"] == "propose_resource_update")
        self.assertEqual(update_tool["parameters"]["properties"]["resource"]["enum"], [])

    def test_openrouter_key_and_selected_model_are_kept_server_side(self):
        class MockOpenRouterResponse(io.BytesIO):
            headers = {}

        key = "test-openrouter-key"
        saved = self.client.put("/api/ai/key/openrouter", json={"key": key})
        self.assertEqual(saved.status_code, 200)
        self.assertTrue(self.client.get("/api/ai/status").json["providers"]["openrouter"]["configured"])
        self.assertNotIn(key, json.dumps(self.client.get("/api/state").json))

        agents = [{
            "id": "openrouter-agent", "name": "وكيل OpenRouter", "provider": "openrouter",
            "model": "anthropic/claude-3.7-sonnet", "role": "repair", "goal": "راجع المشروع",
            "readResources": ["dhikr/counters"], "writeResources": ["dhikr/counters"],
            "allowCodeRead": True, "allowCodeEdits": True, "allowTests": True,
        }]
        self.assertEqual(self.client.put("/api/ai/agents", json={"agents": agents}).status_code, 200)
        reply = {"choices": [{"message": {"role": "assistant", "content": "تم الفحص."}}]}
        with patch.object(server, "urlopen", return_value=MockOpenRouterResponse(json.dumps(reply).encode("utf-8"))) as request_model:
            response = self.client.post("/api/ai/chat", data={
                "chatId": "openrouter-chat", "agentId": "openrouter-agent",
                "history": json.dumps([{"role": "user", "text": "افحص"}], ensure_ascii=False),
            })

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["provider"], "openrouter")
        self.assertEqual(response.json["model"], "anthropic/claude-3.7-sonnet")
        outgoing = request_model.call_args.args[0]
        self.assertEqual(outgoing.get_header("Authorization"), "Bearer test-openrouter-key")
        request_payload = json.loads(outgoing.data)
        self.assertEqual(request_payload["model"], "anthropic/claude-3.7-sonnet")
        read_tool = next(tool["function"] for tool in request_payload["tools"] if tool["function"]["name"] == "read_app_resource")
        self.assertEqual(read_tool["parameters"]["type"], "object")
        self.assertEqual(read_tool["parameters"]["properties"]["resource"]["type"], "string")
        exported = self.client.get("/api/export.zip")
        with zipfile.ZipFile(io.BytesIO(exported.data)) as archive:
            self.assertNotIn("settings/openrouter-key.json", archive.namelist())
        self.assertEqual(self.client.delete("/api/ai/key/openrouter").status_code, 200)

    def test_ai_agent_configuration_is_limited_to_five(self):
        agents = [{
            "id": f"agent-{index}", "name": f"وكيل {index}", "model": "gemini-3.1-flash-lite",
            "readResources": [], "writeResources": [],
        } for index in range(5)]
        saved = self.client.put("/api/ai/agents", json={"agents": agents})
        self.assertEqual(saved.status_code, 200)
        self.assertEqual(self.client.get("/api/ai/agents").json["agents"], saved.json["agents"])
        agents.append({"id": "agent-6", "name": "السادس", "model": "gemini-3.1-flash-lite", "readResources": [], "writeResources": []})
        self.assertEqual(self.client.put("/api/ai/agents", json={"agents": agents}).status_code, 400)

    def test_repair_agent_can_consult_one_saved_agent(self):
        class MockResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key/openrouter", json={"key": "openrouter-key"})
        self.client.put("/api/ai/key", json={"key": "google-key"})
        agents = [
            {
                "id": "repair", "name": "منسق الإصلاح", "provider": "openrouter", "model": "openai/gpt-4o-mini",
                "role": "repair", "readResources": [], "writeResources": [], "allowAgentConsult": True,
            },
            {
                "id": "auditor", "name": "الفاحص", "provider": "google", "model": "gemini-3.1-flash-lite",
                "role": "audit", "readResources": [], "writeResources": [],
            },
        ]
        self.assertEqual(self.client.put("/api/ai/agents", json={"agents": agents}).status_code, 200)
        consult = {"choices": [{"message": {"role": "assistant", "tool_calls": [{
            "id": "consult-1", "type": "function", "function": {"name": "consult_agent", "arguments": json.dumps({
                "agentId": "auditor", "task": "افحص تناسق الشيفرة واقترح ملاحظات فقط",
            })},
        }]}}]}
        peer_answer = {"candidates": [{"content": {"role": "model", "parts": [{"text": "لم أجد مشكلة مؤكدة."}]}}]}
        coordinator_answer = {"choices": [{"message": {"role": "assistant", "content": "اكتملت المراجعة المشتركة."}}]}
        with patch.object(server, "urlopen", side_effect=[
            MockResponse(json.dumps(consult).encode("utf-8")),
            MockResponse(json.dumps(peer_answer).encode("utf-8")),
            MockResponse(json.dumps(coordinator_answer).encode("utf-8")),
        ]) as calls:
            response = self.client.post("/api/ai/chat", data={
                "chatId": "repair-chat", "agentId": "repair",
                "history": json.dumps([{"role": "user", "text": "نسق فحصًا مع الفاحص"}], ensure_ascii=False),
            })

        self.assertEqual(response.status_code, 200)
        self.assertIn("اكتملت المراجعة", response.json["text"])
        self.assertTrue(any(item["type"] == "consultation" for item in response.json["activity"]))
        self.assertEqual(calls.call_count, 3)
        self.assertEqual(calls.call_args_list[1].args[0].get_header("X-goog-api-key"), "google-key")

    def test_data_writes_are_recorded_in_metadata_only_ai_activity(self):
        self.client.put("/api/data/dhikr/counters", json=[{"id": "private-value", "count": 1}])
        self.assertEqual(self.client.post("/api/activity/session", json={"event": "app_opened"}).status_code, 200)
        self.assertEqual(self.client.post("/api/activity/session", json={"event": []}).status_code, 400)
        activity = self.client.get("/api/data/ai/activity").json
        self.assertTrue(any(item["resource"] == "dhikr/counters" and item["event"] == "data_changed" for item in activity))
        self.assertTrue(any(item["event"] == "app_opened" for item in activity))
        self.assertNotIn("private-value", json.dumps(activity))

    def test_project_code_edit_requires_approval_and_rechecks_file(self):
        class MockOpenRouterResponse(io.BytesIO):
            headers = {}

        temporary_project = tempfile.TemporaryDirectory()
        project_path = Path(temporary_project.name)
        source_file = project_path / "sample.js"
        source_file.write_text("const label = 'before';\n", encoding="utf-8")
        self.client.put("/api/ai/key/openrouter", json={"key": "test-key"})
        self.client.put("/api/ai/agents", json={"agents": [{
            "id": "repair", "name": "مصلح", "provider": "openrouter", "model": "openai/gpt-4o-mini",
            "role": "repair", "goal": "إصلاح تدريجي", "readResources": [], "writeResources": [],
            "allowCodeRead": True, "allowCodeEdits": True, "allowTests": False,
        }]})
        tool_call = {"choices": [{"message": {"role": "assistant", "tool_calls": [{
            "id": "edit-1", "type": "function", "function": {"name": "propose_project_edit", "arguments": json.dumps({
                "path": "sample.js", "old_text": "const label = 'before';", "new_text": "const label = 'after';", "reason": "تصحيح النص",
            })},
        }]}}]}
        final_answer = {"choices": [{"message": {"role": "assistant", "content": "أعددت التعديل للمراجعة."}}]}
        with patch.object(server, "BASE_DIR", project_path), patch.object(server, "urlopen", side_effect=[
            MockOpenRouterResponse(json.dumps(tool_call).encode("utf-8")),
            MockOpenRouterResponse(json.dumps(final_answer).encode("utf-8")),
        ]):
            response = self.client.post("/api/ai/chat", data={
                "chatId": "code-chat", "agentId": "repair",
                "history": json.dumps([{"role": "user", "text": "صحح النص"}], ensure_ascii=False),
            })
            self.assertEqual(response.status_code, 200)
            self.assertEqual(source_file.read_text(encoding="utf-8"), "const label = 'before';\n")
            action_id = response.json["pendingActions"][0]["id"]
            approved = self.client.post("/api/ai/action", json={"actionId": action_id, "chatId": "code-chat", "approve": True})
            self.assertEqual(approved.status_code, 200)
            self.assertEqual(source_file.read_text(encoding="utf-8"), "const label = 'after';\n")
        temporary_project.cleanup()

    def test_ai_agent_can_stage_multiple_resource_updates_for_approval(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        self.client.put("/api/data/dhikr/counters", json=[])
        self.client.put("/api/private-worship/day/2026-10-24", json={
            "date": "2026-10-24", "entries": [{"name": "قديم", "repetitions": 1, "elapsedSeconds": 0}],
        })
        function_calls = {"candidates": [{"content": {"role": "model", "parts": [
            {"functionCall": {"name": "propose_resource_update", "args": {
                "resource": "dhikr/counters", "value_json": '[{"id":"new","name":"ذكر","count":0}]', "reason": "إضافة ذكر",
            }}},
            {"functionCall": {"name": "propose_resource_update", "args": {
                "resource": "private-worship/days",
                "value_json": '{"2026-10-24":{"date":"2026-10-24","entries":[{"name":"جديد","repetitions":2,"elapsedSeconds":10}]}}',
                "reason": "تحديث سجل اليوم",
            }}},
        ]}}]}
        final_answer = {"candidates": [{"content": {"role": "model", "parts": [{"text": "جهزت التغييرين للمراجعة."}]}}]}
        with patch.object(server, "urlopen", side_effect=[
            MockGeminiResponse(json.dumps(function_calls).encode("utf-8")),
            MockGeminiResponse(json.dumps(final_answer).encode("utf-8")),
        ]):
            response = self.client.post("/api/ai/chat", data={
                "chatId": "multi-change-chat",
                "history": json.dumps([{"role": "user", "text": "أضف ذكرًا وعدّل سجل اليوم"}], ensure_ascii=False),
            })

        self.assertEqual(response.status_code, 200)
        self.assertEqual(len(response.json["pendingActions"]), 2)
        self.assertEqual(self.client.get("/api/data/dhikr/counters").json, [])
        self.assertEqual(self.client.get("/api/private-worship/day/2026-10-24").json["entries"][0]["name"], "قديم")
        for action in response.json["pendingActions"]:
            approved = self.client.post("/api/ai/action", json={
                "actionId": action["id"], "chatId": "multi-change-chat", "approve": True,
            })
            self.assertEqual(approved.status_code, 200)
        self.assertEqual(self.client.get("/api/data/dhikr/counters").json[0]["name"], "ذكر")
        self.assertEqual(self.client.get("/api/private-worship/day/2026-10-24").json["entries"][0]["name"], "جديد")

    def test_gemini_chat_encodes_image_and_uses_the_configured_model(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        reply = {"candidates": [{"content": {"role": "model", "parts": [{"text": "أرى صورة تجريبية."}]}}]}
        with patch.object(server, "urlopen", return_value=MockGeminiResponse(json.dumps(reply).encode("utf-8"))) as request_model:
            response = self.client.post("/api/ai/chat", data={
                "chatId": "chat-image",
                "history": json.dumps([{"role": "user", "text": "صف هذه الصورة"}], ensure_ascii=False),
                "attachments": (io.BytesIO(b"image-bytes"), "photo.png", "image/png"),
            }, content_type="multipart/form-data")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["model"], "gemini-3.1-flash-lite")
        outgoing = request_model.call_args.args[0]
        payload = json.loads(outgoing.data)
        self.assertIn("/models/gemini-3.1-flash-lite:generateContent", outgoing.full_url)
        self.assertEqual(payload["contents"][-1]["parts"][1]["inlineData"]["mimeType"], "image/png")
        self.assertEqual(base64.b64decode(payload["contents"][-1]["parts"][1]["inlineData"]["data"]), b"image-bytes")

    def test_gemini_chat_uses_the_selected_model(self):
        class MockGeminiResponse(io.BytesIO):
            headers = {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        reply = {"candidates": [{"content": {"role": "model", "parts": [{"text": "اختبار النموذج المحدد."}]}}]}
        with patch.object(server, "urlopen", return_value=MockGeminiResponse(json.dumps(reply).encode("utf-8"))) as request_model:
            response = self.client.post("/api/ai/chat", data={
                "chatId": "chat-model-selection",
                "model": "gemini-3.8-flash",
                "history": json.dumps([{"role": "user", "text": "مرحبا"}], ensure_ascii=False),
            })

        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["model"], "gemini-3.8-flash")
        self.assertIn("/models/gemini-3.8-flash:generateContent", request_model.call_args.args[0].full_url)

    def test_gemini_chat_uploads_video_before_sending_file_reference(self):
        class MockGeminiResponse(io.BytesIO):
            def __init__(self, body=b"", headers=None):
                super().__init__(body)
                self.headers = headers or {}

        self.client.put("/api/ai/key", json={"key": "test-key"})
        file_response = {"file": {"name": "files/video-1", "uri": "https://generativelanguage.googleapis.com/files/video-1", "state": "ACTIVE"}}
        model_response = {"candidates": [{"content": {"role": "model", "parts": [{"text": "تم تحليل الفيديو."}]}}]}
        mocked_responses = [
            MockGeminiResponse(headers={"X-Goog-Upload-URL": "https://upload.test/video-1"}),
            MockGeminiResponse(json.dumps(file_response).encode("utf-8")),
            MockGeminiResponse(json.dumps(model_response).encode("utf-8")),
        ]
        with patch.object(server, "urlopen", side_effect=mocked_responses) as gemini_calls:
            response = self.client.post("/api/ai/chat", data={
                "chatId": "chat-video",
                "history": json.dumps([{"role": "user", "text": "حلل هذا الفيديو"}], ensure_ascii=False),
                "attachments": (io.BytesIO(b"video-bytes"), "clip.mp4", "video/mp4"),
            }, content_type="multipart/form-data")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(gemini_calls.call_count, 3)
        upload_request = gemini_calls.call_args_list[1].args[0]
        self.assertEqual(upload_request.data, b"video-bytes")
        generate_request = gemini_calls.call_args_list[2].args[0]
        model_payload = json.loads(generate_request.data)
        self.assertEqual(model_payload["contents"][-1]["parts"][1]["fileData"]["fileUri"], file_response["file"]["uri"])

    def test_night_times_endpoint_returns_only_isha_and_fajr_schedules(self):
        base = server.calendar_date(2026, 11, 2)

        def fake_schedule(day):
            return {
                "date": day.isoformat(),
                "isha": "20:14",
                "fajr": "05:42",
                "hijri": "12 جمادى الأولى 1448",
            }

        with patch.object(server, "fetch_prayer_schedule", side_effect=fake_schedule) as fetch:
            response = self.client.get("/api/private-worship/night-times?date=2026-11-02")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(set(response.json["schedules"]), {"2026-11-01", "2026-11-02", "2026-11-03"})
        self.assertEqual(set(response.json["schedules"]["2026-11-02"]), {"date", "isha", "fajr", "hijri"})
        self.assertEqual(fetch.call_count, 3)
        self.assertEqual(self.client.get("/api/private-worship/night-times?date=invalid").status_code, 400)

    def test_prayer_time_fetch_uses_cache_when_provider_is_unreachable(self):
        cached = {"2026-11-02": {"date": "2026-11-02", "isha": "20:14", "fajr": "05:42", "hijri": "12 جمادى الأولى 1448"}}
        server.write_prayer_times_cache(cached)
        with patch.object(server, "urlopen", side_effect=OSError("offline")):
            self.assertEqual(server.fetch_prayer_schedule(server.calendar_date(2026, 11, 2)), cached["2026-11-02"])

    def test_prayer_time_fetch_requests_method_three_and_keeps_only_night_times(self):
        provider_response = {
            "data": {
                "timings": {"Fajr": "05:42 (AST)", "Isha": "20:14 (AST)", "Dhuhr": "12:30"},
                "date": {"hijri": {"day": "12", "month": {"ar": "جمادى الأولى"}, "year": "1448"}},
            },
        }
        response = io.BytesIO(json.dumps(provider_response).encode("utf-8"))
        with patch.object(server, "urlopen", return_value=response) as open_url:
            schedule = server.fetch_prayer_schedule(server.calendar_date(2026, 11, 2))

        requested = open_url.call_args.args[0]
        self.assertIn("/timingsByCity/02-11-2026?", requested.full_url)
        self.assertIn("method=3", requested.full_url)
        self.assertEqual(schedule, {
            "date": "2026-11-02",
            "isha": "20:14",
            "fajr": "05:42",
            "hijri": "12 جمادى الأولى 1448",
        })

    def test_night_worker_ends_session_and_clamps_running_timer_at_fajr(self):
        fajr = datetime(2026, 11, 3, 5, 0, tzinfo=timezone.utc)
        session = {
            "id": "night-2026-11-02",
            "nightDate": "2026-11-02",
            "fajrAt": fajr.isoformat(),
            "status": "active",
            "activities": [{
                "id": "qiyam",
                "timerStartedAt": (fajr - server.timedelta(minutes=30)).isoformat(),
                "elapsedSeconds": 15,
            }],
        }
        self.client.put("/api/data/private-worship/night-sessions", json=[session])

        self.assertEqual(server.process_night_worship_sessions(fajr + server.timedelta(hours=2)), 1)

        saved = self.client.get("/api/data/private-worship/night-sessions").json[0]
        self.assertEqual(saved["status"], "ended")
        self.assertEqual(saved["endedAt"], fajr.isoformat())
        self.assertEqual(saved["activities"][0]["elapsedSeconds"], 1815)
        self.assertEqual(saved["activities"][0]["timerStartedAt"], "")

    def test_due_reminder_uses_native_delivery_and_reschedules_from_now(self):
        now = datetime.now(timezone.utc)
        self.client.put("/api/data/settings/preferences", json={
            "notificationSettings": {
                "enabled": True,
                "delivery": "termux",
                "categories": {"dhikr": {"enabled": True}},
            },
        })
        self.client.put("/api/data/notifications/reminders", json=[{
            "id": "dhikr-repeat",
            "kind": "dhikr",
            "title": "تذكير الذكر",
            "body": "حان وقت الذكر",
            "triggerAt": (now - server.timedelta(hours=3)).isoformat(),
            "repeatMinutes": 60,
            "enabled": True,
        }])

        with patch.object(server, "send_termux_notification", return_value=(True, "termux-notification")) as send:
            server.process_due_reminders(now)

        send.assert_called_once_with("تذكير الذكر", "حان وقت الذكر")
        saved = self.client.get("/api/data/notifications/reminders").json[0]
        self.assertGreater(datetime.fromisoformat(saved["triggerAt"]), now)
        self.assertEqual(self.client.get("/api/notifications/pending").json, [])

    def test_due_reminder_queues_browser_fallback_once(self):
        now = datetime.now(timezone.utc)
        self.client.put("/api/data/settings/preferences", json={
            "notificationSettings": {
                "enabled": True,
                "delivery": "auto",
                "categories": {"dua": {"enabled": True}},
            },
        })
        self.client.put("/api/data/notifications/reminders", json=[{
            "id": "dua-once",
            "kind": "dua",
            "title": "تذكير الدعاء",
            "body": "دعاء اليوم",
            "triggerAt": (now - server.timedelta(minutes=1)).isoformat(),
            "repeatMinutes": 0,
            "enabled": True,
        }])

        with patch.object(server, "send_termux_notification", return_value=(False, "none")):
            server.process_due_reminders(now)

        self.assertEqual(self.client.get("/api/notifications/pending").json[0]["title"], "تذكير الدعاء")
        self.assertEqual(self.client.get("/api/notifications/pending").json, [])

    def test_zip_backup_round_trip(self):
        source = {
            "dhikr/counters": [{"id": "counter-1", "total": 42}],
            "dua/readings": [{"duaId": "dua-1", "day": "2026-10-27", "readAt": "2026-10-27T09:00:00Z"}],
            "daily-plan/plan": {"tasks": [{"id": "task-1", "title": "صحة", "category": "health", "period": "morning", "weekdays": [1, 2], "optional": True}], "days": {"2026-10-27": {"statuses": {"task-1": "done"}}}},
            "private-worship/night-sessions": [{"id": "night-1", "status": "completed", "startedAt": "2026-10-27T21:00:00Z", "fajrAt": "2026-10-28T05:00:00Z", "segments": [{"title": "قيام الليل", "count": 8, "elapsedSeconds": 900, "completedAt": "2026-10-27T21:15:00Z"}]}],
            "quran/favorites": [{"id": "2:255", "surah": "البقرة", "ayah": 255, "text": "آية"}],
        }
        for resource, value in source.items():
            self.assertEqual(self.client.put(f"/api/data/{resource}", json=value).status_code, 200)

        exported = self.client.get("/api/export.zip")
        self.assertEqual(exported.status_code, 200)
        self.assertEqual(exported.mimetype, "application/zip")
        with zipfile.ZipFile(io.BytesIO(exported.data)) as archive:
            self.assertIn("backup.json", archive.namelist())
            payload = json.loads(archive.read("backup.json"))
        self.assertEqual(payload["dhikr/counters"], source["dhikr/counters"])
        self.assertEqual(payload["dua/readings"], source["dua/readings"])
        self.assertEqual(payload["daily-plan/plan"], source["daily-plan/plan"])
        self.assertEqual(payload["private-worship/night-sessions"], source["private-worship/night-sessions"])
        self.assertEqual(payload["quran/favorites"], source["quran/favorites"])

        replacement = {"dhikr/counters": [{"id": "counter-2", "total": 7}]}
        zipped = io.BytesIO()
        with zipfile.ZipFile(zipped, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            archive.writestr("backup.json", json.dumps(replacement))
        restored = self.client.post("/api/import.zip", data=zipped.getvalue(), content_type="application/zip")
        self.assertEqual(restored.status_code, 200)
        self.assertEqual(self.client.get("/api/data/dhikr/counters").json, replacement["dhikr/counters"])
        self.assertEqual(self.client.get("/api/data/dua/readings").json, source["dua/readings"])
        self.assertEqual(self.client.get("/api/data/daily-plan/plan").json, source["daily-plan/plan"])
        self.assertEqual(self.client.get("/api/data/private-worship/night-sessions").json, source["private-worship/night-sessions"])
        self.assertEqual(self.client.get("/api/data/quran/favorites").json, source["quran/favorites"])

    def test_invalid_zip_does_not_change_saved_data(self):
        original = [{"id": "preserved", "total": 5}]
        self.client.put("/api/data/dhikr/counters", json=original)
        response = self.client.post("/api/import.zip", data=b"not a zip", content_type="application/zip")
        self.assertEqual(response.status_code, 400)
        self.assertEqual(self.client.get("/api/data/dhikr/counters").json, original)

    def test_share_target_saves_to_shares_and_restores_image_backup(self):
        image_bytes = b"test-image-bytes"
        response = self.client.post("/share-target", data={
            "title": "مشاركة للتجربة",
            "text": "نص وصل من تطبيق آخر",
            "url": "https://example.test/article",
            "files": (io.BytesIO(image_bytes), "photo.jpg", "image/jpeg"),
        }, content_type="multipart/form-data")
        self.assertEqual(response.status_code, 303)
        self.assertEqual(response.location, "/?shared=1")

        shares = self.client.get("/api/data/shares/items").json
        self.assertEqual(len(shares), 1)
        self.assertEqual(shares[0]["title"], "مشاركة للتجربة")
        self.assertEqual(shares[0]["text"], "نص وصل من تطبيق آخر")
        self.assertEqual(shares[0]["url"], "https://example.test/article")
        self.assertEqual(self.client.get("/api/data/ideas/notes").json, [])
        media_id = shares[0]["attachments"][0]["id"]
        image_response = self.client.get(f"/shared-media/{media_id}")
        self.assertEqual(image_response.data, image_bytes)
        image_response.close()

        exported = self.client.get("/api/export.zip")
        with zipfile.ZipFile(io.BytesIO(exported.data)) as archive:
            self.assertIn(f"shared-media/{media_id}", archive.namelist())
        (self.data_directory / "shared-media" / media_id).unlink()
        restored = self.client.post("/api/import.zip", data=exported.data, content_type="application/zip")
        self.assertEqual(restored.status_code, 200)
        image_response = self.client.get(f"/shared-media/{media_id}")
        self.assertEqual(image_response.data, image_bytes)
        image_response.close()

        json_backup = self.client.get("/api/export")
        payload = json.loads(json_backup.data)
        self.assertIn(media_id, payload["shared-media"])
        json_backup.close()
        (self.data_directory / "shared-media" / media_id).unlink()
        restored_json = self.client.post("/api/import", json={"data": payload})
        self.assertEqual(restored_json.status_code, 200)
        image_response = self.client.get(f"/shared-media/{media_id}")
        self.assertEqual(image_response.data, image_bytes)
        image_response.close()

    def test_share_target_accepts_generic_files_as_downloads(self):
        file_bytes = b"document content"
        response = self.client.post("/share-target", data={
            "files": (io.BytesIO(file_bytes), "notes.xyz", "application/x-custom"),
        }, content_type="multipart/form-data")
        self.assertEqual(response.status_code, 303)
        self.assertEqual(response.location, "/?shared=1")
        share = self.client.get("/api/data/shares/items").json[0]
        media_id = share["attachments"][0]["id"]
        self.assertEqual(share["attachments"][0]["mimeType"], "application/octet-stream")
        file_response = self.client.get(f"/shared-media/{media_id}")
        self.assertEqual(file_response.data, file_bytes)
        self.assertIn("attachment", file_response.headers["Content-Disposition"])
        file_response.close()

    def test_share_target_preserves_a_url_shared_without_an_image(self):
        response = self.client.post("/share-target", data={
            "url": "https://example.test/post/42",
        }, content_type="multipart/form-data")
        self.assertEqual(response.location, "/?shared=1")
        share = self.client.get("/api/data/shares/items").json[0]
        self.assertEqual(share["url"], "https://example.test/post/42")
        self.assertEqual(share["text"], "")
        self.assertEqual(share["attachments"], [])

    def test_share_target_recognizes_jpg_when_provider_uses_generic_mime(self):
        response = self.client.post("/share-target", data={
            "files": (io.BytesIO(b"image bytes"), "photo.jpg", "application/octet-stream"),
        }, content_type="multipart/form-data")
        self.assertEqual(response.location, "/?shared=1")
        attachment = self.client.get("/api/data/shares/items").json[0]["attachments"][0]
        self.assertEqual(attachment["mimeType"], "image/jpeg")
        image_response = self.client.get(f"/shared-media/{attachment['id']}")
        self.assertNotIn("attachment", image_response.headers["Content-Disposition"])
        image_response.close()

    def test_deleting_share_removes_its_attachments(self):
        self.client.post("/share-target", data={
            "text": "مشاركة للحذف",
            "files": (io.BytesIO(b"image bytes"), "photo.png", "image/png"),
        }, content_type="multipart/form-data")
        share = self.client.get("/api/data/shares/items").json[0]
        media_id = share["attachments"][0]["id"]
        response = self.client.delete(f"/api/shares/{share['id']}")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(self.client.get("/api/data/shares/items").json, [])
        self.assertEqual(self.client.get(f"/shared-media/{media_id}").status_code, 404)

    def test_root_service_worker_allows_pwa_scope(self):
        response = self.client.get("/sw.js")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.headers["Service-Worker-Allowed"], "/")
        self.assertIn(b"wird-shell-v36", response.data)
        self.assertIn(b"/static/js/desktop.js", response.data)
        self.assertIn(b"/static/css/desktop.css", response.data)
        self.assertIn(b"/static/js/pwa-launch.js", response.data)
        self.assertIn(b"/static/js/pwa-badge.js", response.data)
        self.assertIn(b"/static/js/pwa-updates.js", response.data)
        self.assertIn(b"/static/css/pwa.css", response.data)
        response.close()

    def test_manifest_serves_lunar_icons_for_app_installation(self):
        manifest_response = self.client.get("/static/manifest.json")
        manifest = manifest_response.json
        manifest_response.close()
        icon_paths = {icon["sizes"]: icon["src"] for icon in manifest["icons"]}
        self.assertEqual(icon_paths["192x192"], "/static/app-icons/icon-192.png")
        self.assertEqual(icon_paths["512x512"], "/static/app-icons/icon-512.png")
        self.assertEqual(icon_paths["any"], "/static/app-icons/wird-orb.svg")
        self.assertEqual(manifest["id"], "/")
        self.assertEqual(manifest["scope"], "/")
        self.assertEqual(manifest["start_url"], "/?source=pwa")
        self.assertIn("window-controls-overlay", manifest["display_override"])
        self.assertEqual(manifest["launch_handler"]["client_mode"], ["navigate-existing", "auto"])
        self.assertEqual(manifest["share_target"]["action"], "/share-target")
        self.assertEqual(manifest["share_target"]["method"], "POST")
        self.assertEqual({shortcut["url"] for shortcut in manifest["shortcuts"]}, {
            "/?open=dhikr", "/?open=dua", "/?open=quran-favorites", "/?open=daily-plan",
        })
        screenshot_paths = {screenshot["src"] for screenshot in manifest["screenshots"]}
        self.assertEqual(screenshot_paths, {
            "/static/screenshots/phone-home.png", "/static/screenshots/desktop-home.png",
        })
        for path in [*icon_paths.values(), *screenshot_paths]:
            with self.subTest(path=path):
                response = self.client.get(path)
                self.assertEqual(response.status_code, 200)
                response.close()

    def test_private_worship_records_are_in_stats_and_normal_backups(self):
        self.assertEqual(self.client.get("/api/private-worship/settings").status_code, 404)
        day_record = {
            "date": "2026-10-23",
            "session": {"startAt": "2026-10-23T00:00:00Z", "endAt": "2026-10-24T00:00:00Z"},
            "entries": [{"id": "private-1", "name": "ورد", "elapsedSeconds": 90, "repetitions": 4}],
            "archivedAt": None,
        }
        self.assertEqual(self.client.put("/api/private-worship/day/2026-10-23", json=day_record).status_code, 200)
        self.assertEqual(self.client.get("/api/private-worship/day/2026-10-23").json["entries"][0]["repetitions"], 4)
        self.assertEqual(self.client.get("/api/private-worship/day/2026-13-40").status_code, 400)
        self.assertEqual(len(self.client.get("/api/private-worship/archives").json), 1)
        self.assertEqual(self.client.get("/api/private-worship/stats").json, {
            "days": 1, "activities": 1, "repetitions": 4, "elapsedSeconds": 90,
        })
        json_response = self.client.get("/api/export")
        json_export = json.loads(json_response.data)
        json_response.close()
        self.assertEqual(json_export["private-worship/days"]["2026-10-23"]["entries"][0]["repetitions"], 4)

        private_directory = self.data_directory / "private-worship"
        self.assertTrue((private_directory / "2026-10-23.json").is_file())
        with zipfile.ZipFile(io.BytesIO(self.client.get("/api/export.zip").data)) as archive:
            payload = json.loads(archive.read("backup.json"))
        self.assertEqual(payload["private-worship/days"]["2026-10-23"]["entries"][0]["name"], "ورد")

        self.client.put("/api/private-worship/day/2026-10-24", json={
            "date": "2026-10-24", "session": {}, "entries": [], "archivedAt": None,
        })
        restored = self.client.post("/api/import", json={"data": payload})
        self.assertEqual(restored.status_code, 200)
        self.assertEqual(self.client.get("/api/private-worship/archives").json[0]["date"], "2026-10-23")

        zipped_backup = self.client.get("/api/export.zip").data
        with zipfile.ZipFile(io.BytesIO(zipped_backup)) as archive:
            exported = archive.read("backup.json")
        self.assertEqual(json.loads(exported)["private-worship/days"], payload["private-worship/days"])
        self.client.put("/api/private-worship/day/2026-10-24", json={
            "date": "2026-10-24", "session": {}, "entries": [], "archivedAt": None,
        })
        zip_restore = self.client.post("/api/import.zip", data=zipped_backup, content_type="application/zip")
        self.assertEqual(zip_restore.status_code, 200)
        self.assertEqual([record["date"] for record in self.client.get("/api/private-worship/archives").json], ["2026-10-23"])
        self.assertEqual(self.client.delete("/api/data").status_code, 200)
        self.assertEqual(self.client.get("/api/private-worship/stats").json["days"], 0)
        self.assertFalse(private_directory.exists())

    def test_private_day_is_archived_and_timer_stops_at_midnight(self):
        day_date = datetime(2026, 10, 23).date()
        day_start = datetime.combine(day_date, datetime.min.time()).astimezone(timezone.utc)
        day_end = datetime.combine(day_date + server.timedelta(days=1), datetime.min.time()).astimezone(timezone.utc)
        timer_start = day_end - server.timedelta(hours=1)
        day_record = {
            "date": "2026-10-23",
            "session": {"startAt": day_start.isoformat(), "endAt": day_end.isoformat(), "dayBased": True},
            "entries": [{"id": "timer-1", "name": "ورد", "elapsedSeconds": 90, "repetitions": 3, "startedAt": timer_start.isoformat()}],
            "archivedAt": None,
        }
        self.assertEqual(self.client.put("/api/private-worship/day/2026-10-23", json=day_record).status_code, 200)
        archived = server.process_private_worship_archives(day_end + server.timedelta(minutes=1))
        self.assertEqual(archived, 1)
        saved = self.client.get("/api/private-worship/day/2026-10-23").json
        self.assertEqual(saved["archivedAt"], day_end.isoformat())
        self.assertEqual(saved["entries"][0]["elapsedSeconds"], 3690)
        self.assertNotIn("startedAt", saved["entries"][0])

    def test_legacy_prayer_window_is_migrated_without_early_archive(self):
        day_date = datetime(2026, 10, 23).date()
        day_start = datetime.combine(day_date, datetime.min.time()).astimezone(timezone.utc)
        day_end = datetime.combine(day_date + server.timedelta(days=1), datetime.min.time()).astimezone(timezone.utc)
        old_fajr = day_end + server.timedelta(hours=5)
        record = {
            "date": "2026-10-23",
            "session": {"startAt": "2026-10-23T20:00:00+03:00", "endAt": old_fajr.isoformat()},
            "entries": [{"id": "keep", "name": "عمل محفوظ", "elapsedSeconds": 60, "repetitions": 2, "startedAt": (day_end - server.timedelta(hours=1)).isoformat()}],
            "archivedAt": None,
        }
        self.assertEqual(self.client.put("/api/private-worship/day/2026-10-23", json=record).status_code, 200)
        self.assertEqual(server.process_private_worship_archives(day_end + server.timedelta(minutes=1)), 0)
        legacy = self.client.get("/api/private-worship/day/2026-10-23").json
        self.assertEqual(legacy["session"]["endAt"], old_fajr.isoformat())
        self.assertEqual(legacy["entries"][0]["name"], "عمل محفوظ")
        legacy["session"] = {
            "startAt": day_start.isoformat(),
            "endAt": day_end.isoformat(),
            "dayBased": True,
            "timezoneOffsetMinutes": -int(day_start.astimezone().utcoffset().total_seconds() / 60),
        }
        self.assertEqual(self.client.put("/api/private-worship/day/2026-10-23", json=legacy).status_code, 200)
        self.assertEqual(server.process_private_worship_archives(day_end - server.timedelta(minutes=1)), 0)
        self.assertEqual(server.process_private_worship_archives(day_end + server.timedelta(minutes=1)), 1)


if __name__ == "__main__":
    unittest.main()