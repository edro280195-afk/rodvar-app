package com.rodvarled.admin.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rodvarled.admin.ui.theme.RodvarOnRedContainer
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarRedContainer
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import java.io.ByteArrayOutputStream

/** Estado hoisted del pad de firma: guarda los trazos y sabe exportarse a PNG base64. */
class SignaturePadState {
    val strokes = mutableStateListOf<List<Offset>>()

    // El trazo en curso también es estado observable: sin esto, la firma no se veía
    // mientras se arrastraba el dedo (solo aparecía al soltar = "delay horrible").
    val currentStroke = mutableStateListOf<Offset>()
    var canvasSize by mutableStateOf(IntSize.Zero)
        internal set

    val hasSignature: Boolean get() = strokes.isNotEmpty() || currentStroke.size > 1

    internal fun startStroke(point: Offset) {
        currentStroke.clear()
        currentStroke.add(point)
    }

    internal fun appendToStroke(point: Offset) {
        currentStroke.add(point)
    }

    internal fun endStroke() {
        if (currentStroke.size > 1) strokes.add(currentStroke.toList())
        currentStroke.clear()
    }

    fun clear() {
        strokes.clear()
        currentStroke.clear()
    }

    /** Redibuja los trazos capturados sobre un bitmap real y lo exporta como PNG base64 (fondo blanco).
     *  El bitmap de salida tiene siempre al menos MIN_EXPORT_W x MIN_EXPORT_H píxeles para que el
     *  tamaño del archivo nunca caiga por debajo del umbral de validación de la API, sin importar
     *  la densidad de pantalla del dispositivo. */
    fun exportPngBase64(): String? {
        if (!hasSignature || canvasSize.width <= 0 || canvasSize.height <= 0) return null

        // Garantizar resolución mínima de exportación
        val minW = 800
        val minH = 300
        val exportW = maxOf(canvasSize.width, minW)
        val exportH = maxOf(canvasSize.height, minH)
        val scaleX = exportW.toFloat() / canvasSize.width
        val scaleY = exportH.toFloat() / canvasSize.height

        val bitmap = Bitmap.createBitmap(exportW, exportH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        canvas.drawColor(AndroidColor.WHITE)

        val paint = Paint().apply {
            color = AndroidColor.BLACK
            strokeWidth = 6f * maxOf(scaleX, scaleY)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = true
        }

        val allStrokes = strokes + listOf(currentStroke.toList())
        allStrokes.forEach { stroke ->
            for (i in 0 until stroke.size - 1) {
                canvas.drawLine(
                    stroke[i].x * scaleX, stroke[i].y * scaleY,
                    stroke[i + 1].x * scaleX, stroke[i + 1].y * scaleY,
                    paint
                )
            }
        }

        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        val base64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        return "data:image/png;base64,$base64"
    }
}

@Composable
fun rememberSignaturePadState(): SignaturePadState = remember { SignaturePadState() }

@Composable
fun SignaturePad(
    state: SignaturePadState,
    modifier: Modifier = Modifier,
    /** false cuando va dentro de otra caja que ya pone el fondo y el marco. */
    framed: Boolean = true
) {
    val frame = if (framed) {
        Modifier
            .background(Color.White, RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
    } else {
        Modifier
    }
    Canvas(
        modifier = modifier
            .then(frame)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset -> state.startStroke(offset) },
                    onDrag = { change, _ -> state.appendToStroke(change.position) },
                    onDragEnd = { state.endStroke() },
                    onDragCancel = { state.endStroke() }
                )
            }
    ) {
        state.canvasSize = IntSize(size.width.toInt(), size.height.toInt())

        // Trazos terminados + el trazo en curso (para que la firma se vea en tiempo real)
        val finished = state.strokes
        val inProgress = state.currentStroke

        finished.forEach { stroke ->
            if (stroke.size > 1) {
                val path = Path()
                path.moveTo(stroke.first().x, stroke.first().y)
                for (point in stroke.drop(1)) path.lineTo(point.x, point.y)
                drawPath(path, color = Color.Black, style = Stroke(width = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }

        if (inProgress.size > 1) {
            val path = Path()
            path.moveTo(inProgress.first().x, inProgress.first().y)
            for (point in inProgress.drop(1)) path.lineTo(point.x, point.y)
            drawPath(path, color = Color.Black, style = Stroke(width = 6f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

/** Hoja de firma: recuadro grande con su renglón, el nombre de quien firma y un botón para borrar. */
@Composable
fun SignatureBox(state: SignaturePadState, signerName: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.White)
            .border(3.dp, RodvarOutline, shape)
    ) {
        if (!state.hasSignature) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Icon(Icons.Outlined.Draw, contentDescription = null, tint = RodvarTextSecondary, modifier = Modifier.size(44.dp))
                Text("Firma aquí con el dedo", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = RodvarTextSecondary)
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 26.dp, end = 26.dp, bottom = 44.dp)
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0xFFC3CCE0))
        )
        Text(
            signerName,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = RodvarTextSecondary,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 26.dp, bottom = 18.dp)
        )
        SignaturePad(state = state, framed = false, modifier = Modifier.fillMaxSize())
        if (state.hasSignature) {
            Surface(
                onClick = { state.clear() },
                shape = RoundedCornerShape(16.dp),
                color = RodvarRedContainer,
                contentColor = RodvarOnRedContainer,
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
            ) {
                Text("Borrar", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
    }
}
