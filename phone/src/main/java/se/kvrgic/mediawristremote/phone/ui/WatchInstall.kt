package se.kvrgic.mediawristremote.phone.ui

import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.wear.remote.interactions.RemoteActivityHelper
import com.google.android.gms.wearable.Wearable

private const val LOG_TAG = "WatchInstall"

/** Android cannot push an app to a watch, but the phone can open the app's Play Store page on it. */
fun openPlayStoreOnWatch(context: Context) {
    Wearable.getNodeClient(context).connectedNodes
        .addOnSuccessListener { nodes ->
            if (nodes.isEmpty()) {
                openPlayStoreOnPhone(context)
                return@addOnSuccessListener
            }
            val intent = Intent(Intent.ACTION_VIEW, "market://details?id=${context.packageName}".toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
            val helper = RemoteActivityHelper(context)
            for (node in nodes) {
                val result = helper.startRemoteActivity(intent, node.id)
                result.addListener({
                    runCatching { result.get() }
                        .onSuccess { toast(context, "Check your watch to install") }
                        .onFailure { error ->
                            Log.w(LOG_TAG, "Could not open the Play Store on the watch", error)
                            openPlayStoreOnPhone(context)
                        }
                }, ContextCompat.getMainExecutor(context))
            }
        }
        .addOnFailureListener { error ->
            Log.w(LOG_TAG, "Could not look for a watch", error)
            openPlayStoreOnPhone(context)
        }
}

/** The phone's Play Store page also lets the user pick the watch to install on. */
private fun openPlayStoreOnPhone(context: Context) {
    toast(context, "Could not reach the watch. Choose it in the Play Store here.")
    val intent = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=${context.packageName}".toUri())
    runCatching { context.startActivity(intent) }.onFailure { error -> Log.w(LOG_TAG, "Could not open the Play Store", error) }
}

private fun toast(context: Context, message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()
