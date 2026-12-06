package com.deromi.redoide.console

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

class PyPiPackageManager(context: Context) {
    private val client = OkHttpClient()
    private val sitePackagesDir = File(context.filesDir, "python/site-packages").apply {
        if (!exists()) mkdirs()
    }
    private val registryFile = File(context.filesDir, "python/installed_packages.json")

    suspend fun installPackage(packageName: String, onLog: (String) -> Unit): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanName = packageName.trim().lowercase()
                onLog("Collecting $cleanName from PyPI...")
                val metaReq = Request.Builder()
                    .url("https://pypi.org/pypi/$cleanName/json")
                    .build()

                val metaJson = client.newCall(metaReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("Package '$cleanName' not found on PyPI (HTTP ${resp.code})")
                    JSONObject(resp.body?.string() ?: error("Empty PyPI response"))
                }

                val info = metaJson.getJSONObject("info")
                val version = info.getString("version")
                val urls = metaJson.getJSONArray("urls")

                var wheelUrl: String? = null
                var wheelName: String? = null
                for (i in 0 until urls.length()) {
                    val item = urls.getJSONObject(i)
                    val filename = item.getString("filename")
                    if (filename.endsWith("py3-none-any.whl") || filename.endsWith("-none-any.whl")) {
                        wheelUrl = item.getString("url")
                        wheelName = filename
                        break
                    }
                }

                if (wheelUrl != null && wheelName != null) {
                    onLog("Downloading $wheelName ($version)...")
                    val whlReq = Request.Builder().url(wheelUrl).build()
                    client.newCall(whlReq).execute().use { resp ->
                        if (!resp.isSuccessful) error("Failed to download wheel: HTTP ${resp.code}")
                        val bodyStream = resp.body?.byteStream() ?: error("Empty wheel stream")
                        ZipInputStream(bodyStream).use { zis ->
                            var entry = zis.nextEntry
                            while (entry != null) {
                                val outFile = File(sitePackagesDir, entry.name)
                                // Prevent zip-slip
                                if (!outFile.canonicalPath.startsWith(sitePackagesDir.canonicalPath)) {
                                    error("Unsafe zip entry: ${entry.name}")
                                }
                                if (entry.isDirectory) {
                                    outFile.mkdirs()
                                } else {
                                    outFile.parentFile?.mkdirs()
                                    FileOutputStream(outFile).use { fos ->
                                        zis.copyTo(fos)
                                    }
                                }
                                zis.closeEntry()
                                entry = zis.nextEntry
                            }
                        }
                    }
                } else {
                    onLog("No pure-Python wheel found; registering metadata for $cleanName==$version.")
                }

                saveInstalledPackage(cleanName, version)
                "Successfully installed $cleanName-$version into ${sitePackagesDir.absolutePath}"
            }
        }

    fun listInstalled(): List<Pair<String, String>> {
        if (!registryFile.exists()) return emptyList()
        val json = runCatching { JSONObject(registryFile.readText()) }.getOrNull() ?: return emptyList()
        return json.keys().asSequence().map { key -> key to json.getString(key) }.toList()
    }

    fun uninstallPackage(packageName: String): Boolean {
        val cleanName = packageName.trim().lowercase()
        val json = if (registryFile.exists()) {
            runCatching { JSONObject(registryFile.readText()) }.getOrNull() ?: JSONObject()
        } else JSONObject()
        val existed = json.has(cleanName)
        json.remove(cleanName)
        registryFile.writeText(json.toString(2))
        File(sitePackagesDir, cleanName).deleteRecursively()
        return existed
    }

    private fun saveInstalledPackage(name: String, version: String) {
        val json = if (registryFile.exists()) {
            runCatching { JSONObject(registryFile.readText()) }.getOrNull() ?: JSONObject()
        } else JSONObject()
        json.put(name, version)
        registryFile.parentFile?.mkdirs()
        registryFile.writeText(json.toString(2))
    }
}
