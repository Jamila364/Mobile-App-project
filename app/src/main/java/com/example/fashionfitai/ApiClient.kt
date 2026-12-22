
package com.example.fashionfitai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ChatTurn(
    val role: String,
    val text: String
)

data class WardrobeItemRequest(
    val name: String,
    val category: String,
    val color: String,
    val season: String
)

data class ChatRequest(
    val message: String,
    val history: List<ChatTurn>,
    val wardrobe: List<WardrobeItemRequest> = emptyList()
)

data class ChatResponse(
    val reply: String,
    val success: Boolean = true
)

private interface FashionApi {

    @Multipart
    @POST("tryon")
    suspend fun tryOn(
        @Part person: MultipartBody.Part,
        @Part garment: MultipartBody.Part,
        @Part("description") description: okhttp3.RequestBody
    ): ResponseBody

    @POST("chat")
    suspend fun chat(
        @Body request: ChatRequest
    ): ChatResponse
}

object ApiClient {

    // Android Emulator: use 10.0.2.2
    // Physical phone: replace with your computer's LAN IP.
    private const val BASE_URL = "http://192.168.1.6:8001/"

    // Must match APP_KEY in Python backend.
    private const val APP_KEY = "change-me"

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request()
                .newBuilder()
                .header("X-App-Key", APP_KEY)
                .build()

            chain.proceed(request)
        }
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .callTimeout(240, TimeUnit.SECONDS)
        .build()

    private val api = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(FashionApi::class.java)

    suspend fun tryOn(
        personPath: String,
        garmentPath: String,
        description: String
    ): ByteArray = withContext(Dispatchers.IO) {

        require(File(personPath).exists()) {
            "Person photo does not exist."
        }

        require(File(garmentPath).exists()) {
            "Garment photo does not exist."
        }

        val response = api.tryOn(
            imagePart("person", personPath),
            imagePart("garment", garmentPath),
            description.toRequestBody(
                "text/plain".toMediaType()
            )
        )

        response.use {
            val bytes = it.bytes()

            if (bytes.isEmpty()) {
                throw IOException(
                    "The AI backend returned an empty image."
                )
            }

            bytes
        }
    }

    suspend fun chat(
        history: List<ChatTurn>,
        message: String,
        wardrobe: List<WardrobeItemRequest> = emptyList()
    ): String = withContext(Dispatchers.IO) {

        require(message.isNotBlank()) {
            "Please enter a message."
        }

        val response = api.chat(
            ChatRequest(
                message = message,
                history = history,
                wardrobe = wardrobe
            )
        )

        if (!response.success) {
            throw IOException(response.reply)
        }

        response.reply
    }

    private fun imagePart(
        name: String,
        path: String
    ): MultipartBody.Part {

        val bitmap = BitmapFactory.decodeFile(path)
            ?: throw IOException("Cannot read image: $name")

        val scale = 1024f / maxOf(
            bitmap.width,
            bitmap.height
        )

        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }

        val output = ByteArrayOutputStream()

        resized.compress(
            Bitmap.CompressFormat.JPEG,
            90,
            output
        )

        if (resized !== bitmap) {
            resized.recycle()
        }

        bitmap.recycle()

        val body = output.toByteArray()
            .toRequestBody("image/jpeg".toMediaType())

        return MultipartBody.Part.createFormData(
            name,
            "$name.jpg",
            body
        )
    }
}
