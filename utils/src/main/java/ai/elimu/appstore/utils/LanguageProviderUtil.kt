package ai.elimu.appstore.utils

import ai.elimu.model.v2.enums.Language
import android.content.Context
import android.net.Uri
import android.util.Log

object LanguageProviderUtil {

    private const val COLUMN_LANGUAGE = "language"

    /**
     * Reads the content language chosen in the Appstore.
     *
     * Requires the `<providerId>.provider.READ` permission to be declared in the calling app's manifest.
     *
     * @param providerId The application ID of the Appstore, e.g. `ai.elimu.appstore` (or
     * `ai.elimu.appstore.debug` for debug builds).
     * @return The language chosen in the Appstore, or `null` if no language has been selected yet
     * (or if the Appstore is not installed).
     */
    fun getLanguage(context: Context, providerId: String): Language? {
        Log.i(javaClass.name, "getLanguage")

        val uri = Uri.parse("content://$providerId.provider.language_provider/language")
        Log.i(javaClass.name, "uri: $uri")

        val cursor = try {
            context.contentResolver.query(uri, null, null, null, null)
        } catch (e: SecurityException) {
            Log.e(javaClass.name, "Missing permission to read from $providerId", e)
            null
        }
        if (cursor == null) {
            Log.w(javaClass.name, "cursor == null")
            return null
        }

        cursor.use {
            if (!it.moveToFirst()) {
                Log.i(javaClass.name, "No language has been selected in the Appstore")
                return null
            }
            val languageAsString = it.getString(it.getColumnIndexOrThrow(COLUMN_LANGUAGE))
            Log.i(javaClass.name, "languageAsString: $languageAsString")
            return try {
                Language.valueOf(languageAsString)
            } catch (e: IllegalArgumentException) {
                Log.e(javaClass.name, "Unknown language: $languageAsString", e)
                null
            }
        }
    }
}
