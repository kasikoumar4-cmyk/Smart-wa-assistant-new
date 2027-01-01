
package com.smartwa.assistant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private lateinit var messageList: LinearLayout
    private lateinit var status: TextView
    private val green = 0xFF123C35.toInt()

    private val settings by lazy {
        getSharedPreferences("smart_wa_settings", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::messageList.isInitialized) refreshMessages()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 20, 18, 16)
            setBackgroundColor(0xFFF5F8F6.toInt())
        }

        val heading = TextView(this).apply {
            text = "Smart WA Assistant\nYour AI personal secretary"
            textSize = 25f
            setTextColor(green)
            setPadding(0, 12, 0, 20)
        }
        root.addView(heading)

        val accessButton = Button(this).apply {
            text = "Enable WhatsApp message access"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                )
            }
        }
        root.addView(accessButton)

        status = TextView(this).apply {
            textSize = 15f
            setTextColor(green)
            setPadding(12, 14, 12, 14)
            setBackgroundColor(0xFFE4F1EA.toInt())
        }
        root.addView(status)

        val autoReply = Switch(this).apply {
            text = "Allow automatic replies"
            textSize = 16f
            isChecked = settings.getBoolean("auto_reply_enabled", false)

            setOnCheckedChangeListener { _, enabled ->
                settings.edit()
                    .putBoolean("auto_reply_enabled", enabled)
                    .apply()

                Toast.makeText(
                    this@MainActivity,
                    if (enabled) "Automatic replies enabled"
                    else "Automatic replies disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(autoReply)

        val aiMode = Switch(this).apply {
            text = "Enable AI message assistance"
            textSize = 16f
            isChecked = settings.getBoolean("ai_enabled", false)

            setOnCheckedChangeListener { _, enabled ->
                settings.edit()
                    .putBoolean("ai_enabled", enabled)
                    .apply()

                Toast.makeText(
                    this@MainActivity,
                    if (enabled) "AI assistance enabled"
                    else "AI assistance disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(aiMode)

        root.addView(TextView(this).apply {
            text = "AI assistance will help understand messages and prepare suitable replies. Online AI connection will be configured in a later stage."
            textSize = 13f
            setTextColor(0xFF52635A.toInt())
            setPadding(4, 8, 4, 12)
        })

        root.addView(TextView(this).apply {
            text = "Recent WhatsApp messages"
            textSize = 20f
            setTextColor(green)
            setPadding(0, 18, 0, 10)
        })

        messageList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scroll = ScrollView(this)
        scroll.addView(messageList)
        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        root.addView(TextView(this).apply {
            text = "Smart WA Assistant 2.0"
            gravity = Gravity.CENTER
            textSize = 12f
            setTextColor(0xFF60736A.toInt())
            setPadding(0, 12, 0, 4)
        })

        setContentView(root)
        refreshMessages()
    }

    private fun refreshMessages() {
        if (!::messageList.isInitialized) return

        val messages = MessageStore.all(this)
        status.text = "${messages.size} messages received"

        messageList.removeAllViews()

        if (messages.isEmpty()) {
            messageList.addView(TextView(this).apply {
                text = "Your incoming WhatsApp messages will appear here after notification access is enabled."
                textSize = 15f
                setPadding(12, 18, 12, 18)
                setTextColor(0xFF52635A.toInt())
            })
            return
        }

        messages.forEach { message ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14, 12, 14, 12)
                setBackgroundColor(0xFFFFFFFF.toInt())
            }

            card.addView(TextView(this).apply {
                text = message.sender
                textSize = 17f
                setTextColor(green)
            })

            card.addView(TextView(this).apply {
                text = message.text
                textSize = 15f
                setTextColor(0xFF26352E.toInt())
                setPadding(0, 8, 0, 8)
            })

            val reply = Button(this).apply {
                text = "Open WhatsApp to reply"
                setOnClickListener {
                    val launch = packageManager
                        .getLaunchIntentForPackage("com.whatsapp")

                    if (launch != null) {
                        startActivity(launch)
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            "WhatsApp is not installed.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            card.addView(reply)

            val params = LinearLayout.LayoutParams(-1, -2)
            params.bottomMargin = 12
            messageList.addView(card, params)
        }
    }
}
