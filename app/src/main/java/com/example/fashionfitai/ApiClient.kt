package com.example.fashionfitai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ChatTurn(val role: String, val text: String)          // role: "user" or "assistant"
data class ChatRequest(val message: String, val history: List<ChatTurn>)
data class ChatResponse(val reply: String)

private interface FashionApi {
    @Multipart
    @POST("tryon")
    suspend fun tryOn(
        @Part person: MultipartBody.Part,
        @Part garment: MultipartBody.Part,
        @Part("description") description: RequestBody
    ): ResponseBody

    @POST("chat")
    suspend fun chat(@Body request: ChatRequest): ChatResponse
}

object ApiClient {
    // Backend URL (must end with "/"):
    //  - Android emulator:                 http://10.0.2.2:8000/
    //  - Real phone via USB (adb reverse): http://localhost:8000/
    //  - Real phone on same WiFi:          http://<PC-IP>:8000/
    private const val BASE_URL = "http://192.168.1.5:8000/"

    // Simple shared secret so strangers can't use your backend. Must match APP_KEY on the server.
    private const val APP_KEY = "change-me"

    private val http = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("X-App-Key", APP_KEY).build())
        }
        .connectTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)   // try-on is slow
        .build()

    private val api: FashionApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(FashionApi::class.java)

    /** Returns the generated try-on image (PNG bytes). */
    suspend fun tryOn(personPath: String, garmentPath: String, description: String): ByteArray =
        withContext(Dispatchers.IO) {
            val response = api.tryOn(
                imagePart("person", personPath),
                imagePart("garment", garmentPath),
                description.toRequestBody("text/plain".toMediaType())
            )
            response.use { it.bytes() }
        }

    suspend fun chat(history: List<ChatTurn>, message: String): String =
        withContext(Dispatchers.IO) { api.chat(ChatRequest(message, history)).reply }

    // Shrinks the image to max 1024px before upload: faster upload, less load on the server.
    private fun imagePart(name: String, path: String): MultipartBody.Part {
        val bmp = BitmapFactory.decodeFile(path) ?: throw IOException("Cannot read image: $name")
        val scale = 1024f / maxOf(bmp.width, bmp.height)
        val sized = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else bmp
        val out = ByteArrayOutputStream()
        sized.compress(Bitmap.CompressFormat.JPEG, 90, out)
        val body = out.toByteArray().toRequestBody("image/jpeg".toMediaType())
        return MultipartBody.Part.createFormData(name, "$name.jpg", body)
    }
}