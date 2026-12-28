package app.dewtype.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat

/**
 * Transparent helper activity that requests Android's MediaProjection consent dialog for internal audio capture
 * and forwards the granted token to [FloatingBubbleService].
 */
class MediaProjectionPermissionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            finish()
            return
        }
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (manager == null) {
            finish()
            return
        }
        @Suppress("DEPRECATION")
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CODE)
    }

    @Deprecated("Uses standard Activity result for lightweight transparent consent bridge")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE) {
            val serviceIntent = Intent(this, FloatingBubbleService::class.java).apply {
                action = FloatingBubbleService.ACTION_MEDIA_PROJECTION_RESULT
                putExtra(FloatingBubbleService.EXTRA_MP_RESULT_CODE, resultCode)
                if (data != null) {
                    putExtra(FloatingBubbleService.EXTRA_MP_RESULT_DATA, data)
                }
            }
            ContextCompat.startForegroundService(this, serviceIntent)
        }
        finish()
    }

    companion object {
        private const val REQUEST_CODE = 4091

        fun launch(context: Context) {
            val intent = Intent(context, MediaProjectionPermissionActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            context.startActivity(intent)
        }
    }
}
