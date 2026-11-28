package dev.drivebridge.video

import android.content.Context
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout

class TouchKeyboard(context: Context, private val onSubmit: (String) -> Unit) : LinearLayout(context) {
    private val editText = EditText(context)
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        editText.hint = "Text input"
        addView(editText, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(Button(context).apply {
            text = "Send"
            setOnClickListener {
                val text = editText.text?.toString().orEmpty()
                if (text.isNotBlank()) onSubmit(text)
            }
        })
    }
}
