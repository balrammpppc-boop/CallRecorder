package com.binay.callrecorder

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class PlaybackActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FILE_PATH = "file_path"
    }

    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false

    private lateinit var fileNameView: TextView
    private lateinit var playButton: Button
    private lateinit var deleteButton: Button
    private lateinit var seekBar: SeekBar

    private var progressRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playback)

        fileNameView = findViewById(R.id.playbackFileName)
        playButton = findViewById(R.id.playButton)
        deleteButton = findViewById(R.id.deleteButton)
        seekBar = findViewById(R.id.playbackSeekBar)

        val path = intent.getStringExtra(EXTRA_FILE_PATH) ?: run { finish(); return }
        val file = java.io.File(path)
        fileNameView.text = file.name

        mediaPlayer = MediaPlayer().apply {
            setDataSource(path)
            prepare()
        }
        seekBar.max = mediaPlayer?.duration ?: 0

        playButton.setOnClickListener { togglePlayback() }
        deleteButton.setOnClickListener {
            mediaPlayer?.release()
            file.delete()
            finish()
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) mediaPlayer?.seekTo(progress)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        mediaPlayer?.setOnCompletionListener {
            isPlaying = false
            playButton.text = getString(R.string.play)
        }
    }

    private fun togglePlayback() {
        val mp = mediaPlayer ?: return
        if (isPlaying) {
            mp.pause()
            playButton.text = getString(R.string.play)
        } else {
            mp.start()
            playButton.text = getString(R.string.pause)
            trackProgress()
        }
        isPlaying = !isPlaying
    }

    private fun trackProgress() {
        progressRunnable = object : Runnable {
            override fun run() {
                mediaPlayer?.let {
                    seekBar.progress = it.currentPosition
                    if (isPlaying) handler.postDelayed(this, 500L)
                }
            }
        }
        handler.post(progressRunnable!!)
    }

    override fun onDestroy() {
        super.onDestroy()
        progressRunnable?.let { handler.removeCallbacks(it) }
        mediaPlayer?.release()
        mediaPlayer = null
    }
}
