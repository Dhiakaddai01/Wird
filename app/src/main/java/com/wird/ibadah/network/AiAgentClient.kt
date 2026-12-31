package com.wird.ibadah.network

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.model.AiActivityStep
import com.wird.ibadah.model.AiAgent
import com.wird.ibadah.model.AiAttachment
import com.wird.ibadah.model.AiMessage
import com.wird.ibadah.model.AiModelInfo
import com.wird.ibadah.model.AiPendingAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AiAgentReply(
    val text: String,
    val agentName: String,
    val activity: List<AiActivityStep>,
    val pendingActions: List<AiPendingAction>
)

class AiAgentClient(
    private val context: Context,
    private val repository: WirdRepository,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(65, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val mediaTypeJson = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchModels(provider: String, apiKey: String): Result<List<AiModelInfo>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("أدخل المفتاح أولًا."))
        try {
            if (provider == "openrouter") {
                val req = Request.Builder()
                    .url("https://openrouter.ai/api/v1/models")
                    .header("Authorization", "Bearer $apiKey")
                    .header("X-Title", "Wird")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "OpenRouter HTTP ${resp.code}"))
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val data = obj["data"]?.jsonArray ?: JsonArray(emptyList())
                    val models = data.mapNotNull { elem ->
                        val item = elem.jsonObject
                        val id = item["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        val supported = item["supported_parameters"]?.jsonArray?.map { it.jsonPrimitive.content }
                        if (supported != null && "tools" !in supported) return@mapNotNull null
                        val name = item["name"]?.jsonPrimitive?.content ?: id
                        AiModelInfo(id = id, displayName = name.take(120))
                    }.sortedBy { it.id.lowercase() }
                    Result.success(models)
                }
            } else {
                val req = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=200")
                    .header("x-goog-api-key", apiKey)
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Gemini HTTP ${resp.code}"))
                    val obj = json.parseToJsonElement(raw).jsonObject
                    val arr = obj["models"]?.jsonArray ?: JsonArray(emptyList())
                    val excluded = listOf("image", "nano banana", "tts", "transcribe", "robotics", "computer use")
                    val models = arr.mapNotNull { elem ->
                        val item = elem.jsonObject
                        val name = item["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        val methods = item["supportedGenerationMethods"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty()
                        if (!name.startsWith("models/gemini-") || "generateContent" !in methods) return@mapNotNull null
                        val modelId = name.removePrefix("models/")
                        val display = (item["displayName"]?.jsonPrimitive?.content ?: modelId).take(100)
                        val combined = "$modelId $display".lowercase()
                        if (excluded.any { it in combined }) return@mapNotNull null
                        AiModelInfo(id = modelId, displayName = display)
                    }.sortedWith(compareBy<AiModelInfo> { !it.id.startsWith("gemini-2.5") && !it.id.startsWith("gemini-3") }.thenBy { it.id })
                    Result.success(models)
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "تعذر تحميل قائمة النماذج."))
        }
    }

    suspend fun testModel(provider: String, apiKey: String, model: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("أدخل المفتاح أولًا."))
        try {
            if (provider == "openrouter") {
                val payload = buildJsonObject {
                    put("model", JsonPrimitive(model))
                    put("messages", buildJsonArray {
                        add(buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put("content", JsonPrimitive("أجب بكلمة واحدة: جاهز"))
                        })
                    })
                    put("max_tokens", JsonPrimitive(16))
                }
                val req = Request.Builder()
                    .url("https://openrouter.ai/api/v1/chat/completions")
                    .header("Authorization", "Bearer $apiKey")
                    .header("X-Title", "Wird")
                    .post(payload.toString().toRequestBody(mediaTypeJson))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "OpenRouter HTTP ${resp.code}"))
                    Result.success(model)
                }
            } else {
                val encodedModel = URLEncoder.encode(model, "UTF-8")
                val payload = buildJsonObject {
                    put("contents", buildJsonArray {
                        add(buildJsonObject {
                            put("role", JsonPrimitive("user"))
                            put("parts", buildJsonArray {
                                add(buildJsonObject { put("text", JsonPrimitive("أجب بكلمة واحدة: جاهز")) })
                            })
                        })
                    })
                    put("generationConfig", buildJsonObject { put("maxOutputTokens", JsonPrimitive(16)) })
                }
                val req = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent")
                    .header("x-goog-api-key", apiKey)
                    .post(payload.toString().toRequestBody(mediaTypeJson))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Gemini HTTP ${resp.code}"))
                    Result.success(model)
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "تعذر اختبار النموذج."))
        }
    }

    suspend fun runAgentChat(
        agent: AiAgent,
        history: List<AiMessage>,
        attachmentUris: List<Pair<Uri, AiAttachment>>
    ): Result<AiAgentReply> = withContext(Dispatchers.IO) {
        val provider = agent.provider.ifBlank { "google" }
        val apiKey = repository.readAiKey(provider)
        if (apiKey.isBlank()) {
            val label = if (provider == "openrouter") "OpenRouter" else "Google"
            return@withContext Result.failure(IllegalStateException("أضف مفتاح $label من الإعدادات قبل إرسال الرسائل."))
        }
        try {
            val reply = if (provider == "openrouter") {
                runOpenRouterLoop(apiKey, agent, history, attachmentUris)
            } else {
                runGeminiLoop(apiKey, agent, history, attachmentUris)
            }
            repository.appendAiActivity("assistant_chat", "ai/chats", agent.name, source = "assistant")
            Result.success(reply)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "تعذر إكمال طلب المساعد."))
        }
    }

    private fun buildSystemInstruction(agent: AiAgent): String {
        val roleDesc = when (agent.role) {
            "data" -> "محرر بيانات التطبيق، احرص على تنفيذ الطلب المحدد دون تغيير غيره."
            "data_plus" -> "محرر متقدم، راجع العلاقات بين الأقسام قبل اقتراح تعديل واسع."
            "product" -> "وكيل اقتراح تطوير، حلل بنية التطبيق وقدّم تحسينات قابلة للتطبيق مع أثرها."
            "audit" -> "وكيل فحص، اذكر العيوب القابلة للتحقق مرتبة حسب الأثر."
            "repair" -> "وكيل إصلاح تدريجي، افحص ثم جهز تغييرات صغيرة لمراجعة المستخدم."
            else -> "وكيل مساعد مخصص."
        }
        return "أنت وكيل وِرد باسم ${agent.name}. تخصصك: $roleDesc هدفك: ${agent.goal} أجب بالعربية وباختصار مفيد. " +
            "استخدم الأدوات فقط ضمن صلاحيات القراءة والكتابة المحددة لك. عند طلب تغيير بيانات، استخدم propose_resource_update بقيمة JSON كاملة؛ التغيير لا ينفذ إلا بعد موافقة المستخدم. " +
            "لا تطلب أو تكشف مفتاح API."
    }

    private fun executeTool(
        name: String,
        args: JsonObject,
        agent: AiAgent,
        pendingActions: MutableList<AiPendingAction>,
        activity: MutableList<AiActivityStep>,
        proposedResources: MutableSet<String>
    ): JsonObject {
        val readable = agent.readResources.ifEmpty { WirdRepository.allAgentResources }
        val writable = agent.writeResources
        return when (name) {
            "read_app_resource" -> {
                val res = args["resource"]?.jsonPrimitive?.content.orEmpty()
                if (res !in readable) return buildJsonObject { put("error", JsonPrimitive("هذا القسم غير متاح للقراءة عبر الأداة.")) }
                val raw = repository.readResourceAsJsonString(res)
                activity.add(AiActivityStep("read", res, "قراءة بيانات القسم"))
                buildJsonObject {
                    put("resource", JsonPrimitive(res))
                    put("data", JsonPrimitive(raw.take(18000)))
                    put("truncated", JsonPrimitive(raw.length > 18000))
                }
            }
            "search_app_data" -> {
                val query = args["query"]?.jsonPrimitive?.content?.trim()?.lowercase().orEmpty()
                if (query.length < 2) return buildJsonObject { put("error", JsonPrimitive("اكتب كلمتين على الأقل للبحث.")) }
                val matches = mutableListOf<JsonObject>()
                for (res in readable) {
                    val serialized = repository.readResourceAsJsonString(res)
                    val pos = serialized.lowercase().indexOf(query)
                    if (pos >= 0) {
                        val excerpt = serialized.substring((pos - 160).coerceAtLeast(0), (pos + query.length + 320).coerceAtMost(serialized.length))
                        matches.add(buildJsonObject {
                            put("resource", JsonPrimitive(res))
                            put("excerpt", JsonPrimitive(excerpt))
                        })
                    }
                    if (matches.size >= 15) break
                }
                activity.add(AiActivityStep("search", "", "البحث في الأقسام المسموح بها · ${matches.size} نتيجة"))
                buildJsonObject {
                    put("count", JsonPrimitive(matches.size))
                    put("matches", JsonArray(matches))
                }
            }
            "propose_resource_update" -> {
                val res = args["resource"]?.jsonPrimitive?.content.orEmpty()
                if (res !in writable) return buildJsonObject { put("error", JsonPrimitive("هذا القسم غير متاح للتعديل عبر الأداة.")) }
                if (res in proposedResources) return buildJsonObject { put("error", JsonPrimitive("يوجد اقتراح سابق لهذا القسم في الطلب نفسه.")) }
                val valJson = args["value_json"]?.jsonPrimitive?.content.orEmpty()
                val parsed = runCatching { json.parseToJsonElement(valJson) }.getOrNull()
                    ?: return buildJsonObject { put("error", JsonPrimitive("القيمة المقترحة ليست JSON صالحًا.")) }
                val previousRaw = repository.readResourceAsJsonString(res)
                proposedResources.add(res)
                val actionId = UUID.randomUUID().toString().replace("-", "")
                val reason = args["reason"]?.jsonPrimitive?.content?.take(300) ?: "تعديل بيانات التطبيق"
                val prettyNew = json.encodeToString(JsonElement.serializer(), parsed)
                pendingActions.add(
                    AiPendingAction(
                        id = actionId,
                        resource = res,
                        description = reason,
                        preview = prettyNew.take(2400),
                        previousPreview = previousRaw.take(2400),
                        proposedJson = valJson,
                        status = "pending"
                    )
                )
                activity.add(AiActivityStep("proposal", res, "إعداد تغيير ينتظر موافقتك"))
                buildJsonObject {
                    put("status", JsonPrimitive("awaiting_user_confirmation"))
                    put("action_id", JsonPrimitive(actionId))
                    put("resource", JsonPrimitive(res))
                    put("description", JsonPrimitive(reason))
                }
            }
            else -> buildJsonObject { put("error", JsonPrimitive("الأداة المطلوبة غير معروفة.")) }
        }
    }

    private fun geminiToolDeclarations(agent: AiAgent): JsonArray {
        val readable = agent.readResources.ifEmpty { WirdRepository.allAgentResources }
        val writable = agent.writeResources
        return buildJsonArray {
            add(buildJsonObject {
                put("functionDeclarations", buildJsonArray {
                    add(buildJsonObject {
                        put("name", JsonPrimitive("read_app_resource"))
                        put("description", JsonPrimitive("اقرأ محتوى قسم مسجل في تطبيق وِرد."))
                        put("parameters", buildJsonObject {
                            put("type", JsonPrimitive("OBJECT"))
                            put("properties", buildJsonObject {
                                put("resource", buildJsonObject {
                                    put("type", JsonPrimitive("STRING"))
                                    put("enum", JsonArray(readable.map { JsonPrimitive(it) }))
                                })
                            })
                            put("required", JsonArray(listOf(JsonPrimitive("resource"))))
                        })
                    })
                    add(buildJsonObject {
                        put("name", JsonPrimitive("search_app_data"))
                        put("description", JsonPrimitive("ابحث عن نص داخل بيانات أقسام وِرد."))
                        put("parameters", buildJsonObject {
                            put("type", JsonPrimitive("OBJECT"))
                            put("properties", buildJsonObject {
                                put("query", buildJsonObject { put("type", JsonPrimitive("STRING")) })
                            })
                            put("required", JsonArray(listOf(JsonPrimitive("query"))))
                        })
                    })
                    if (writable.isNotEmpty()) {
                        add(buildJsonObject {
                            put("name", JsonPrimitive("propose_resource_update"))
                            put("description", JsonPrimitive("اقترح استبدال بيانات قسم كامل. لا يُحفظ التغيير حتى يوافق المستخدم صراحةً."))
                            put("parameters", buildJsonObject {
                                put("type", JsonPrimitive("OBJECT"))
                                put("properties", buildJsonObject {
                                    put("resource", buildJsonObject {
                                        put("type", JsonPrimitive("STRING"))
                                        put("enum", JsonArray(writable.map { JsonPrimitive(it) }))
                                    })
                                    put("value_json", buildJsonObject {
                                        put("type", JsonPrimitive("STRING"))
                                        put("description", JsonPrimitive("القيمة الجديدة كاملة بصيغة JSON"))
                                    })
                                    put("reason", buildJsonObject { put("type", JsonPrimitive("STRING")) })
                                })
                                put("required", JsonArray(listOf(JsonPrimitive("resource"), JsonPrimitive("value_json"), JsonPrimitive("reason"))))
                            })
                        })
                    }
                })
            })
        }
    }

    private fun runGeminiLoop(
        apiKey: String,
        agent: AiAgent,
        history: List<AiMessage>,
        attachmentUris: List<Pair<Uri, AiAttachment>>
    ): AiAgentReply {
        val contents = history.takeLast(24).mapNotNull { msg ->
            if (msg.text.isBlank()) null
            else buildJsonObject {
                put("role", JsonPrimitive(if (msg.role == "assistant") "model" else "user"))
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", JsonPrimitive(msg.text.take(8000))) })
                })
            }
        }.toMutableList()
        if (contents.isEmpty()) throw IllegalStateException("أرسل رسالة قبل طلب المساعدة.")

        if (attachmentUris.isNotEmpty()) {
            val last = contents.last()
            val newParts = last["parts"]?.jsonArray?.toMutableList() ?: mutableListOf()
            for ((uri, meta) in attachmentUris) {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: continue
                if (bytes.size <= 15 * 1024 * 1024) {
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    newParts.add(buildJsonObject {
                        put("inline_data", buildJsonObject {
                            put("mime_type", JsonPrimitive(meta.type))
                            put("data", JsonPrimitive(b64))
                        })
                    })
                }
            }
            contents[contents.lastIndex] = buildJsonObject {
                put("role", JsonPrimitive("user"))
                put("parts", JsonArray(newParts))
            }
        }

        val pendingActions = mutableListOf<AiPendingAction>()
        val activity = mutableListOf<AiActivityStep>()
        val proposedResources = mutableSetOf<String>()
        val tools = geminiToolDeclarations(agent)
        val encodedModel = URLEncoder.encode(agent.model.ifBlank { WirdRepository.DEFAULT_GEMINI_MODEL }, "UTF-8")

        repeat(5) {
            val payload = buildJsonObject {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray { add(buildJsonObject { put("text", JsonPrimitive(buildSystemInstruction(agent))) }) })
                })
                put("contents", JsonArray(contents))
                put("tools", tools)
                put("generationConfig", buildJsonObject {
                    put("temperature", JsonPrimitive(agent.temperature))
                    put("maxOutputTokens", JsonPrimitive(agent.maxOutputTokens))
                })
            }
            val req = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent")
                .header("x-goog-api-key", apiKey)
                .post(payload.toString().toRequestBody(mediaTypeJson))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "Gemini HTTP ${resp.code}"))
                val root = json.parseToJsonElement(raw).jsonObject
                val candidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?: throw IllegalStateException("لم يُرجع Gemini إجابة.")
                val candContent = candidate["content"]?.jsonObject ?: throw IllegalStateException("رد Gemini فارغ.")
                val parts = candContent["parts"]?.jsonArray ?: JsonArray(emptyList())
                val calls = parts.mapNotNull { it.jsonObject["functionCall"]?.jsonObject }
                if (calls.isEmpty()) {
                    val text = parts.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.content }.joinToString("\n")
                    if (text.isBlank()) throw IllegalStateException("وصل رد فارغ من Gemini.")
                    activity.add(AiActivityStep("complete", "", "اكتملت الإجابة"))
                    return AiAgentReply(text, agent.name, activity, pendingActions)
                }
                contents.add(candContent)
                val responseParts = calls.map { call ->
                    val fnName = call["name"]?.jsonPrimitive?.content.orEmpty()
                    val fnArgs = call["args"]?.jsonObject ?: JsonObject(emptyMap())
                    val result = if (pendingActions.size >= 10) {
                        buildJsonObject { put("error", JsonPrimitive("وصل الطلب إلى حد 10 تغييرات مقترحة.")) }
                    } else {
                        executeTool(fnName, fnArgs, agent, pendingActions, activity, proposedResources)
                    }
                    buildJsonObject {
                        put("functionResponse", buildJsonObject {
                            put("name", JsonPrimitive(fnName))
                            put("response", result)
                        })
                    }
                }
                contents.add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("parts", JsonArray(responseParts))
                })
            }
        }
        throw IllegalStateException("تجاوز الوكيل حد خطوات الأدوات؛ أعد صياغة الطلب بشكل أقصر.")
    }

    private fun runOpenRouterLoop(
        apiKey: String,
        agent: AiAgent,
        history: List<AiMessage>,
        attachmentUris: List<Pair<Uri, AiAttachment>>
    ): AiAgentReply {
        val messages = mutableListOf<JsonElement>()
        messages.add(buildJsonObject {
            put("role", JsonPrimitive("system"))
            put("content", JsonPrimitive(buildSystemInstruction(agent)))
        })
        val recent = history.takeLast(24).filter { it.text.isNotBlank() }
        if (recent.isEmpty()) throw IllegalStateException("أرسل رسالة قبل طلب المساعدة.")
        recent.forEachIndexed { idx, msg ->
            if (idx == recent.lastIndex && msg.role == "user" && attachmentUris.any { it.second.type.startsWith("image/") }) {
                val contentParts = mutableListOf<JsonElement>(
                    buildJsonObject {
                        put("type", JsonPrimitive("text"))
                        put("text", JsonPrimitive(msg.text.take(8000)))
                    }
                )
                for ((uri, meta) in attachmentUris) {
                    if (!meta.type.startsWith("image/")) continue
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: continue
                    if (bytes.size <= 10 * 1024 * 1024) {
                        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        contentParts.add(buildJsonObject {
                            put("type", JsonPrimitive("image_url"))
                            put("image_url", buildJsonObject {
                                put("url", JsonPrimitive("data:${meta.type};base64,$b64"))
                            })
                        })
                    }
                }
                messages.add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", JsonArray(contentParts))
                })
            } else {
                messages.add(buildJsonObject {
                    put("role", JsonPrimitive(msg.role))
                    put("content", JsonPrimitive(msg.text.take(8000)))
                })
            }
        }

        val readable = agent.readResources.ifEmpty { WirdRepository.allAgentResources }
        val writable = agent.writeResources
        val tools = buildJsonArray {
            add(buildJsonObject {
                put("type", JsonPrimitive("function"))
                put("function", buildJsonObject {
                    put("name", JsonPrimitive("read_app_resource"))
                    put("description", JsonPrimitive("اقرأ محتوى قسم مسجل في تطبيق وِرد."))
                    put("parameters", buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", buildJsonObject {
                            put("resource", buildJsonObject {
                                put("type", JsonPrimitive("string"))
                                put("enum", JsonArray(readable.map { JsonPrimitive(it) }))
                            })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("resource"))))
                    })
                })
            })
            add(buildJsonObject {
                put("type", JsonPrimitive("function"))
                put("function", buildJsonObject {
                    put("name", JsonPrimitive("search_app_data"))
                    put("description", JsonPrimitive("ابحث عن نص داخل بيانات أقسام وِرد."))
                    put("parameters", buildJsonObject {
                        put("type", JsonPrimitive("object"))
                        put("properties", buildJsonObject {
                            put("query", buildJsonObject { put("type", JsonPrimitive("string")) })
                        })
                        put("required", JsonArray(listOf(JsonPrimitive("query"))))
                    })
                })
            })
            if (writable.isNotEmpty()) {
                add(buildJsonObject {
                    put("type", JsonPrimitive("function"))
                    put("function", buildJsonObject {
                        put("name", JsonPrimitive("propose_resource_update"))
                        put("description", JsonPrimitive("اقترح استبدال بيانات قسم كامل بصيغة JSON."))
                        put("parameters", buildJsonObject {
                            put("type", JsonPrimitive("object"))
                            put("properties", buildJsonObject {
                                put("resource", buildJsonObject {
                                    put("type", JsonPrimitive("string"))
                                    put("enum", JsonArray(writable.map { JsonPrimitive(it) }))
                                })
                                put("value_json", buildJsonObject { put("type", JsonPrimitive("string")) })
                                put("reason", buildJsonObject { put("type", JsonPrimitive("string")) })
                            })
                            put("required", JsonArray(listOf(JsonPrimitive("resource"), JsonPrimitive("value_json"), JsonPrimitive("reason"))))
                        })
                    })
                })
            }
        }

        val pendingActions = mutableListOf<AiPendingAction>()
        val activity = mutableListOf<AiActivityStep>()
        val proposedResources = mutableSetOf<String>()

        repeat(5) {
            val payload = buildJsonObject {
                put("model", JsonPrimitive(agent.model))
                put("messages", JsonArray(messages))
                put("tools", tools)
                put("tool_choice", JsonPrimitive("auto"))
                put("temperature", JsonPrimitive(agent.temperature))
                put("max_tokens", JsonPrimitive(agent.maxOutputTokens))
            }
            val req = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("X-Title", "Wird")
                .post(payload.toString().toRequestBody(mediaTypeJson))
                .build()
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException(extractError(raw, "OpenRouter HTTP ${resp.code}"))
                val root = json.parseToJsonElement(raw).jsonObject
                val msg = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject
                    ?: throw IllegalStateException("لم يُرجع OpenRouter إجابة.")
                val calls = msg["tool_calls"]?.jsonArray ?: JsonArray(emptyList())
                if (calls.isEmpty()) {
                    val content = msg["content"]?.jsonPrimitive?.content.orEmpty()
                    if (content.isBlank()) throw IllegalStateException("وصل رد فارغ من OpenRouter.")
                    activity.add(AiActivityStep("complete", "", "اكتملت الإجابة"))
                    return AiAgentReply(content, agent.name, activity, pendingActions)
                }
                messages.add(msg)
                for (callEl in calls) {
                    val call = callEl.jsonObject
                    val fn = call["function"]?.jsonObject ?: continue
                    val fnName = fn["name"]?.jsonPrimitive?.content.orEmpty()
                    val argStr = fn["arguments"]?.jsonPrimitive?.content ?: "{}"
                    val fnArgs = runCatching { json.parseToJsonElement(argStr).jsonObject }.getOrDefault(JsonObject(emptyMap()))
                    val result = if (pendingActions.size >= 10) {
                        buildJsonObject { put("error", JsonPrimitive("وصل الطلب إلى حد 10 تغييرات مقترحة.")) }
                    } else {
                        executeTool(fnName, fnArgs, agent, pendingActions, activity, proposedResources)
                    }
                    messages.add(buildJsonObject {
                        put("role", JsonPrimitive("tool"))
                        put("tool_call_id", JsonPrimitive(call["id"]?.jsonPrimitive?.content.orEmpty()))
                        put("content", JsonPrimitive(result.toString()))
                    })
                }
            }
        }
        throw IllegalStateException("تجاوز الوكيل حد خطوات الأدوات؛ أعد صياغة الطلب بشكل أقصر.")
    }

    private fun extractError(raw: String, fallback: String): String {
        return runCatching {
            json.parseToJsonElement(raw).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
    }
}
