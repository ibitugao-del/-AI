package jp.local.personality

import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

/**
 * A memory is the original utterance; AI metadata is explicitly unverified.
 * Metadata is stored alongside its source in the same atomic history file.
 */
class MemoryBook(private val history: JSONArray) {
    companion object {
        private val categories=setOf("user_statement","user_preference","question","uncertain")
        fun parse(raw:String):JSONObject {
            val start=raw.indexOf('{'); val end=raw.lastIndexOf('}')
            require(start>=0 && end>start) { "JSONが生成されませんでした" }
            val j=JSONObject(raw.substring(start,end+1))
            val category=j.getString("category")
            val importance=j.getInt("importance")
            val note=j.getString("note").trim()
            require(category in categories && importance in 1..5 && note.isNotBlank() && note.length<=300) { "分類結果が形式に合いません" }
            return JSONObject().put("category",category).put("importance",importance).put("note",note)
        }
        fun validateMetadata(entry:JSONObject) {
            if(entry.has("memory")) {
                require(entry.getString("role")=="user")
                entry.put("memory",parse(entry.getJSONObject("memory").toString()))
            }
        }
    }
    fun pending():Int? = (0 until history.length()).firstOrNull {
        val e=history.getJSONObject(it)
        e.optString("role")=="user" && !e.has("memory")
    }
    fun reflectionPending():Int? = (1 until history.length()).firstOrNull { i ->
        val e=history.getJSONObject(i)
        e.optString("role")=="assistant" && history.getJSONObject(i-1).optString("role")=="user" && !e.has("reflection")
    }
    fun reflectionCount():Int = (0 until history.length()).count { history.getJSONObject(it).has("reflection") }
    fun name():String? {
        for(i in 0 until history.length()) {
            val n=history.getJSONObject(i).optJSONObject("reflection")?.optString("name").orEmpty()
            if(n.isNotBlank()) return n
        }
        return null
    }
    fun personaContext():JSONObject {
        val notes=JSONArray()
        var remaining=1200
        for(i in history.length()-1 downTo 0) {
            val r=history.getJSONObject(i).optJSONObject("reflection") ?: continue
            val item=JSONObject().put("experience",r.optInt("source")).put("interest",r.optString("interest")).put("value",r.optString("value")).put("insight",r.optString("insight"))
            if(item.optString("interest").isBlank() && item.optString("value").isBlank() && item.optString("insight").isBlank()) continue
            val length=item.toString().length
            if(length>remaining || notes.length()>=8) break
            notes.put(item); remaining-=length
        }
        return JSONObject().put("name",name() ?: JSONObject.NULL).put("tentativeReflectionsNewestFirst",notes)
    }
    private fun grams(s:String):Set<String> {
        val normal=s.lowercase().replace(Regex("[\\p{P}\\p{Z}\\s]"),"")
        return if(normal.length<2) setOf(normal).filter { it.isNotBlank() }.toSet()
        else (0 until normal.length-1).map { normal.substring(it,it+2) }.toSet()
    }
    private fun score(q:String,e:JSONObject):Int {
        val query=grams(q)
        val original=e.optString("text")
        if(query.isEmpty()) return 0
        val overlap=query.intersect(grams(original)).size
        return if(overlap==0) 0 else overlap*10+(e.optJSONObject("memory")?.optInt("importance",1)?:1)
    }
    fun recall(q:String,before:Int):JSONArray {
        val result=JSONArray()
        var remaining=1200
        val candidates=(0 until before.coerceIn(0,history.length())).map { i -> history.getJSONObject(i) }
            .filter { it.optString("role")=="user" && score(q,it)>0 }
            .sortedByDescending { score(q,it) }
        for(e in candidates.take(4)) {
            val text=e.optString("text")
            if(remaining<80) break
            val quoted=text.take(remaining)
            result.put(JSONObject().put("role","user").put("original",quoted).put("truncated",quoted.length!=text.length).put("time",e.optLong("time")))
            remaining-=quoted.length
        }
        return result
    }
    fun render(q:String):String=buildString {
        val users=(0 until history.length()).map { history.getJSONObject(it) }.filter { it.optString("role")=="user" }
        val done=users.count { it.has("memory") }
        append("【経験記憶】\n").append(users.size).append("件・整理済み ").append(done).append("件\n")
        append("原文は発言記録であり、確認済み事実ではありません。\n\n")
        val shown=if(q.isBlank()) users.asReversed() else users.filter { score(q,it)>0 }.sortedByDescending { score(q,it) }
        if(shown.isEmpty()) append("該当する記憶はありません。\n")
        for(e in shown) {
            append(DateFormat.getDateTimeInstance().format(Date(e.optLong("time")))).append("\n")
            append("ユーザー発言：").append(e.optString("text")).append("\n")
            val m=e.optJSONObject("memory")
            if(m==null) append("未整理\n") else {
                val category=when(m.optString("category")) {
                    "user_statement" -> "発言・意見"
                    "user_preference" -> "好み（本人発言）"
                    "question" -> "質問"
                    else -> "不明"
                }
                append("AI分類：").append(category).append(" / 重要度 ").append(m.optInt("importance")).append("/5\n")
                append("AI整理メモ（未検証）：").append(m.optString("note")).append("\n")
            }
            append("\n")
        }
    }
}
