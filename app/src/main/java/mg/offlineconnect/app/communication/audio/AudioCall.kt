package mg.offlineconnect.app.communication.audio

import android.annotation.SuppressLint
import android.media.*
import java.util.concurrent.LinkedBlockingQueue

/**
 * Antso audio: PCM 16 kHz mono 16 bit.
 * V4.2: tsy mampiasa stream payload intsony (nahatonga ny erreur 8012).
 * Alefa ho Payload.fromBytes kely (3 frame = 60 ms), miaraka amin'ny marika MAGIC.
 */
class AudioCall {
    companion object {
        const val RATE = 16000
        const val FRAME = 640          // 20 ms
        const val FRAMES_PER_PACKET = 2   // 40 ms (3 = 60 ms, 1 = 20 ms)
        const val MAGIC: Byte = 0x7F   // tsy mitovy amin'ny '{' (JSON)
        private const val MAX_QUEUE = 3   // > 3 packet (120 ms) dia mandrodrana mba hihaingana ny feo
    }

    @Volatile var muted = false
    @Volatile private var active = false
    private var recorder: AudioRecord? = null
    private var track: AudioTrack? = null
    private val queue = LinkedBlockingQueue<ByteArray>()

    /** Manomboka mandrakitra micro; [send] no antsoina isaky ny packet. */
    @SuppressLint("MissingPermission")
    @Synchronized
    fun start(send: (ByteArray) -> Unit) {
        stop()
        active = true
        // --- mandefa
        val minBuf = AudioRecord.getMinBufferSize(
            RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION, RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuf, FRAME * 4))
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release(); active = false
            throw IllegalStateException("micro tsy azo ampiasaina")
        }
        recorder = rec
        rec.startRecording()
        Thread({
            val size = FRAME * FRAMES_PER_PACKET
            val buf = ByteArray(size)
            try {
                while (active) {
                    var n = 0
                    while (n < size && active) {
                        val r = rec.read(buf, n, size - n)
                        if (r <= 0) return@Thread
                        n += r
                    }
                    if (!active) break
                    if (muted) buf.fill(0)
                    val pkt = ByteArray(size + 1)
                    pkt[0] = MAGIC
                    System.arraycopy(buf, 0, pkt, 1, size)
                    send(pkt)
                }
            } catch (_: Exception) {
            }
        }, "audio-send").start()

        // --- mandray
        val outMin = AudioTrack.getMinBufferSize(
            RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder()
                .setSampleRate(RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(maxOf(outMin, FRAME * 2))
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = t
        queue.clear()
        t.play()
        Thread({
            try {
                while (active) {
                    val pkt = queue.poll(200, java.util.concurrent.TimeUnit.MILLISECONDS) ?: continue
                    t.write(pkt, 1, pkt.size - 1)
                }
            } catch (_: Exception) {
            }
        }, "audio-play").start()
    }

    /** Antsoina rehefa tonga ny packet avy amin'ny ankilany. */
    fun enqueue(pkt: ByteArray) {
        if (!active || pkt.size <= 1) return
        if (queue.size >= MAX_QUEUE) queue.clear() // mandany ny taloha, tsy mitombo ny latency
        queue.offer(pkt)
    }

    @Synchronized
    fun stop() {
        active = false
        muted = false
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        runCatching { track?.stop() }
        runCatching { track?.release() }
        recorder = null; track = null
        queue.clear()
    }
}
