package com.example.familysafetube.update

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.familysafetube.AppGraph
import java.util.concurrent.TimeUnit

/**
 * Downloads an update the parent asked for. It keeps going when the app is closed; after a broken connection
 * WorkManager runs it again and [UpdateRepository.download] continues from the bytes already saved.
 */
class UpdateDownloadWorker(
    private val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val info = ReleaseInfo(
            versionName = inputData.getString(KEY_VERSION) ?: "",
            build = inputData.getInt(KEY_BUILD, 0),
            notes = "",
            required = inputData.getBoolean(KEY_REQUIRED, false),
            apkUrl = inputData.getString(KEY_URL) ?: return Result.failure(),
            apkApiUrl = inputData.getString(KEY_API_URL),
            sizeBytes = inputData.getLong(KEY_SIZE, 0L),
            sha256Url = inputData.getString(KEY_SHA_URL),
            sha256ApiUrl = inputData.getString(KEY_SHA_API_URL),
            publishedAt = null
        )
        val updates = AppGraph.updates
        if (info.build <= updates.currentBuild) return Result.success()      // already installed

        return when (val state = updates.download(info)) {
            is UpdateState.Ready -> {
                UpdateCheckWorker.notify(appContext, info, ready = true)
                updates.notifiedBuild = info.build
                Result.success()
            }
            is UpdateState.Failed ->
                if (state.retryable && runAttemptCount + 1 < UpdatePolicy.MAX_DOWNLOAD_ATTEMPTS) Result.retry() else Result.failure()
            else -> Result.success()
        }
    }

    companion object {
        private const val WORK_NAME = "update-download"
        private const val KEY_VERSION = "version"
        private const val KEY_BUILD = "build"
        private const val KEY_REQUIRED = "required"
        private const val KEY_URL = "url"
        private const val KEY_API_URL = "api_url"
        private const val KEY_SIZE = "size"
        private const val KEY_SHA_URL = "sha_url"
        private const val KEY_SHA_API_URL = "sha_api_url"

        /** Replaces a waiting attempt, so pressing the button resumes at once. */
        fun enqueue(context: Context, info: ReleaseInfo) {
            val request = OneTimeWorkRequestBuilder<UpdateDownloadWorker>()
                .setInputData(
                    workDataOf(
                        KEY_VERSION to info.versionName,
                        KEY_BUILD to info.build,
                        KEY_REQUIRED to info.required,
                        KEY_URL to info.apkUrl,
                        KEY_API_URL to info.apkApiUrl,
                        KEY_SIZE to info.sizeBytes,
                        KEY_SHA_URL to info.sha256Url,
                        KEY_SHA_API_URL to info.sha256ApiUrl
                    )
                )
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
