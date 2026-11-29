package jp.local.personality

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Render the complete stored conversation, not just the visible scroll window.
 * A page bitmap is allocated at a time. Very long messages are split at line boundaries.
 * No memory metadata, prompts or personality state is exported.
 */
object ChatImageExport {
    data class Message(val user:Boolean,val text:String,val time:Long)
    private const val WIDTH=960
    private const val HEIGHT=2000
    private const val MARGIN=44
    private const val BUBBLE_WIDTH=800
    private const val PADDING=24
    private const val BODY_WIDTH=BUBBLE_WIDTH-PADDING*2
    private const val BOTTOM=HEIGHT-54
    private val bg=Color.rgb(16,20,27)
    private val panel=Color.rgb(27,34,45)
    private val userBg=Color.rgb(37,70,84)
    private val ink=Color.rgb(230,237,244)
    private val muted=Color.rgb(162,176,194)
    private val accent=Color.rgb(155,201,192)

    fun save(ctx:Context,messages:List<Message>,name:String):List<Uri> {
        require(messages.isNotEmpty()) { "会話がありません" }
        val resolver=ctx.contentResolver
        val uris=mutableListOf<Uri>()
        val batch=SimpleDateFormat("yyyyMMdd_HHmmss_SSS",Locale.US).format(Date())
        val timestamp=SimpleDateFormat("yyyy/MM/dd HH:mm:ss",Locale.JAPAN)
        val paint=Paint(Paint.ANTI_ALIAS_FLAG)
        val body=TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color=ink; textSize=34f; typeface=Typeface.create("sans-serif",Typeface.NORMAL)
        }
        var bitmap:Bitmap?=null
        var canvas:Canvas?=null
        var page=0
        var y=0
        fun text(c:Canvas,value:String,x:Float,baseline:Float,size:Float,color:Int,bold:Boolean=false) {
            paint.color=color; paint.textSize=size
            paint.typeface=Typeface.create("sans-serif",if(bold) Typeface.BOLD else Typeface.NORMAL)
            c.drawText(value,x,baseline,paint)
        }
        fun newPage() {
            page++
            val b=Bitmap.createBitmap(WIDTH,HEIGHT,Bitmap.Config.ARGB_8888)
            bitmap=b
            val c=Canvas(b); canvas=c
            c.drawColor(bg)
            text(c,"会話記録",MARGIN.toFloat(),63f,36f,ink,true)
            text(c,"個体 0001  •  "+messages.size+" 件  /  "+page+" ページ",MARGIN.toFloat(),103f,24f,accent)
            paint.color=Color.rgb(48,60,77)
            c.drawRect(MARGIN.toFloat(),122f,(WIDTH-MARGIN).toFloat(),124f,paint)
            y=150
        }
        fun savePage() {
            val b=checkNotNull(bitmap)
            val c=checkNotNull(canvas)
            val h=(y+48).coerceIn(220,HEIGHT)
            text(c,"Page "+page,MARGIN.toFloat(),(h-16).toFloat(),22f,muted)
            val values=ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME,"conversation_"+batch+"_"+page.toString().padStart(4,'0')+".png")
                put(MediaStore.Images.Media.MIME_TYPE,"image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/PersonalityAI")
                put(MediaStore.Images.Media.IS_PENDING,1)
            }
            val uri=resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values) ?: error("画像の保存先を作成できません")
            uris.add(uri)
            val cropped=if(h==HEIGHT) b else Bitmap.createBitmap(b,0,0,WIDTH,h)
            try {
                resolver.openOutputStream(uri,"w")?.use { output ->
                    check(cropped.compress(Bitmap.CompressFormat.PNG,100,output)) { "PNGの書き込みに失敗しました" }
                } ?: error("画像ファイルを開けません")
                val complete=ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING,0) }
                check(resolver.update(uri,complete,null,null)>0) { "画像を公開できません" }
            } finally {
                if(cropped!==b) cropped.recycle()
                b.recycle(); bitmap=null; canvas=null
            }
        }
        try {
            newPage()
            messages.forEachIndexed { index,msg ->
                val layout=StaticLayout.Builder.obtain(msg.text,0,msg.text.length,body,BODY_WIDTH)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(true)
                    .setLineSpacing(7f,1f).setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE).build()
                var line=0
                while(line<layout.lineCount) {
                    // Leave room for the sender label, padding and at least one line.
                    val top=layout.getLineTop(line)
                    val oneLine=layout.getLineBottom(line)-top
                    if(y+40+PADDING*2+oneLine+22>BOTTOM) { savePage(); newPage() }
                    var end=line+1
                    while(end<layout.lineCount && y+40+PADDING*2+layout.getLineBottom(end)-top+22<=BOTTOM) end++
                    val bodyHeight=layout.getLineBottom(end-1)-top
                    val x=if(msg.user) WIDTH-MARGIN-BUBBLE_WIDTH else MARGIN
                    val c=checkNotNull(canvas)
                    val author=if(msg.user) "あなた" else name.take(24)
                    val suffix=if(line==0) "" else "（続き）"
                    text(c,"#"+(index+1)+"  "+author+suffix,x.toFloat(),(y+27).toFloat(),23f,muted)
                    val time=timestamp.format(Date(msg.time))
                    paint.textSize=20f; paint.typeface=Typeface.DEFAULT
                    val tw=paint.measureText(time)
                    text(c,time,(x+BUBBLE_WIDTH-tw).coerceAtLeast(x.toFloat()),(y+27).toFloat(),20f,muted)
                    val boxTop=y+40
                    val boxBottom=boxTop+PADDING*2+bodyHeight
                    paint.color=if(msg.user) userBg else panel
                    c.drawRoundRect(RectF(x.toFloat(),boxTop.toFloat(),(x+BUBBLE_WIDTH).toFloat(),boxBottom.toFloat()),24f,24f,paint)
                    val bodyX=x+PADDING
                    val bodyY=boxTop+PADDING
                    c.save()
                    c.clipRect(bodyX,bodyY,bodyX+BODY_WIDTH,bodyY+bodyHeight)
                    c.translate(bodyX.toFloat(),(bodyY-top).toFloat())
                    layout.draw(c)
                    c.restore()
                    y=boxBottom+22
                    line=end
                }
            }
            savePage()
            return uris.toList()
        } catch(e:Throwable) {
            bitmap?.recycle()
            // Avoid leaving a partial conversation if export fails.
            uris.forEach { uri -> try { resolver.delete(uri,null,null) } catch(_:Exception) {} }
            if(e is OutOfMemoryError) throw IllegalStateException("画像を作るためのメモリが不足しました",e)
            throw e
        }
    }
}
