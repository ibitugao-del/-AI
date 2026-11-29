package jp.local.personality
import org.json.JSONObject
import org.json.JSONArray

/** Derived, tentative interpretations, attached to the source turn. */
object Reflection {
    fun parse(raw:String,source:Int,canName:Boolean):JSONObject {
        val a=raw.indexOf('{'); val b=raw.lastIndexOf('}')
        require(a>=0 && b>a) { "内省のJSONが生成されませんでした" }
        val j=JSONObject(raw.substring(a,b+1))
        fun field(key:String,max:Int):String {
            val value=j.getString(key).trim()
            require(value.length<=max) { "内省の項目が長すぎます: "+key }
            return value
        }
        val name=if(canName) field("name",24) else ""
        val reason=if(name.isNotBlank()) field("nameReason",180) else ""
        require(name.isBlank() || (reason.isNotBlank() && name.none { it.isISOControl() } && name!="名称未定"))
        return JSONObject().put("source",source).put("insight",field("insight",240)).put("interest",field("interest",120)).put("value",field("value",120)).put("name",name).put("nameReason",reason)
    }
    fun validate(entry:JSONObject,index:Int,history:JSONArray) {
        if(!entry.has("reflection")) return
        require(index>0 && entry.getString("role")=="assistant" && history.getJSONObject(index-1).getString("role")=="user")
        val obj=entry.getJSONObject("reflection")
        require(obj.getInt("source")==index-1)
        entry.put("reflection",parse(obj.toString(),index-1,true))
    }
}
