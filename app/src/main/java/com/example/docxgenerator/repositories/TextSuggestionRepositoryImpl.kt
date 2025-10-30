package com.example.docxgenerator.repositories


import com.example.docxgenerator.models.GeminiContent
import com.example.docxgenerator.models.GeminiPart
import com.example.docxgenerator.models.GeminiRequest
import com.example.docxgenerator.models.GeminiResponse
import com.example.docxgenerator.utils.GEMINI_API_KEY
import com.example.docxgenerator.utils.GEMINI_API_URL
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.JsonConvertException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class TextSuggestionRepositoryImpl(
    private val httpClient: HttpClient,
    private val ioDispatcher: CoroutineDispatcher
) : TextSuggestionRepository {

    override suspend fun getTextSuggestions(userText: String): Result<List<String>> {
        return withContext(ioDispatcher) {
            try {
                val prompt = """
                                Based on the following text, provide 3 different suggestions to complete or continue it.
                                Return only the suggestions, one per line, without numbering or extra formatting.
                                
                                Text: "$userText"
                                
                                Suggestions:
                                    """.trimIndent()
                // Create the request body
                val request = GeminiRequest(
                    contents = listOf(
                        GeminiContent(
                            parts = listOf(
                                GeminiPart(
                                    text = prompt
                                )
                            )
                        )
                    )
                )

                val httpResponse = httpClient.post {
                    url("$GEMINI_API_URL?key=$GEMINI_API_KEY")
                    contentType(ContentType.Application.Json)
                    setBody(request)
                }

                // Check status code manually
                if (httpResponse.status.value !in 200..299) {
                    val errorMessage = when (httpResponse.status.value) {
                        400 -> "Bad request. Please check the input format."
                        401 -> "Unauthorized. Please verify your API key."
                        403 -> "Forbidden. Your API key may not have access to this service."
                        404 -> "API endpoint not found. Please check the URL."
                        429 -> "Rate limit exceeded. Please try again later."
                        in 500..599 -> "Server error (${httpResponse.status.value}). The Gemini API is experiencing issues."
                        else -> "Request failed with status ${httpResponse.status.value}"
                    }
                    return@withContext Result.failure(Exception(errorMessage))
                }

                val response: GeminiResponse = httpResponse.body()

                // Handle error response
                if (response.error != null) {
                    return@withContext Result.failure(
                        Exception("Gemini API Error: ${response.error.message}")
                    )
                }

                // Extract suggestions from response
                val suggestions = response.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull()
                    ?.text
                    ?.split("\n")
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                    ?: emptyList()

                if (suggestions.isEmpty()) {
                    return@withContext Result.failure(
                        Exception("No suggestions received from API")
                    )
                }

                Result.success(suggestions)

            } catch (e: UnknownHostException) {
                Result.failure(
                    Exception("No internet connection. Please check your network and try again.")
                )
            } catch (e: SocketTimeoutException) {
                Result.failure(
                    Exception("Request timed out. Please check your connection and try again.")
                )
            } catch (e: IOException) {
                Result.failure(
                    Exception("Network error occurred: ${e.localizedMessage ?: "Unknown network error"}")
                )
            } catch (e: SerializationException) {
                Result.failure(
                    Exception("Failed to parse API response. The response format may have changed.")
                )
            } catch (e: JsonConvertException) {
                Result.failure(
                    Exception("Failed to convert JSON response. Please try again.")
                )
            } catch (e: Exception) {
                Result.failure(
                    Exception("An unexpected error occurred: ${e.localizedMessage ?: "Unknown error"}")
                )
            }
        }
    }
}
