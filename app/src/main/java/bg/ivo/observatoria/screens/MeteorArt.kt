package bg.ivo.observatoria.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import bg.ivo.observatoria.R
import bg.ivo.observatoria.data.Cut
import bg.ivo.observatoria.data.MetCatalog
import bg.ivo.observatoria.data.MetClasses
import bg.ivo.observatoria.data.Meteorite
import bg.ivo.observatoria.ui.LocalPalette
import bg.ivo.observatoria.ui.Palette
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.isActive
import java.io.File
import kotlin.math.*
import kotlin.random.Random

/* ---------------- polished slab: what the inside of each class looks like ---------------- */

@Composable
fun CutSurface(cut: Cut, modifier: Modifier = Modifier, seed: Int = 7) {
    val pal = LocalPalette.current
    Canvas(modifier) { drawCut(cut, center, size.minDimension / 2 * 0.92f, seed, pal) }
}

fun DrawScope.drawCut(cut: Cut, c: Offset, r: Float, seed: Int, pal: Palette) {
    val rnd = Random(seed)
    val red = pal.isRed
    fun t(col: Color) = if (red) Color(col.red * 0.9f + col.green * 0.1f, 0f, 0f, col.alpha) else col
    // irregular slab outline
    val slab = Path()
    val n = 14
    for (i in 0..n) {
        val a = i * 2 * PI / n
        val k = 0.9f + 0.1f * sin(i * 2.3f + seed)
        val p = c + Offset((cos(a) * r * k * 1.08f).toFloat(), (sin(a) * r * k * 0.86f).toFloat())
        if (i == 0) slab.moveTo(p.x, p.y) else slab.lineTo(p.x, p.y)
    }
    slab.close()
    drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.25f), Color.Transparent), c, r * 1.5f), r * 1.5f, c)
    clipPath(slab) {
        when (cut) {
            Cut.CHONDRITE, Cut.CARBON -> {
                val carbon = cut == Cut.CARBON
                drawRect(t(if (carbon) Color(0xFF24221F) else Color(0xFF6E6A63)))
                repeat(900) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2.2f, (rnd.nextFloat() - 0.5f) * r * 2f)
                    drawCircle(t(if (carbon) Color(0x33FFFFFF) else Color(0x22000000)), rnd.nextFloat() * 2.2f, p)
                }
                repeat(if (carbon) 16 else 34) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2f, (rnd.nextFloat() - 0.5f) * r * 1.7f)
                    val cr = r * (0.03f + rnd.nextFloat() * (if (carbon) 0.05f else 0.08f))
                    drawCircle(t(if (carbon) Color(0xFF5B564C) else Color(0xFF9C968A)), cr, p)
                    drawCircle(t(Color(0x55000000)), cr, p, style = Stroke(cr * 0.25f))
                    drawCircle(t(Color(0x30FFFFFF)), cr * 0.4f, p - Offset(cr * 0.25f, cr * 0.25f))
                }
                if (carbon) repeat(7) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 1.7f, (rnd.nextFloat() - 0.5f) * r * 1.4f)
                    val path = Path(); val m = 7; val cr = r * (0.05f + rnd.nextFloat() * 0.09f)
                    for (i in 0..m) { val a = i * 2 * PI / m; val k = 0.6f + rnd.nextFloat() * 0.5f
                        val q = p + Offset((cos(a) * cr * k).toFloat(), (sin(a) * cr * k).toFloat()); if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y) }
                    path.close(); drawPath(path, t(Color(0xFFEDE6D6)))
                } else repeat(70) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2f, (rnd.nextFloat() - 0.5f) * r * 1.7f)
                    drawCircle(t(Color(0xFFE8ECF2)), 1f + rnd.nextFloat() * 3f, p)
                }
            }
            Cut.BASALT -> {
                drawRect(t(Color(0xFFB9B3A6)))
                repeat(500) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2.2f, (rnd.nextFloat() - 0.5f) * r * 2f)
                    val dark = rnd.nextFloat() < 0.5f
                    rotate(rnd.nextFloat() * 180f, p) {
                        drawRect(t(if (dark) Color(0xFF3B3833) else Color(0xFFE3DDCF)), p, androidx.compose.ui.geometry.Size(2f + rnd.nextFloat() * 9f, 1.5f + rnd.nextFloat() * 3f))
                    }
                }
            }
            Cut.BRECCIA -> {
                drawRect(t(Color(0xFFD8D2C4)))
                repeat(30) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2f, (rnd.nextFloat() - 0.5f) * r * 1.8f)
                    val path = Path(); val m = 4 + rnd.nextInt(3); val cr = r * (0.06f + rnd.nextFloat() * 0.16f)
                    for (i in 0..m) { val a = i * 2 * PI / m + rnd.nextFloat(); val q = p + Offset((cos(a) * cr).toFloat(), (sin(a) * cr).toFloat())
                        if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y) }
                    path.close()
                    val g = 0.25f + rnd.nextFloat() * 0.55f
                    drawPath(path, t(Color(g, g * 0.97f, g * 0.92f)))
                }
            }
            Cut.IRON, Cut.HEXA, Cut.ATAXITE -> {
                drawRect(Brush.linearGradient(listOf(t(Color(0xFFB7BDC6)), t(Color(0xFF7E848E)), t(Color(0xFFC9CED6))), c - Offset(r, r), c + Offset(r, r)))
                if (cut == Cut.IRON) {
                    // Widmanstätten pattern: three families of lamellae at 60°
                    for (fam in 0 until 3) {
                        val ang = fam * 60f + 17f
                        rotate(ang, c) {
                            var y = c.y - r * 1.4f
                            while (y < c.y + r * 1.4f) {
                                var x = c.x - r * 1.4f
                                while (x < c.x + r * 1.4f) {
                                    val len = r * (0.12f + rnd.nextFloat() * 0.35f)
                                    val shade = if (rnd.nextBoolean()) Color(0xFFDDE2E8) else Color(0xFF5E636B)
                                    drawLine(t(shade.copy(alpha = 0.75f)), Offset(x, y), Offset(x + len, y), 2.2f + rnd.nextFloat() * 2.5f)
                                    x += len + r * 0.05f
                                }
                                y += r * (0.06f + rnd.nextFloat() * 0.05f)
                            }
                        }
                    }
                } else if (cut == Cut.HEXA) {
                    repeat(40) {
                        val ang = if (rnd.nextBoolean()) 35f else 115f
                        val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2f, (rnd.nextFloat() - 0.5f) * r * 1.8f)
                        rotate(ang, p) { drawLine(t(Color(0x885E636B)), p, p + Offset(r * 0.5f, 0f), 1.2f) }
                    }
                } else {
                    repeat(300) {
                        val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2.2f, (rnd.nextFloat() - 0.5f) * r * 2f)
                        drawCircle(t(Color(0x22FFFFFF)), rnd.nextFloat() * 2.5f, p)
                    }
                }
            }
            Cut.PALLASITE -> {
                drawRect(Brush.linearGradient(listOf(t(Color(0xFFBFC4CC)), t(Color(0xFF8B9099))), c - Offset(r, r), c + Offset(r, r)))
                repeat(26) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2f, (rnd.nextFloat() - 0.5f) * r * 1.8f)
                    val path = Path(); val m = 7; val cr = r * (0.09f + rnd.nextFloat() * 0.11f)
                    for (i in 0..m) { val a = i * 2 * PI / m; val k = 0.75f + rnd.nextFloat() * 0.3f
                        val q = p + Offset((cos(a) * cr * k).toFloat(), (sin(a) * cr * k).toFloat()); if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y) }
                    path.close()
                    val amber = rnd.nextFloat() < 0.4f
                    drawPath(path, Brush.radialGradient(listOf(t(if (amber) Color(0xFFFFD27A) else Color(0xFFD8E870)), t(if (amber) Color(0xFFB0681C) else Color(0xFF6F8A1E))),
                        p - Offset(cr * 0.3f, cr * 0.3f), cr * 1.3f))
                    drawPath(path, t(Color(0x66FFFFFF)), style = Stroke(1.2f))
                }
            }
            Cut.MESO -> {
                drawRect(t(Color(0xFF55524C)))
                repeat(60) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2f, (rnd.nextFloat() - 0.5f) * r * 1.8f)
                    val cr = r * (0.03f + rnd.nextFloat() * 0.07f)
                    drawCircle(t(if (rnd.nextBoolean()) Color(0xFFC6CBD2) else Color(0xFF8E887C)), cr, p)
                }
            }
            Cut.GLASS -> {
                drawRect(Brush.radialGradient(listOf(t(Color(0xFF9BD86A)), t(Color(0xFF2F6E1E)), t(Color(0xFF173A0E))), c - Offset(r * 0.3f, r * 0.3f), r * 1.4f))
                repeat(40) {
                    val p = c + Offset((rnd.nextFloat() - 0.5f) * r * 2f, (rnd.nextFloat() - 0.5f) * r * 1.8f)
                    drawCircle(t(Color(0x55FFFFFF)), rnd.nextFloat() * 4f + 1f, p, style = Stroke(1f))
                }
                drawCircle(t(Color(0x44FFFFFF)), r * 0.35f, c - Offset(r * 0.35f, r * 0.3f))
            }
        }
        // polish sheen
        drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent), c - Offset(r, r), c + Offset(r, r * 0.2f)))
    }
    // fusion crust rim
    drawPath(slab, t(Color(0xFF1A1512)), style = Stroke(r * 0.06f))
}

