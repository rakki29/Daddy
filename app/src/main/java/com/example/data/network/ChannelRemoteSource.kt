package com.example.data.network

import com.example.data.local.ChannelEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed interface FetchResult {
    data class Success(val channels: List<ChannelEntity>) : FetchResult
    data class Failure(val reason: String) : FetchResult
}

class ChannelRemoteSource(
    private val client: OkHttpClient = defaultClient(),
) {
    suspend fun fetchChannels(portalUrl: String): FetchResult = withContext(Dispatchers.IO) {
        if (!PopupGuard.isAllowedScheme(portalUrl)) {
            return@withContext FetchResult.Failure("رابط المصدر غير صالح. يجب أن يبدأ بـ https:// أو http://")
        }

        val origin = PopupGuard.extractHost(portalUrl)?.let { "https://$it" } ?: portalUrl
        val request = Request.Builder()
            .url(portalUrl)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            )
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9,ar;q=0.8")
            .header("Referer", "$origin/")
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.code == 403 || response.code == 503 ||
                    body.contains("cf-browser-verification", ignoreCase = true) ||
                    body.contains("challenge-platform", ignoreCase = true) ||
                    body.contains("Just a moment...", ignoreCase = true)
                ) {
                    return@withContext FetchResult.Failure(
                        "الموقع فعّل صفحة التحقق الأمني (Cloudflare). افتح تبويب «الموقع» وتجاوز التحقق ثم اضغط «استخراج القنوات»."
                    )
                }

                if (!response.isSuccessful) {
                    return@withContext FetchResult.Failure(
                        "تعذّر الاتصال بالموقع (رمز الاستجابة: ${response.code})."
                    )
                }

                val parsed = ChannelHtmlParser.parseFromHtml(body, portalUrl)
                if (parsed.isEmpty()) {
                    return@withContext FetchResult.Failure(
                        "لم يتم العثور على قنوات في HTML المباشر. قد يتم تحميل القائمة عبر JavaScript — افتح تبويب «الموقع» واضغط «استخراج القنوات»."
                    )
                }

                FetchResult.Success(parsed)
            }
        } catch (_: UnknownHostException) {
            FetchResult.Failure("لا يمكن الوصول إلى نطاق الموقع. تحقق من الاتصال بالإنترنت أو حدّث رابط المصدر من الإعدادات.")
        } catch (_: SocketTimeoutException) {
            FetchResult.Failure("انتهت مهلة الاتصال بالموقع. يرجى المحاولة مرة أخرى.")
        } catch (e: IOException) {
            FetchResult.Failure("خطأ في الشبكة: ${e.localizedMessage ?: "تعذّر جلب الصفحة"}")
        } catch (e: IllegalArgumentException) {
            FetchResult.Failure("صيغة رابط الموقع غير صحيحة: ${e.localizedMessage ?: ""}")
        }
    }

    companion object {
        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }
}
