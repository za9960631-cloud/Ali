package com.example.data.github

import android.content.Context
import android.net.Uri
import com.example.data.model.GithubApkAsset
import com.example.data.model.GithubApkReleaseInfo
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GithubReleaseDto(
    @Json(name = "tag_name") val tagName: String?,
    @Json(name = "name") val name: String?,
    @Json(name = "published_at") val publishedAt: String?,
    @Json(name = "html_url") val htmlUrl: String?,
    @Json(name = "body") val body: String?,
    @Json(name = "assets") val assets: List<GithubAssetDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GithubAssetDto(
    @Json(name = "name") val name: String?,
    @Json(name = "size") val size: Long?,
    @Json(name = "download_count") val downloadCount: Int?,
    @Json(name = "browser_download_url") val browserDownloadUrl: String?,
    @Json(name = "digest") val digest: String?
)

interface GitHubApi {
    @Headers("Accept: application/vnd.github+json")
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): GithubReleaseDto

    @Headers("Accept: application/vnd.github+json")
    @GET("repos/{owner}/{repo}/releases/tags/{tag}")
    suspend fun getReleaseByTag(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("tag") tag: String
    ): GithubReleaseDto
}

data class DownloadedApkResult(
    val file: File,
    val sha256Hex: String,
    val checksumMatched: Boolean?
)

