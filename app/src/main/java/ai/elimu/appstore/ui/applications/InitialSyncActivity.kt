package ai.elimu.appstore.ui.applications

import ai.elimu.appstore.BaseApplication
import ai.elimu.appstore.R
import ai.elimu.appstore.databinding.ActivityInitialSyncBinding
import ai.elimu.appstore.rest.ApplicationsService
import ai.elimu.appstore.util.ApplicationSyncHelper
import ai.elimu.model.v2.gson.application.ApplicationGson
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.snackbar.Snackbar
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import timber.log.Timber
import java.util.concurrent.Executors

class InitialSyncActivity : AppCompatActivity() {
    private lateinit var binding: ActivityInitialSyncBinding
    private var logoBounceAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        Timber.i("onCreate")
        super.onCreate(savedInstanceState)

        binding = ActivityInitialSyncBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // The status bar color is ignored when edge-to-edge is enforced (targetSdk 35+),
        // so pad the purple root view by the status bar height to make it show behind the status bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.initialSyncRoot) { view, windowInsets ->
            val statusBarInsets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(statusBarInsets.left, statusBarInsets.top, statusBarInsets.right, 0)
            windowInsets
        }
    }

    override fun onStart() {
        Timber.i("onStart")
        super.onStart()

        startLogoBounceAnimation()

        // Download list of Applications from REST API
        val baseApplication = application as BaseApplication
        val retrofit = baseApplication.retrofit
        val applicationsService = retrofit.create(
            ApplicationsService::class.java
        )
        val call = applicationsService.listApplications()
        Timber.i("call.request(): %s", call.request())
        binding.initialSyncTextview.text = getString(R.string.connecting_to_url, call.request().url())
        call.enqueue(object : Callback<List<ApplicationGson>> {
            override fun onResponse(
                call: Call<List<ApplicationGson>>,
                response: Response<List<ApplicationGson>>
            ) {
                Timber.i("onResponse")

                Timber.i("response: $response")

                // Parse the JSON response
//                Snackbar.make(textView, "Synchronizing database...", Snackbar.LENGTH_LONG).show();
                val applicationGsons = response.body()!!
                Timber.i("applicationGsons.size(): %s", applicationGsons.size)
                if (applicationGsons.isNotEmpty()) {
                    processResponseBody(applicationGsons)
                }
            }

            override fun onFailure(call: Call<List<ApplicationGson>>, t: Throwable) {
                Timber.e(t, "onFailure")

                Timber.e(t, "t.getCause(): ${t.cause}")

                // Handle error
                Snackbar.make(binding.initialSyncTextview, t.cause.toString(), Snackbar.LENGTH_LONG).show()
            }
        })
    }

    override fun onStop() {
        Timber.i("onStop")
        super.onStop()

        logoBounceAnimator?.cancel()
        logoBounceAnimator = null
        binding.initialSyncImageview.translationY = 0f
    }

    /**
     * Bounces the logo up and down while the list of Applications is being loaded.
     */
    private fun startLogoBounceAnimation() {
        Timber.i("startLogoBounceAnimation")

        val bounceHeightPx = -24f * resources.displayMetrics.density
        logoBounceAnimator = ObjectAnimator.ofFloat(
            binding.initialSyncImageview,
            View.TRANSLATION_Y,
            0f,
            bounceHeightPx
        ).apply {
            duration = 500
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun processResponseBody(applicationGsons: List<ApplicationGson>) {
        Timber.i("processResponseBody")

        val executorService = Executors.newSingleThreadExecutor()
        executorService.execute {
            Timber.i("run")
            ApplicationSyncHelper.storeApplications(applicationContext, applicationGsons)

            // Redirect to the list of Applications
            val intent = Intent(applicationContext, ApplicationListActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
