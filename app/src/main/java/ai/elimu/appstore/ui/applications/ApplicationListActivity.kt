package ai.elimu.appstore.ui.applications

import ai.elimu.appstore.BaseApplication
import ai.elimu.appstore.databinding.ActivityApplicationListBinding
import ai.elimu.appstore.rest.ApplicationsService
import ai.elimu.appstore.room.RoomDb
import ai.elimu.appstore.util.ApplicationSyncHelper
import ai.elimu.model.v2.gson.application.ApplicationGson
import android.app.DownloadManager
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.util.concurrent.Executors

class ApplicationListActivity : AppCompatActivity() {

    private val TAG = "ApplicationListActivity"
    private lateinit var appListAdapter: ApplicationListAdapter
    private val downloadReceiver: DownloadCompleteReceiver = DownloadCompleteReceiver()
    private lateinit var binding: ActivityApplicationListBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        Timber.i("onCreate")
        super.onCreate(savedInstanceState)

        binding = ActivityApplicationListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        binding.toolbarLayout.title = title
    }

    override fun onStart() {
        Timber.i("onStart")
        super.onStart()

        // Configure list adapter
        val recyclerView = binding.layoutAppList.recyclerView
        appListAdapter = ApplicationListAdapter(this, downloadReceiver)
        recyclerView.adapter = appListAdapter
        val linearLayoutManager = LinearLayoutManager(this)
        recyclerView.layoutManager = linearLayoutManager
        val dividerItemDecoration =
            DividerItemDecoration(recyclerView.context, linearLayoutManager.orientation)
        recyclerView.addItemDecoration(dividerItemDecoration)

        loadApplications()
    }

    override fun onRestart() {
        Timber.i("onRestart")
        super.onRestart()

        // Re-download the list of Applications each time the user returns. This is not done on
        // the first start, since InitialSyncActivity has just downloaded it.
        syncApplications()
    }

    private fun loadApplications() {
        // Fetch all Applications from database, and update the list adapter
        val recyclerView = binding.layoutAppList.recyclerView
        val roomDb = RoomDb.getDatabase(applicationContext)
        val applicationDao = roomDb.applicationDao()
        val applicationVersionDao = roomDb.applicationVersionDao()
        RoomDb.databaseWriteExecutor.execute {
            val applications =
                applicationDao.loadAll()
            Timber.tag(TAG).d("applications.size(): %s", applications.size)

            val applicationVersions =
                applicationVersionDao.loadAll()
            Timber.tag(TAG).d("applicationVersions.size(): %s", applicationVersions.size)

            // Hand over both lists together on the main thread, so that the adapter never
            // binds an item before the application versions have been set
            recyclerView.post {
                appListAdapter.setApplications(applications)
                appListAdapter.setApplicationVersions(applicationVersions)
                appListAdapter.notifyDataSetChanged()
            }
        }
    }

    private fun syncApplications() {
        val baseApplication = application as BaseApplication
        val applicationsService =
            baseApplication.retrofit.create(ApplicationsService::class.java)
        applicationsService.listApplications()
            .enqueue(object : Callback<List<ApplicationGson>> {
                override fun onResponse(
                    call: Call<List<ApplicationGson>>,
                    response: Response<List<ApplicationGson>>
                ) {
                    Timber.i("response: $response")

                    val applicationGsons = response.body()
                    if (applicationGsons.isNullOrEmpty()) {
                        return
                    }
                    syncExecutor.execute {
                        ApplicationSyncHelper.storeApplications(applicationContext, applicationGsons)
                        runOnUiThread { loadApplications() }
                    }
                }

                override fun onFailure(call: Call<List<ApplicationGson>>, t: Throwable) {
                    // E.g. when offline. The list stored in the database remains on screen.
                    Timber.e(t, "onFailure")
                }
            })
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(downloadReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(downloadReceiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
        }

    }

    override fun onPause() {
        super.onPause()
        try {
            unregisterReceiver(downloadReceiver)
        } catch (e: IllegalArgumentException) {
            Timber.e(e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        appListAdapter.unregisterReceiver(this)
        downloadReceiver.clearListeners()
    }

    companion object {
        // A single thread, so that two overlapping syncs never write to the database at once
        private val syncExecutor = Executors.newSingleThreadExecutor()
    }
}
