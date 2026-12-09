package io.reconquest.carcosa

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.reconquest.carcosa.lib.Carcosa
import io.reconquest.carcosa.lib.ListResult
import io.reconquest.carcosa.lib.Repo
import io.reconquest.carcosa.lib.Token
import io.reconquest.carcosa.ui.main.MainScreen
import java.nio.file.Paths

class MainActivity : AppCompatActivity() {
    private val carcosa = Carcosa()
    private lateinit var session: Session

    private val repos = mutableStateListOf<Repo>()

    private var loading by mutableStateOf(true)
    private var syncing by mutableStateOf(false)
    private var error by mutableStateOf<String?>(null)

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)

        session = Session(this, carcosa) {
            repos.clear()
            loading = false
        }

        if (!initCarcosa()) {
            return
        }

        window.statusBarColor = android.graphics.Color.rgb(3, 4, 6)
        window.navigationBarColor = android.graphics.Color.rgb(3, 4, 6)

        setContent {
            MainScreen(
                repos = repos,
                loading = loading,
                syncing = syncing,
                error = error,
                onReload = { list() },
                onSync = { sync() },
                onAddRepo = { gotoRepoActivity(null) },
                onSettings = { gotoSettingsActivity() },
                onAbout = { gotoAboutActivity() },
                onUnlockRepo = { repo -> gotoRepoActivity(repo) },
                onCopyToken = { token -> copyToken(token) },
            )
        }

        list()
    }

    override fun onPause() {
        super.onPause()
        session.onPause()
    }

    override fun onResume() {
        super.onResume()
        session.onResume()
    }

    private fun initCarcosa(): Boolean {
        if (carcosa.hasState()) {
            return true
        }

        val pin = intent.getStringExtra("pin")
        if (pin == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return false
        }

        val init = carcosa.init(
            Paths.get(applicationContext.filesDir.path).toString(),
            pin,
        )
        if (init.error != null) {
            FatalErrorDialog(this, init.error).show()
            return false
        }

        return true
    }

    fun list() {
        loading = true
        error = null

        Thread {
            val list: Maybe<ListResult> = carcosa.list()
            runOnUiThread {
                if (isFinishing || isDestroyed || !carcosa.hasState()) return@runOnUiThread
                loading = false
                if (list.error != null) {
                    error = list.error
                } else {
                    repos.clear()
                    repos.addAll(list.result.repos.orEmpty())
                }
            }
        }.start()
    }

    private fun sync() {
        if (syncing) {
            return
        }

        syncing = true
        error = null

        Thread {
            val sync = carcosa.sync()
            runOnUiThread {
                if (isFinishing || isDestroyed || !carcosa.hasState()) return@runOnUiThread
                syncing = false
                if (sync.error != null) {
                    error = sync.error
                } else {
                    list()
                }
            }
        }.start()
    }

    private fun copyToken(token: Token) {
        Clipboard(this).clip(
            token.name ?: "secret",
            (token.payload ?: "").trim(),
            "Secret copied to clipboard.",
        )
    }

    fun gotoRepoActivity(repo: Repo?) {
        val intent = Intent(this, RepoActivity::class.java)
        intent.putExtra("carcosa", carcosa)
        intent.putExtra("repo", repo)
        startActivity(intent)
    }

    fun gotoSettingsActivity() {
        val intent = Intent(this, SettingsActivity::class.java)
        intent.putExtra("carcosa", carcosa)
        startActivity(intent)
    }

    fun gotoAboutActivity() {
        val intent = Intent(this, AboutActivity::class.java)
        intent.putExtra("carcosa", carcosa)
        startActivity(intent)
    }
}