/* ---------------- globe of origins ---------------- */

@Composable
fun GlobeView(items: List<Meteorite>, modifier: Modifier = Modifier, onOpen: (String) -> Unit) {
    val pal = LocalPalette.current
    val ctx = LocalContext.current
    var lon0 by remember { mutableStateOf(items.firstOrNull { it.lon != null }?.lon?.toFloat() ?: 20f) }
    var lat0 by remember { mutableStateOf(25f) }
    var zoom by remember { mutableStateOf(1f) }
    var touching by remember { mutableStateOf(false) }
    var land by remember { mutableStateOf<List<FloatArray>>(emptyList()) }
    var dots by remember { mutableStateOf(FloatArray(0)) }
    LaunchedEffect(Unit) {
        land = MetCatalog.land(ctx)
        val all = MetCatalog.all(ctx).filter { it.lat != null && it.lon != null }
        val step = max(1, all.size / 7000)
        dots = FloatArray((all.size / step + 1) * 2).also { a ->
            var j = 0
            for (i in all.indices step step) { a[j++] = all[i].lon!!.toFloat(); a[j++] = all[i].lat!!.toFloat() }
        }
    }
    // gentle auto-spin when idle
    LaunchedEffect(touching) {
        if (touching) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            lon0 -= (now - last) / 1e9f * 4f
            last = now
        }
    }
    val pins = items.filter { it.lat != null && it.lon != null }
    val pinsNow by rememberUpdatedState(pins)
    val textPaint = remember { Paint().apply { isAntiAlias = true; typeface = Typeface.DEFAULT_BOLD } }

    Canvas(
        modifier
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, z, _ ->
                    touching = true
                    zoom = (zoom * z).coerceIn(0.8f, 3.5f)
                    val rr = min(size.width, size.height) / 2f * 0.86f * zoom
                    lon0 -= pan.x / rr * 57.3f
                    lat0 = (lat0 + pan.y / rr * 57.3f).coerceIn(-80f, 80f)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onPress = { touching = true; tryAwaitRelease(); touching = false }) { pos ->
                    val rr = min(size.width, size.height) / 2f * 0.86f * zoom
                    val c = Offset(size.width / 2f, size.height / 2f)
                    var best: Meteorite? = null; var bd = 60f * density
                    for (m in pinsNow) {
                        val p = ortho(m.lon!!.toFloat(), m.lat!!.toFloat(), lon0, lat0, rr, c) ?: continue
                        val d = (p - pos).getDistance(); if (d < bd) { bd = d; best = m }
                    }
                    best?.let { onOpen(it.id) }
                }
            }
    ) {
        val c = center
        val rr = size.minDimension / 2f * 0.86f * zoom
        val ocean = if (pal.isRed) Color(0xFF140000) else pal.bg1
        drawCircle(Brush.radialGradient(listOf(pal.accent.copy(alpha = 0.35f), Color.Transparent), c, rr * 1.35f), rr * 1.35f, c)
        drawCircle(Brush.radialGradient(listOf(ocean.copy(alpha = 1f), pal.bg0), c - Offset(rr * 0.35f, rr * 0.4f), rr * 1.5f), rr, c)
        // graticule
        val grid = pal.accent.copy(alpha = 0.12f)
        for (lat in -60..60 step 30) {
            var prev: Offset? = null
            for (lon in -180..180 step 6) {
                val p = ortho(lon.toFloat(), lat.toFloat(), lon0, lat0, rr, c)
                if (p != null && prev != null) drawLine(grid, prev, p, 1f)
                prev = p
            }
        }
        for (lon in -180 until 180 step 30) {
            var prev: Offset? = null
            for (lat in -90..90 step 6) {
                val p = ortho(lon.toFloat(), lat.toFloat(), lon0, lat0, rr, c)
                if (p != null && prev != null) drawLine(grid, prev, p, 1f)
                prev = p
            }
        }
        // land
        val landFill = if (pal.isRed) Color(0xFF3A0A06) else pal.accent.copy(alpha = 0.16f)
        val landEdge = pal.accent.copy(alpha = 0.45f)
        for (ring in land) {
            val path = Path(); var any = false
            var i = 0
            while (i < ring.size) {
                val p = orthoClamp(ring[i], ring[i + 1], lon0, lat0, rr, c)
                if (p.second) any = true
                if (i == 0) path.moveTo(p.first.x, p.first.y) else path.lineTo(p.first.x, p.first.y)
                i += 2
            }
            if (!any) continue
            path.close()
            drawPath(path, landFill)
            drawPath(path, landEdge, style = Stroke(1f))
        }
        // all known finds, faint
        val dc = (if (pal.isRed) pal.accent else pal.text).copy(alpha = 0.22f)
        var i = 0
        while (i + 1 < dots.size) {
            val p = ortho(dots[i], dots[i + 1], lon0, lat0, rr, c)
            if (p != null) drawCircle(dc, 1.1f * density * 0.6f, p)
            i += 2
        }
        // limb light
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Transparent, pal.accent.copy(alpha = 0.25f)), c, rr), rr, c)
        // his specimens
        textPaint.textSize = 12f * density
        for (m in pins) {
            val p = ortho(m.lon!!.toFloat(), m.lat!!.toFloat(), lon0, lat0, rr, c) ?: continue
            drawCircle(Brush.radialGradient(listOf(pal.accent2, pal.accent2.copy(alpha = 0.3f), Color.Transparent), p, 16f * density), 16f * density, p)
            drawCircle(Color.White, 3.5f * density, p)
            textPaint.color = pal.text.toArgb()
            drawContext.canvas.nativeCanvas.drawText(m.name.ifBlank { "?" }, p.x + 10 * density, p.y - 8 * density, textPaint)
        }
    }
}

