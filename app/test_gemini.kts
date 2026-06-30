import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

fun main() {
    val apiKey = "AIzaSyBpmdTGxe4O7sQ-yQlnMzrTgqTmaEgClZs"
    val prompt = "Hello"
    val textToProcess = "World"
    
    val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}"
    val textContent = "${prompt}:\n\n${textToProcess}"
    val jsonPayload = JSONObject().apply {
        put("contents", JSONArray().apply {
            put(JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", textContent)
                    })
                })
            })
        })
    }.toString()
    
    val mediaType = "application/json; charset=utf-8".toMediaTypeOrNull()
    val body = jsonPayload.toRequestBody(mediaType)
    
    val request = Request.Builder()
        .url(endpoint)
        .post(body)
        .build()
    
    val client = OkHttpClient()
    try {
        val response = client.newCall(request).execute()
        println("Response Code: ${response.code}")
        println("Response Body: ${response.body?.string()}")
    } catch (e: Exception) {
        println("Exception: ${e.message}")
    }
}
