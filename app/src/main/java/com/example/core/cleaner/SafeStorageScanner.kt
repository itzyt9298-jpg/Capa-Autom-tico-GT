package com.example.core.cleaner

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.core.model.CleanableFileItem
import com.example.core.model.StorageCategorySummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

data class CleanerScanResult(
    val files: List<CleanableFileItem>,
    val summaries: List<StorageCategorySummary>,
    val totalBytesFound: Long
)

class SafeStorageScanner(private val context: Context) {

    private val tempExtensions = setOf("tmp", "temp", "log", "bak", "cache", "chk")
    private val largeFileThresholdBytes = 10L * 1024L * 1024L

    suspend fun scanAppAndTempTargets(): CleanerScanResult = withContext(Dispatchers.IO) {
        val items = mutableListOf<CleanableFileItem>()

        // 1. App internal cache directory (safe, owned by app)
        collectDirectoryFiles(context.cacheDir, "App Cache", items)

        // 2. App external cache directory (safe, owned by app)
        context.externalCacheDir?.let { collectDirectoryFiles(it, "External Cache", items) }

        // 3. App external files temp/log files only
        context.getExternalFilesDir(null)?.let { dir ->
            collectTempFiles(dir, "Temporary Files", items, maxDepth = 3)
        }

        buildResult(items)
    }

    suspend fun scanSafTree(treeUri: Uri): CleanerScanResult = withContext(Dispatchers.IO) {
        val items = mutableListOf<CleanableFileItem>()
        val sizeGroups = mutableMapOf<Long, MutableList<CleanableFileItem>>()

        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val visited = ArrayDeque<Pair<String, Int>>()
        visited.add(rootDocId to 0)
        var scannedCount = 0

        while (visited.isNotEmpty() && scannedCount < 350) {
            val (docId, depth) = visited.removeFirst()
            if (depth > 3) continue
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext() && scannedCount < 350) {
                        val childId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: "Unnamed"
                        val mime = cursor.getString(2) ?: ""
                        val size = cursor.getLong(3).coerceAtLeast(0L)
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            visited.add(childId to (depth + 1))
                        } else {
                            scannedCount++
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            val ext = name.substringAfterLast('.', "").lowercase()
                            val isTemp = ext in tempExtensions
                            val isLarge = size >= largeFileThresholdBytes
                            if (isTemp || isLarge || size > 128L) {
                                val category = when {
                                    isTemp -> "Temporary Files"
                                    isLarge -> "Large Files"
                                    else -> "Analyzed"
                                }
                                val item = CleanableFileItem(
                                    id = "saf:$childId",
                                    name = name,
                                    pathOrUri = docUri.toString(),
                                    category = category,
                                    sizeBytes = size,
                                    isSafDocument = true,
                                    selected = false
                                )
                                if (isTemp || isLarge) items.add(item)
                                if (size in 1024L..(50L * 1024L * 1024L)) {
                                    sizeGroups.getOrPut(size) { mutableListOf() }.add(item)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Duplicate detection (matching size + SHA-256 hash) inside the user-selected SAF folder
        sizeGroups.values.filter { it.size >= 2 }.forEach { candidates ->
            val hashGroups = mutableMapOf<String, MutableList<CleanableFileItem>>()
            candidates.take(12).forEach { candidate ->
                val hash = computeUriSha256(Uri.parse(candidate.pathOrUri))
                if (hash != null) {
                    hashGroups.getOrPut(hash) { mutableListOf() }.add(candidate)
                }
            }
            hashGroups.entries.filter { it.value.size >= 2 }.forEach { (hash, dupes) ->
                val shortGroup = hash.take(8)
                dupes.forEach { dupe ->
                    val existingIdx = items.indexOfFirst { it.id == dupe.id }
                    val updated = dupe.copy(category = "Duplicates", duplicateGroup = shortGroup, selected = false)
                    if (existingIdx >= 0) items[existingIdx] = updated else items.add(updated)
                }
            }
        }

        buildResult(items)
    }

    suspend fun deleteSelectedFiles(files: List<CleanableFileItem>): Pair<Int, Long> = withContext(Dispatchers.IO) {
        var deletedCount = 0
        var freedBytes = 0L
        files.filter { it.selected }.forEach { item ->
            val success = if (item.isSafDocument) {
                runCatching {
                    DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(item.pathOrUri))
                }.getOrDefault(false)
            } else {
                val file = File(item.pathOrUri)
                // Restrict direct file deletions strictly to app-owned cache/files directories
                val allowedRoots = listOfNotNull(context.cacheDir, context.externalCacheDir, context.getExternalFilesDir(null))
                val isAllowed = allowedRoots.any { root ->
                    runCatching { file.canonicalPath.startsWith(root.canonicalPath) }.getOrDefault(false)
                }
                if (isAllowed && file.exists()) file.delete() else false
            }
            if (success) {
                deletedCount++
                freedBytes += item.sizeBytes
            }
        }
        deletedCount to freedBytes
    }

    private fun collectDirectoryFiles(dir: File, category: String, out: MutableList<CleanableFileItem>) {
        if (!dir.exists() || !dir.isDirectory) return
        dir.walkTopDown().maxDepth(4).filter { it.isFile }.take(120).forEach { file ->
            out.add(
                CleanableFileItem(
                    id = "file:${file.absolutePath}",
                    name = file.name,
                    pathOrUri = file.absolutePath,
                    category = category,
                    sizeBytes = file.length(),
                    isSafDocument = false,
                    selected = false
                )
            )
        }
    }

    private fun collectTempFiles(dir: File, category: String, out: MutableList<CleanableFileItem>, maxDepth: Int) {
        if (!dir.exists() || !dir.isDirectory) return
        dir.walkTopDown().maxDepth(maxDepth).filter { it.isFile }.take(120).forEach { file ->
            val ext = file.extension.lowercase()
            if (ext in tempExtensions) {
                out.add(
                    CleanableFileItem(
                        id = "file:${file.absolutePath}",
                        name = file.name,
                        pathOrUri = file.absolutePath,
                        category = category,
                        sizeBytes = file.length(),
                        isSafDocument = false,
                        selected = false
                    )
                )
            } else if (file.length() >= largeFileThresholdBytes) {
                out.add(
                    CleanableFileItem(
                        id = "file:${file.absolutePath}",
                        name = file.name,
                        pathOrUri = file.absolutePath,
                        category = "Large Files",
                        sizeBytes = file.length(),
                        isSafDocument = false,
                        selected = false
                    )
                )
            }
        }
    }

    private fun computeUriSha256(uri: Uri): String? {
        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buffer = ByteArray(8192)
                var read: Int
                var totalRead = 0
                while (stream.read(buffer).also { read = it } != -1 && totalRead < 2 * 1024 * 1024) {
                    md.update(buffer, 0, read)
                    totalRead += read
                }
            } ?: return null
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }

    private fun buildResult(items: List<CleanableFileItem>): CleanerScanResult {
        val sorted = items.sortedByDescending { it.sizeBytes }
        val summaries = sorted.groupBy { it.category }.map { (cat, list) ->
            StorageCategorySummary(
                name = cat,
                bytes = list.sumOf { it.sizeBytes },
                fileCount = list.size
            )
        }.sortedByDescending { it.bytes }
        return CleanerScanResult(
            files = sorted,
            summaries = summaries,
            totalBytesFound = sorted.sumOf { it.sizeBytes }
        )
    }
}