private fun ortho(lon: Float, lat: Float, lon0: Float, lat0: Float, r: Float, c: Offset): Offset? {
    val la = lat * DEGF; val lo = (lon - lon0) * DEGF; val la0 = lat0 * DEGF
    val cosc = sin(la0) * sin(la) + cos(la0) * cos(la) * cos(lo)
    if (cosc < 0f) return null
    return Offset(c.x + r * cos(la) * sin(lo), c.y - r * (cos(la0) * sin(la) - sin(la0) * cos(la) * cos(lo)))
}

/** Like ortho, but points on the far side are pushed to the edge (keeps polygons fillable). */
private fun orthoClamp(lon: Float, lat: Float, lon0: Float, lat0: Float, r: Float, c: Offset): Pair<Offset, Boolean> {
    val la = lat * DEGF; val lo = (lon - lon0) * DEGF; val la0 = lat0 * DEGF
    val cosc = sin(la0) * sin(la) + cos(la0) * cos(la) * cos(lo)
    val x = cos(la) * sin(lo)
    val y = cos(la0) * sin(la) - sin(la0) * cos(la) * cos(lo)
    if (cosc >= 0f) return Offset(c.x + r * x, c.y - r * y) to true
    val n = sqrt(x * x + y * y).coerceAtLeast(1e-4f)
    return Offset(c.x + r * x / n, c.y - r * y / n) to false
}

