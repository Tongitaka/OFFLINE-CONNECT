package mg.offlineconnect.app.communication.video

import android.content.Context
import android.graphics.Rect
import mg.offlineconnect.app.communication.PowerInfo
import android.graphics.ImageFormat
import android.graphics.YuvImage
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Antso vidéo: sary JPEG kely (MJPEG) alefa ho Payload.fromBytes.
 * Packet: [MAGIC][rotation/90][jpeg...]. Ny mpandray dia mamerina [ACK] isaky ny sary.
 * Fampifanarahana: raha mitombo ny sary tsy mbola voaray (inflight) dia mihena ny kalitao sy ny fps;
 * raha tsara ny fifandraisana dia miakatra tsikelikely.
 */
class VideoCall {
    companion object {
        const val MAGIC: Byte = 0x7E
        const val ACK: Byte = 0x7D
        private const val MAX_JPEG = 28_000      // Nearby bytes: max 32 KB
        private const val Q_MIN = 20
        private const val Q_MAX = 70
        private const val INTERVAL_MIN = 100L    // 10 fps
        private const val INTERVAL_MAX = 600L    // ~1.7 fps
    }

    @Volatile private var running = false
    private var provider: ProcessCameraProvider? = null
    private val executor = Executors.newSingleThreadExecutor()
    private val sent = AtomicInteger(0)
    private val acked = AtomicInteger(0)
    @Volatile private var quality = 40
    @Volatile private var intervalMs = 150L
    @Volatile private var lastSent = 0L
    @Volatile private var lastGood = 0L
    @Volatile private var lastAckAt = 0L
    private var appCtx: Context? = null
    @Volatile private var lowBattery = false
    @Volatile private var lastBatteryCheck = 0L

    /** Antsoina amin'ny thread principal. [send] no mandefa ny packet. */
    @Synchronized
    fun start(context: Context, owner: LifecycleOwner, front: Boolean, send: (ByteArray) -> Unit) {
        stop()
        appCtx = context.applicationContext
        running = true
        sent.set(0); acked.set(0)
        quality = 40; intervalMs = 150L
        lastAckAt = SystemClock.elapsedRealtime()
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                if (!running) return@addListener
                val p = future.get()
                provider = p
                val selector = ResolutionSelector.Builder()
                    .setResolutionStrategy(ResolutionStrategy(
                        Size(320, 240), ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER))
                    .build()
                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(selector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { img ->
                    try { handle(img, send) } catch (_: Exception) { } finally { img.close() }
                }
                p.unbindAll()
                p.bindToLifecycle(
                    owner,
                    if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                    analysis)
            } catch (_: Exception) {
                running = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @Synchronized
    fun stop() {
        running = false
        runCatching { provider?.unbindAll() }
        provider = null
    }

    fun onAck() {
        acked.incrementAndGet()
        lastAckAt = SystemClock.elapsedRealtime()
    }

    private fun handle(img: ImageProxy, send: (ByteArray) -> Unit) {
        if (!running) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastBatteryCheck > 10_000) {
            appCtx?.let { lowBattery = PowerInfo.low(it) }
            lastBatteryCheck = now
        }
        // batterie ambany: fps ambany sy kalitao ambany
        val iv = if (lowBattery) maxOf(intervalMs, 400L) else intervalMs
        if (now - lastSent < iv) return
        var inflight = sent.get() - acked.get()
        if (inflight >= 3) {
            // mihena ny kalitao sy ny fps
            quality = maxOf(Q_MIN, quality - 5)
            intervalMs = minOf(INTERVAL_MAX, intervalMs + 40)
            lastGood = now
            // raha tsy tonga ny ack nandritra ny 2 s dia averina ny kaonty
            if (now - lastAckAt > 2000) { sent.set(acked.get()); lastAckAt = now }
            return
        }
        val w = img.width; val h = img.height
        val yuv = YuvImage(nv21(img), ImageFormat.NV21, w, h, null)
        var q = if (lowBattery) minOf(quality, 35) else quality
        var jpeg: ByteArray
        var tries = 0
        do {
            val out = ByteArrayOutputStream(16_000)
            yuv.compressToJpeg(Rect(0, 0, w, h), q, out)
            jpeg = out.toByteArray()
            q -= 10
            tries++
        } while (jpeg.size > MAX_JPEG && q >= Q_MIN && tries < 4)
        if (jpeg.size > MAX_JPEG) return
        val pkt = ByteArray(jpeg.size + 2)
        pkt[0] = MAGIC
        pkt[1] = ((img.imageInfo.rotationDegrees / 90) and 3).toByte()
        System.arraycopy(jpeg, 0, pkt, 2, jpeg.size)
        send(pkt)
        sent.incrementAndGet()
        lastSent = now
        inflight = sent.get() - acked.get()
        // miakatra tsikelikely raha tsara
        if (inflight <= 1 && now - lastGood > 2000) {
            quality = minOf(Q_MAX, quality + 4)
            intervalMs = maxOf(INTERVAL_MIN, intervalMs - 15)
            lastGood = now
        }
    }

    private fun nv21(img: ImageProxy): ByteArray {
        val w = img.width; val h = img.height
        val out = ByteArray(w * h * 3 / 2)
        val yP = img.planes[0]; val uP = img.planes[1]; val vP = img.planes[2]
        var pos = 0
        val yb = yP.buffer
        for (row in 0 until h) {
            yb.position(row * yP.rowStride)
            yb.get(out, pos, w)
            pos += w
        }
        val ub = uP.buffer; val vb = vP.buffer
        for (row in 0 until h / 2) {
            for (col in 0 until w / 2) {
                out[pos++] = vb.get(row * vP.rowStride + col * vP.pixelStride)
                out[pos++] = ub.get(row * uP.rowStride + col * uP.pixelStride)
            }
        }
        return out
    }
}
