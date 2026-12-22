package com.github.damontecres.wholphin.launcher

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.github.damontecres.wholphin.MainActivity
import com.github.damontecres.wholphin.R

/**
 * Barebones recovery screen shown if Nigiro crashes repeatedly on startup while acting as Home.
 * Intentionally avoids Compose, Hilt, and network dependencies.
 */
class LauncherSafeModeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val root =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.parseColor("#FF070707"))
                setPadding(dp(48), dp(32), dp(48), dp(32))
            }

        val title =
            TextView(this).apply {
                text = getString(R.string.launcher_safe_mode_title)
                setTextColor(Color.parseColor("#FFE1E1E1"))
                textSize = 26f
                gravity = Gravity.CENTER
            }
        root.addView(
            title,
            LinearLayout
                .LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(12) },
        )

        val body =
            TextView(this).apply {
                text = getString(R.string.launcher_safe_mode_body)
                setTextColor(Color.parseColor("#FFCACACA"))
                textSize = 16f
                gravity = Gravity.CENTER
            }
        root.addView(
            body,
            LinearLayout
                .LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(24) },
        )

        fun addActionButton(
            labelRes: Int,
            onClick: () -> Unit,
        ): Button =
            Button(this).apply {
                text = getString(labelRes)
                isFocusable = true
                isFocusableInTouchMode = false
                setOnClickListener { onClick() }
            }.also { button ->
                root.addView(
                    button,
                    LinearLayout
                        .LayoutParams(
                            dp(360),
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        ).apply { bottomMargin = dp(12) },
                )
            }

        val retryButton =
            addActionButton(R.string.launcher_safe_mode_retry) {
                LauncherSafeMode.markStartupHealthy(this)
                startActivity(
                    Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    },
                )
                finish()
            }

        addActionButton(R.string.launcher_tv_settings) {
            LauncherHelper.openSystemSettings(this)
        }

        // Without another launcher these would lead nowhere, or leave the TV without a Home
        if (LauncherHelper.hasOtherLauncher(this)) {
            addActionButton(R.string.launcher_choose_default) {
                LauncherHelper.openHomeSettings(this)
            }

            addActionButton(R.string.launcher_safe_mode_disable) {
                if (LauncherHelper.setLauncherAliasEnabled(this, false)) {
                    LauncherHelper.openHomeSettings(this)
                    finish()
                }
            }
        }

        setContentView(root)
        retryButton.requestFocus()
    }
}
