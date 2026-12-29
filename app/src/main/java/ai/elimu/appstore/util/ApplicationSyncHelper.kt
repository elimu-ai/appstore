package ai.elimu.appstore.util

import ai.elimu.appstore.room.GsonToRoomConverter
import ai.elimu.appstore.room.RoomDb
import ai.elimu.model.v2.enums.admin.ApplicationStatus
import ai.elimu.model.v2.gson.application.ApplicationGson
import android.content.Context
import timber.log.Timber

object ApplicationSyncHelper {

    /**
     * Stores the Applications downloaded from the REST API in the database.
     * Must not be called on the main thread.
     */
    fun storeApplications(context: Context, applicationGsons: List<ApplicationGson>) {
        val roomDb = RoomDb.getDatabase(context)
        val applicationDao = roomDb.applicationDao()
        val applicationVersionDao = roomDb.applicationVersionDao()

        for (applicationGson in applicationGsons) {
            Timber.i("applicationGson.getId(): %s", applicationGson.id)

            // Check if the Application has already been stored in the database
            var application = applicationDao.load(applicationGson.id)
            Timber.i("application: $application")
            if (application == null) {
                // Store the new Application in the database
                GsonToRoomConverter.getApplication(applicationGson)?.let { app ->
                    applicationDao.insert(app)
                    Timber.i("Stored Application ${app.packageName} in database with ID ${app.id}")
                }

                if (applicationGson.applicationStatus == ApplicationStatus.ACTIVE) {
                    // Store the Application's ApplicationVersions in the database
                    val applicationVersionGsons = applicationGson.applicationVersions
                    Timber.i("applicationVersionGsons.size(): %s", applicationVersionGsons.size)
                    for (applicationVersionGson in applicationVersionGsons) {
                        GsonToRoomConverter.getApplicationVersion(
                            applicationGson,
                            applicationVersionGson
                        )?.let { applicationVersion ->
                            applicationVersionDao.insert(applicationVersion)
                            Timber.i("Stored ApplicationVersion ${applicationVersion.versionCode} in database with ID ${applicationVersion.id}")
                        }
                    }
                }
            } else {
                // Update the existing Application in the database
                GsonToRoomConverter.getApplication(applicationGson)?.let { app ->
                    applicationDao.update(app)
                    Timber.i("Updated Application ${app.packageName} in database with ID ${app.id}")
                }

                // Delete all the Application's ApplicationVersions (in case deletions have been made on the server-side)
                applicationVersionDao.delete(applicationGson.id)

                if (applicationGson.applicationStatus == ApplicationStatus.ACTIVE) {
                    // Store the Application's ApplicationVersions in the database
                    val applicationVersionGsons = applicationGson.applicationVersions
                    Timber.i("applicationVersionGsons.size(): %s", applicationVersionGsons.size)
                    for (applicationVersionGson in applicationVersionGsons) {
                        GsonToRoomConverter.getApplicationVersion(
                            applicationGson,
                            applicationVersionGson
                        )?.let { applicationVersion ->
                            applicationVersionDao.insert(applicationVersion)
                            Timber.i("Stored ApplicationVersion ${applicationVersion.versionCode} " +
                                    "in database with ID ${applicationVersion.id}")
                        }
                    }
                }
            }
        }
    }
}
