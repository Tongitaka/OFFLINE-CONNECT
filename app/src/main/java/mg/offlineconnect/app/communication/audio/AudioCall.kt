package mg.offlineconnect.app.communication.audio

import android.annotation.SuppressLint
import android.media.*
import android.os.ParcelFileDescriptor
import com.google.android.gms.nearby.connection.Payload
import java.io.InputStream
import java.io.OutputStream

/**
 * Antso audio: PCM 16 kHz mono 16 bit, frame 20 ms (640 octets).
 * Mandeha amin'ny stream payload an'ny Nearby (tsy misy Internet).
 * Ny fiasa roa (mandefa / mandray) dia misaraka: thread roa.
 */
class AudioCall {
    companion object {
        const val RATE = 16000
        const val FRAME = 640
    }

    @Volatile var muted = false
    @Volatile private var active = false
    private var recorder: AudioRecord? = null
    private var track: AudioTrack? = null
    private var out: OutputStream? = null
    private var input: InputStream? = null

    /** Manomboka mandrakitra ny micro ary mamerina Payload stream hampitaina amin'ny ankilany. */
    @SuppressLint("MissingPermission")
    @Synchronized
    fun startSending(): Payload {
        active = true
        val pipe = ParcelFileDescriptor.createPipe()
        val stream = ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])
        out = stream
        val minBuf = AudioRecord.getMinBufferSize(
            RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION, RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuf, FRAME * 4))
        recorder = rec
        rec.startRecording()
        Thread({
            val buf = ByteArray(FRAME)
            try {
                while (active) {
                    var n = 0
                    while (n < FRAME && active) {
                        val r = rec.read(buf, n, FRAME - n)
                        if (r <= 0) throw java.io.IOException("mic $r")
                        n += r
                    }
                    if (muted) buf.fill(0)
                    stream.write(buf, 0, FRAME)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { stream.close() }
            }
        }, "audio-send").start()
        return Payload.fromStream(pipe[0])
    }

    /** Mandalo ny feo avy amin'ny ankilany amin'ny haut-parleur / écouteur. */
    @Synchronized
    fun startPlaying(stream: InputStream) {
        input = stream
        val minBuf = AudioTrack.getMinBufferSize(
            RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val t = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder()
                .setSampleRate(RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(maxOf(minBuf, FRAME * 8))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = t
        t.play()
        Thread({
            val buf = ByteArray(FRAME)
            try {
                while (active) {
                    val n = stream.read(buf)
                    if (n < 0) break
                    if (n > 0) t.write(buf, 0, n)
                }
            } catch (_: Exception) {
            }
        }, "audio-play").start()
    }

    @Synchronized
    fun stop() {
        active = false
        muted = false
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        runCatching { out?.close() }
        runCatching { input?.close() }
        runCatching { track?.stop() }
        runCatching { track?.release() }
        recorder = null; track = null; out = null; input = null
    }
}
