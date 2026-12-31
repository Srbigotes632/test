package com.example.core.contacts

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer

data class ResolvedContact(
    val name: String,
    val phoneNumber: String
)

class ContactResolver(private val context: Context) {

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

    suspend fun findBestMatch(queryName: String): ResolvedContact? = withContext(Dispatchers.IO) {
        if (!hasPermission() || queryName.isBlank()) return@withContext null
        val normalizedQuery = normalize(queryName)
        var best: ResolvedContact? = null
        var bestScore = 0

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx).orEmpty()
                    val num = cursor.getString(numIdx).orEmpty()
                    if (name.isBlank() || num.isBlank()) continue
                    val normName = normalize(name)
                    val score = when {
                        normName == normalizedQuery -> 100
                        normName.startsWith(normalizedQuery) -> 80
                        normName.split(" ").any { it == normalizedQuery } -> 75
                        normName.contains(normalizedQuery) -> 60
                        normalizedQuery.contains(normName) && normName.length >= 3 -> 45
                        else -> 0
                    }
                    if (score > bestScore) {
                        bestScore = score
                        best = ResolvedContact(name, num)
                    }
                }
            }
        }
        best
    }

    suspend fun listContacts(limit: Int = 20): List<ResolvedContact> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()
        val results = mutableListOf<ResolvedContact>()
        val seen = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < limit) {
                    val name = cursor.getString(nameIdx).orEmpty()
                    val num = cursor.getString(numIdx).orEmpty()
                    val key = "${name.lowercase()}_${num.filter { it.isDigit() }.takeLast(7)}"
                    if (name.isNotBlank() && num.isNotBlank() && seen.add(key)) {
                        results.add(ResolvedContact(name, num))
                    }
                }
            }
        }
        results
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase().trim(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
}
