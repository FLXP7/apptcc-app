package com.example.apptcc.ui.theme

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

fun registrationDigits(value: String, limit: Int): String = value.filter { it in '0'..'9' }.take(limit)

// Only the display contains separators; editing and API validation use the digits.
class RegistrationMask(private val separators: Map<Int, Char>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val originalOffsets = mutableListOf(0)
        val displayOffsets = mutableListOf(0)
        val formatted = buildString {
            text.text.forEachIndexed { index, digit ->
                separators[index]?.let { append(it); displayOffsets.add(index) }
                append(digit)
                displayOffsets.add(index + 1)
                originalOffsets.add(length)
            }
        }
        return TransformedText(AnnotatedString(formatted), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = originalOffsets[offset.coerceIn(0, text.length)]
            override fun transformedToOriginal(offset: Int) = displayOffsets[offset.coerceIn(0, formatted.length)]
        })
    }
}

val RegistrationCpfMask = RegistrationMask(mapOf(3 to '.', 6 to '.', 9 to '-'))
val RegistrationDateMask = RegistrationMask(mapOf(2 to '/', 4 to '/'))
