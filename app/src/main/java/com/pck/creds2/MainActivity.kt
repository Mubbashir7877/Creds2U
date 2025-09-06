// app/src/main/java/com/pck/creds2/MainActivity.kt
package com.pck.creds2

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity          // <-- AppCompat
import androidx.fragment.app.commit                     // <-- needs fragment-ktx
import com.pck.creds2.databinding.ActivityMainBinding
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val handler = Handler(Looper.getMainLooper())
    private val fmt = SimpleDateFormat("EEE • hh:mm a • MMM d, yyyy", Locale.US)

    private val tick = object : Runnable {
        override fun run() {
            binding.clock.text = fmt.format(Date()).uppercase(Locale.US)
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // default tab
        supportFragmentManager.commit {
            replace(R.id.fragment_container, CredsFragment())
        }
        highlightTab(true)

        binding.btnCreds.setOnClickListener {
            supportFragmentManager.commit {
                replace(R.id.fragment_container, CredsFragment())
            }
            highlightTab(true)
        }

        binding.btnLogin.setOnClickListener {
            supportFragmentManager.commit {
                replace(R.id.fragment_container, LoginFragment())
            }
            highlightTab(false)
        }
    }

    private fun highlightTab(isCreds: Boolean) {
        binding.btnCreds.alpha = if (isCreds) 1f else 0.7f
        binding.btnLogin.alpha = if (isCreds) 0.7f else 1f
    }

    override fun onStart() { super.onStart(); handler.post(tick) }
    override fun onStop()  { handler.removeCallbacks(tick); super.onStop() }
}
