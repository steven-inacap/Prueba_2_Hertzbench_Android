package cl.inacap.monitoriot
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
class HttpBoardClient {
    private fun get(path: String): Pair<Int,String> {
        val c = URL(Config.BOARD_BASE_URL.trimEnd('/') + path).openConnection() as HttpURLConnection
        c.requestMethod = "GET"; c.connectTimeout = 4000; c.readTimeout = 4000
        return try {
            val code = c.responseCode
            val stream = if(code in 200..299) c.inputStream else c.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally { c.disconnect() }
    }
    fun read(): Reading {
        val (code,body) = get("/lectura")
        check(code == 200) { "HTTP $code: $body" }
        val p = body.trim().split(';')
        require(p.size == 5 && p[0] == "LEC") { "Formato de lectura incorrecto: $body" }
        val prefix = p.take(4).joinToString(";")
        require(Security.checksum(prefix).equals(p[4],true)) { "Checksum inválido" }
        return Reading(p[1].toFloat(),p[2].toInt(),p[3]=="ON")
    }
    fun command(action: String, n: Long): Pair<Int,String> {
        val sig = Security.hmac("CMD;$action;$n")
        return get("/cmd?accion=${URLEncoder.encode(action,"UTF-8")}&n=$n&sig=$sig")
    }
}
