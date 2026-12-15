package com.example.gestionclinica.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

// El guion es visual para que retroceso elimine un dígito, nunca el separador.
object RutVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val corte = text.length - 1
        if (corte < 1) return TransformedText(text, OffsetMapping.Identity)
        val formato = text.text.dropLast(1) + "-" + text.text.last()
        return TransformedText(AnnotatedString(formato), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) =
                if (offset <= corte) offset else offset + 1
            override fun transformedToOriginal(offset: Int) =
                if (offset <= corte) offset else offset - 1
        })
    }
}
