package ai.elimu.appstore.provider

import ai.elimu.appstore.BuildConfig
import ai.elimu.appstore.util.SharedPreferencesHelper
import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import timber.log.Timber

/**
 * Provides the content language chosen in the Appstore to other apps, so that the person
 * installing the software does not have to select the language again in each app.
 *
 * The cursor contains a single row with a single column ([COLUMN_LANGUAGE]) holding
 * the name of the `ai.elimu.model.v2.enums.Language` enum value. If no language has been
 * selected in the Appstore yet, the cursor is empty.
 */
class LanguageProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        Timber.i("onCreate")

        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): Cursor? {
        Timber.i("query")

        Timber.i("uri: $uri")

        val code = MATCHER.match(uri)
        if (code == CODE_LANGUAGE) {
            val context = context ?: return null
            val cursor = MatrixCursor(arrayOf(COLUMN_LANGUAGE))
            val language = SharedPreferencesHelper.getLanguage(context)
            Timber.i("language: $language")
            if (language != null) {
                cursor.addRow(arrayOf(language.name))
            }
            cursor.setNotificationUri(context.contentResolver, uri)
            return cursor
        } else {
            throw IllegalArgumentException("Unknown URI: $uri")
        }
    }

    override fun getType(uri: Uri): String? {
        Timber.i("getType")

        when (MATCHER.match(uri)) {
            CODE_LANGUAGE -> return "vnd.android.cursor.item/$AUTHORITY.$TABLE_LANGUAGE"
            else -> throw IllegalArgumentException("Unknown URI: $uri")
        }
    }

    override fun insert(uri: Uri, contentValues: ContentValues?): Uri? {
        Timber.i("insert")

        return null
    }

    override fun delete(uri: Uri, s: String?, strings: Array<String>?): Int {
        Timber.i("delete")

        return 0
    }

    override fun update(
        uri: Uri,
        contentValues: ContentValues?,
        s: String?,
        strings: Array<String>?
    ): Int {
        Timber.i("update")

        return 0
    }

    companion object {
        const val AUTHORITY: String = BuildConfig.APPLICATION_ID + ".provider.language_provider"

        const val COLUMN_LANGUAGE: String = "language"

        private const val TABLE_LANGUAGE = "language"
        private const val CODE_LANGUAGE = 1

        private val MATCHER = UriMatcher(UriMatcher.NO_MATCH)

        init {
            MATCHER.addURI(AUTHORITY, TABLE_LANGUAGE, CODE_LANGUAGE)
        }
    }
}
