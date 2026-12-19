package com.example.nymphes

import android.content.Context

/** Process-wide objects. */
object App {
    lateinit var editor: Editor
        private set

    fun init(context: Context) {
        if (!::editor.isInitialized) {
            editor = Editor(context.applicationContext)
            editor.start()
        }
    }
}