private const val DEGF = (PI / 180.0).toFloat()

/* ---------------- printable museum label with QR ---------------- */

fun makeLabel(ctx: Context, m: Meteorite, owner: String, photo: File?): File {
    val w = 1800; val h = 1000
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val cv = android.graphics.Canvas(bmp)
    val ink = 0xFF14122B.toInt(); val dim = 0xFF5D5A75.toInt(); val acc = 0xFF7A5CFF.toInt()
    cv.drawColor(0xFFFFFFFF.toInt())
    val disp = runCatching { ResourcesCompat.getFont(ctx, R.font.unbounded) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    val body = runCatching { ResourcesCompat.getFont(ctx, R.font.manrope) }.getOrNull() ?: Typeface.DEFAULT
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    // accent band
    p.color = acc; cv.drawRect(0f, 0f, 24f, h.toFloat(), p)
    var x = 90f
    // photo
    if (photo != null && photo.exists()) {
        val src = BitmapFactory.decodeFile(photo.path)
        if (src != null) {
            val side = min(src.width, src.height)
            val crop = Bitmap.createBitmap(src, (src.width - side) / 2, (src.height - side) / 2, side, side)
            val dst = RectF(90f, 120f, 90f + 520f, 120f + 520f)
            cv.drawBitmap(crop, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            x = 680f
        }
    }
    p.typeface = disp; p.color = ink; p.textSize = 92f
    cv.drawText(m.name.ifBlank { "Метеорит" }.take(22), x, 220f, p)
    p.typeface = body; p.textSize = 46f; p.color = acc
    cv.drawText(listOf(m.type, m.cls).filter { it.isNotBlank() }.distinct().joinToString(", "), x, 300f, p)
    p.color = ink; p.textSize = 42f
    var y = 400f
    fun line(label: String, value: String) {
        if (value.isBlank()) return
        p.color = dim; p.textSize = 32f; cv.drawText(label, x, y, p)
        p.color = ink; p.textSize = 44f; cv.drawText(value.take(40), x, y + 52f, p)
        y += 120f
    }
    line("Тегло", if (m.weight > 0) fmtWeight(m.weight) else "")
    line(if (m.fall) "Паднал" else "Намерен", listOf(m.origin, m.date).filter { it.isNotBlank() }.joinToString(", "))
    if (m.catMass > 0 && m.weight > 0) line("Цялата находка", fmtWeight(m.catMass))
    // QR
    val qrText = if (m.catName.isNotBlank()) MetCatalog.metBullUrl(m.catName) else "${m.name} — ${m.type} ${m.cls}".trim()
    val size = 360
    val matrix = QRCodeWriter().encode(qrText, BarcodeFormat.QR_CODE, size, size, mapOf(EncodeHintType.MARGIN to 1))
    val qx = w - size - 90; val qy = h - size - 120
    p.color = ink
    for (i in 0 until size) for (j in 0 until size) if (matrix.get(i, j)) cv.drawRect((qx + i).toFloat(), (qy + j).toFloat(), (qx + i + 1).toFloat(), (qy + j + 1).toFloat(), p)
    p.textSize = 28f; p.color = dim; p.typeface = body
    if (m.catName.isNotBlank()) cv.drawText("Метеоритен бюлетин", qx.toFloat(), (qy + size + 44).toFloat(), p)
    // footer
    p.color = dim; p.textSize = 32f
    cv.drawText(if (owner.isBlank()) "Колекция" else "Колекция на $owner", 90f, h - 70f, p)
    val dir = File(ctx.cacheDir, "labels").apply { mkdirs() }
    val f = File(dir, "etiket-" + m.id.take(8) + ".png")
    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return f
}

fun shareFile(ctx: Context, f: File, mime: String, title: String) {
    val uri = FileProvider.getUriForFile(ctx, "bg.ivo.observatoria.files", f)
    val i = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(i, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
