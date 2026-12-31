package com.sa.kadraj

import android.graphics.*

data class Look(
    val name: String, val sat: Float, val con: Float, val warm: Float, val teal: Float,
    val fade: Float, val vignette: Float, val grain: Float, val ratio: Float, val ev: Float, val tip: String
) {
    fun matrix(): ColorMatrix {
        val r = (1 + warm) * con
        val b = (1 - warm) * con
        val base = 128 * (1 - con) + fade * 255
        return ColorMatrix().apply {
            setSaturation(sat)
            postConcat(ColorMatrix(floatArrayOf(
                r, 0f, 0f, 0f, base - teal * 25,
                0f, con, 0f, 0f, base,
                0f, 0f, b, 0f, base + teal * 25,
                0f, 0f, 0f, 1f, 0f)))
        }
    }
}

val LOOKS = listOf(
    Look("Yalın", 1f, 1.05f, 0f, 0f, 0f, .2f, 0f, .75f, 0f, "Konuyu üçte bir çizgisine yerleştir."),
    Look("Blade Runner", .9f, 1.2f, -.03f, .8f, 0f, .5f, .15f, 2.39f, -.7f, "Gece neon ışığını yandan al."),
    Look("Blade Runner 2049", .8f, 1.1f, .18f, 0f, .03f, .3f, .08f, 2.39f, -.3f, "Sisli havada tek bir siluet bırak."),
    Look("Grand Budapest", 1.15f, .92f, .07f, 0f, .08f, .15f, .05f, 1.37f, .3f, "Tam ortala, simetri kur."),
    Look("Amélie", 1.25f, 1.1f, .1f, .2f, 0f, .35f, .08f, 1.85f, 0f, "Kırmızı bir ayrıntı ara."),
    Look("The Matrix", .55f, 1.2f, -.08f, .1f, 0f, .4f, .12f, 2.39f, -.5f, "Sert çizgiler ve koridorlar kullan."),
    Look("In the Mood for Love", 1.2f, 1.12f, .12f, 0f, .02f, .55f, .2f, 1.66f, -.5f, "Kapı veya pencere arasından çek."),
    Look("Fury Road", 1.35f, 1.25f, .08f, 1f, 0f, .25f, .08f, 2.39f, 0f, "Konuyu merkeze al, ufku sade tut."),
    Look("The Godfather", .8f, 1.18f, .14f, 0f, 0f, .65f, .2f, 1.85f, -1f, "Tepeden tek ışık, gözler gölgede."),
    Look("Barry Lyndon", .85f, .95f, .12f, 0f, .05f, .4f, .15f, 1.66f, -.3f, "Mum veya pencere ışığı kullan."),
    Look("2001", .95f, 1.2f, -.04f, 0f, 0f, .15f, .05f, 2.2f, 0f, "Tek kaçış noktalı simetri kur."),
    Look("Stalker", .25f, .95f, .14f, 0f, .06f, .45f, .3f, 1.37f, -.3f, "Dokulu yüzeyler, durgun su ara."),
    Look("Paris, Texas", 1.2f, 1.12f, .04f, .5f, 0f, .25f, .15f, 1.66f, 0f, "Geniş boşlukta kırmızı bir nokta."),
    Look("Apocalypse Now", 1.1f, 1.22f, .2f, .3f, 0f, .5f, .2f, 2.39f, -.7f, "Gün batımında ters ışıkla çek."),
    Look("Schindler's List", 0f, 1.25f, 0f, 0f, .02f, .4f, .25f, 1.85f, -.3f, "Yan ışıkla güçlü gölge kur."),
    Look("Se7en", .55f, 1.35f, .05f, .3f, 0f, .6f, .25f, 2.39f, -1f, "Yağmur ve loş iç mekân dene."),
    Look("Her", 1.05f, .9f, .12f, 0f, .09f, .15f, .03f, 1.85f, .5f, "Yumuşak pencere ışığında yakın çek."),
    Look("Moonlight", 1.15f, 1.15f, -.12f, .4f, 0f, .35f, .1f, 2.39f, -.5f, "Ciltte mavi akşam ışığı yakala."),
    Look("La La Land", 1.35f, 1.1f, -.02f, .4f, .02f, .2f, .05f, 2.55f, -.3f, "Mor alacakaranlıkta boy planı al."),
    Look("Dune", .7f, 1.08f, .16f, 0f, .04f, .25f, .1f, 2.39f, 0f, "Küçük figür, büyük boşluk."),
    Look("Bir Zamanlar Anadolu'da", .85f, 1.2f, .15f, .4f, 0f, .55f, .18f, 2.39f, -1f, "Gece far ışığıyla aydınlat.")
)

fun render(src: Bitmap, rotation: Int, look: Look): Bitmap {
    val upright = Bitmap.createBitmap(src, 0, 0, src.width, src.height,
        Matrix().apply { postRotate(rotation.toFloat()) }, true)
    val w = minOf(upright.width, (upright.height * look.ratio).toInt())
    val h = minOf(upright.height, (w / look.ratio).toInt())
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(look.matrix()) }
    canvas.drawBitmap(upright, (w - upright.width) / 2f, (h - upright.height) / 2f, paint)

    val edge = Color.argb((look.vignette * 220).toInt(), 0, 0, 0)
    val shade = Paint().apply {
        shader = RadialGradient(w / 2f, h / 2f, maxOf(w, h) * .65f,
            intArrayOf(0, 0, edge), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), shade)

    if (look.grain > 0) {
        val random = java.util.Random()
        val pixels = IntArray(256 * 256) { val v = random.nextInt(256); Color.rgb(v, v, v) }
        val noise = Bitmap.createBitmap(pixels, 256, 256, Bitmap.Config.ARGB_8888)
        val tile = BitmapShader(noise, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        val scale = maxOf(1f, w / 1500f)
        tile.setLocalMatrix(Matrix().apply { setScale(scale, scale) })
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = tile
            blendMode = BlendMode.OVERLAY
            alpha = (look.grain * 255).toInt()
        })
    }
    return out
}
