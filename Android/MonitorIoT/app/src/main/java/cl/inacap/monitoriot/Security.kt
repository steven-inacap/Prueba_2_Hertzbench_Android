package cl.inacap.monitoriot
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
object Security {
    fun hmac(message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(Config.HMAC_SECRET.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(message.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
    fun checksum(prefix: String): String {
        val x = prefix.toByteArray(Charsets.UTF_8).fold(0) { a, b -> a xor (b.toInt() and 255) }
        return "%02X".format(x)
    }
}