class GitHubReleaseService {

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "Rahbar-Android-Assistant/1.0")
                .build()
            chain.proceed(request)
        }
        .build()

    private val moshi: Moshi = Moshi.Builder().build()

    private val api: GitHubApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubApi::class.java)

    suspend fun fetchReleaseApks(
        owner: String,
        repo: String,
        tag: String? = null
    ): GithubApkReleaseInfo = withContext(Dispatchers.IO) {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim().removeSuffix(".git")
        require(REPO_SEGMENT_REGEX.matches(cleanOwner) && REPO_SEGMENT_REGEX.matches(cleanRepo)) {
            "ریپوزٹری کا نام درست نہیں ہے (مثال: TeamNewPipe/NewPipe)۔"
        }

        val dto = try {
            if (!tag.isNullOrBlank()) {
                api.getReleaseByTag(cleanOwner, cleanRepo, tag.trim())
            } else {
                api.getLatestRelease(cleanOwner, cleanRepo)
            }
        } catch (e: HttpException) {
            when (e.code()) {
                404 -> throw IllegalStateException("یہ GitHub ریپوزٹری یا ریلیز دستیاب نہیں ہے۔")
                403 -> throw IllegalStateException("GitHub API کی عارضی حد پوری ہو گئی ہے۔ تھوڑی دیر بعد کوشش کریں۔")
                else -> throw IllegalStateException("GitHub سرور سے رابطہ ناکام رہا (کوڈ ${e.code()})۔")
            }
        }

        val apkAssets = dto.assets.mapNotNull { asset ->
            val name = asset.name?.trim().orEmpty()
            val url = asset.browserDownloadUrl?.trim().orEmpty()
            if (!name.lowercase().endsWith(".apk") || !isTrustedGithubUrl(url)) {
                null
            } else {
                val normalizedDigest = asset.digest
                    ?.removePrefix("sha256:")
                    ?.trim()
                    ?.lowercase()
                    ?.takeIf { SHA256_REGEX.matches(it) }
                GithubApkAsset(
                    name = name,
                    sizeBytes = asset.size ?: 0L,
                    downloadUrl = url,
                    downloadCount = asset.downloadCount ?: 0,
                    digestSha256 = normalizedDigest
                )
            }
        }

        GithubApkReleaseInfo(
            owner = cleanOwner,
            repo = cleanRepo,
            tagName = dto.tagName.orEmpty().ifBlank { "latest" },
            releaseName = dto.name.orEmpty().ifBlank { dto.tagName.orEmpty().ifBlank { cleanRepo } },
            publishedAt = dto.publishedAt.orEmpty().take(10),
            releaseHtmlUrl = dto.htmlUrl?.takeIf { isTrustedGithubUrl(it) }
                ?: "https://github.com/$cleanOwner/$cleanRepo/releases",
            releaseNotes = dto.body.orEmpty().trim().take(600),
            apkAssets = apkAssets
        )
    }

    suspend fun downloadApkWithVerification(
        context: Context,
        owner: String,
        repo: String,
        assetName: String,
        downloadUrl: String,
        expectedSha256: String?,
        onProgress: (Int) -> Unit
    ): DownloadedApkResult = withContext(Dispatchers.IO) {
        require(isTrustedGithubUrl(downloadUrl)) {
            "سیکیورٹی انتباہ: ڈاؤن لوڈ لنک مستند GitHub ڈومین سے نہیں ہے۔"
        }

        val safeFileName = assetName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(80)
            .let { if (it.lowercase().endsWith(".apk")) it else "$it.apk" }

        val targetDir = File(context.cacheDir, "apks").apply { mkdirs() }
        val targetFile = File(targetDir, "${owner}_${repo}_$safeFileName")
        val tempFile = File(targetDir, "${targetFile.name}.part")

        val request = Request.Builder()
            .url(downloadUrl)
            .get()
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("APK ڈاؤن لوڈ ناکام رہا (HTTP ${response.code})۔")
            }
            val finalUrl = response.request.url.toString()
            if (!isTrustedGithubUrl(finalUrl)) {
                throw SecurityException("غیر مصدقہ ری ڈائریکٹ ماخذ روک دیا گیا۔")
            }

            val body = response.body ?: throw IllegalStateException("فائل کا مواد خالی موصول ہوا۔")
            val contentLength = body.contentLength()
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastReported = -1

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (contentLength > 0L) {
                            val pct = ((downloaded * 100L) / contentLength).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(100)

            val shaHex = digest.digest().joinToString("") { "%02x".format(it) }
            val normalizedExpected = expectedSha256
                ?.removePrefix("sha256:")
                ?.trim()
                ?.lowercase()
                ?.takeIf { SHA256_REGEX.matches(it) }

            val matched = normalizedExpected?.let { it == shaHex }
            if (matched == false) {
                targetFile.delete()
                throw SecurityException("سیکیورٹی انتباہ: ڈاؤن لوڈ شدہ فائل کا SHA-256 ہیش مطابقت نہیں رکھتا۔ فائل حذف کر دی گئی۔")
            }

            DownloadedApkResult(
                file = targetFile,
                sha256Hex = shaHex,
                checksumMatched = matched
            )
        }
    }

    fun parseRepoInput(raw: String): Pair<String, String>? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null

        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
            val host = uri.host?.lowercase().orEmpty()
            if (host != "github.com" && host != "www.github.com") return null
            val segments = uri.pathSegments
            if (segments.size < 2) return null
            val owner = segments[0]
            val repo = segments[1].removeSuffix(".git")
            return if (REPO_SEGMENT_REGEX.matches(owner) && REPO_SEGMENT_REGEX.matches(repo)) {
                owner to repo
            } else {
                null
            }
        }

        val parts = trimmed.split("/").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size != 2) return null
        val owner = parts[0]
        val repo = parts[1].removeSuffix(".git")
        return if (REPO_SEGMENT_REGEX.matches(owner) && REPO_SEGMENT_REGEX.matches(repo)) {
            owner to repo
        } else {
            null
        }
    }

    private fun isTrustedGithubUrl(rawUrl: String): Boolean {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase().orEmpty()
        return TRUSTED_GITHUB_HOSTS.any { allowed -> host == allowed || host.endsWith(".$allowed") }
    }

    companion object {
        private val REPO_SEGMENT_REGEX = Regex("^[A-Za-z0-9._-]{1,100}$")
        private val SHA256_REGEX = Regex("^[a-f0-9]{64}$")
        private val TRUSTED_GITHUB_HOSTS = setOf(
            "github.com",
            "api.github.com",
            "githubusercontent.com"
        )
    }
}
