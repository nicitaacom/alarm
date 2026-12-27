package com.nicitaacom.alarm.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.nicitaacom.alarm.logic.typeDigit

/** 1 box of a time (hours, minutes, seconds). [onFull] runs after 2 typed digits, to move on. */
@Composable
fun DigitsField(
    label: String,
    value: String,
    max: Int,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    textSize: TextUnit = 30.sp,
    onFull: () -> Unit = {},
) {
    var typed by remember { mutableIntStateOf(0) }
    OutlinedTextField(
        // the cursor stays at the end, wherever the box was tapped
        value = TextFieldValue(value, selection = TextRange(value.length)),
        onValueChange = { change ->
            val text = change.text
            if (text.length < value.length) {
                onChange(text.filter { it.isDigit() })
                typed = 0
            } else if (text != value) {
                val digit = text.getOrNull(change.selection.start - 1)?.takeIf { it.isDigit() }
                if (digit != null) {
                    onChange(typeDigit(value, digit, max))
                    typed++
                    if (typed == 2) {
                        typed = 0
                        onFull()
                    }
                }
            }
        },
        label = { Text(label) },
        placeholder = { Text("00", Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
        textStyle = TextStyle(fontSize = textSize, textAlign = TextAlign.Center),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        modifier = modifier.onFocusChanged { if (it.isFocused) typed = 0 },
    )
}
