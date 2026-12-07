package cl.inacap.monitoriot
import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.ViewGroup
import android.widget.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var db: ReadingDb
    private val api = HttpBoardClient()
    private lateinit var status: TextView
    private lateinit var temp: TextView
    private lateinit var state: TextView
    private lateinit var threshold: EditText
    private lateinit var history: TextView
    private var counter = System.currentTimeMillis()
    private val pending = ArrayDeque<String>()

    private fun column() = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(24,24,24,24) }
    private fun label(s:String, size:Float=16f) = TextView(this).apply { text=s; textSize=size; setPadding(0,8,0,8) }
    private fun btn(s:String, f:()->Unit) = Button(this).apply { text=s; setOnClickListener { f() } }

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); db=ReadingDb(this); login() }
    private fun login() {
        val l=column(); l.addView(label("MonitorIoT · EVA2",24f)); l.addView(label("Usuario demo: demo / demo123"))
        val u=EditText(this).apply { hint="Usuario"; setText("demo") }
        val p=EditText(this).apply { hint="Contraseña"; setText("demo123"); inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD }
        val msg=label(""); l.addView(u); l.addView(p); l.addView(msg)
        l.addView(btn("Iniciar sesión") { if(u.text.toString()==Config.DEMO_USER && p.text.toString()==Config.DEMO_PASSWORD) dashboard() else msg.text="Credenciales incorrectas" })
        setContentView(ScrollView(this).apply { addView(l) })
    }
    private fun dashboard() {
        val l=column(); l.addView(label("Panel de control",23f))
        status=label("Estado: desconectado"); temp=label("Temperatura: -- °C",20f); state=label("Actuador: --")
        l.addView(status); l.addView(temp); l.addView(state)
        l.addView(btn("Consultar lectura") { poll() })
        l.addView(label("Umbral permitido: 10–60 °C"))
        threshold=EditText(this).apply { hint="Ej. 30"; inputType=InputType.TYPE_CLASS_NUMBER }
        l.addView(threshold)
        l.addView(btn("Guardar umbral") { val v=threshold.text.toString().toIntOrNull(); if(v==null || v !in 10..60) status.text="Umbral inválido" else send("UMBRAL:$v") })
        l.addView(btn("Actuador ON") { send("ACT:ON") }); l.addView(btn("Actuador OFF") { send("ACT:OFF") }); l.addView(btn("Modo AUTO") { send("ACT:AUTO") })
        l.addView(btn("Reintentar pendientes") { retry() }); l.addView(btn("Actualizar historial") { refresh() })
        l.addView(label("Historial SQLite",18f)); history=label("Sin datos"); l.addView(history)
        l.addView(btn("Cerrar sesión") { login() })
        setContentView(ScrollView(this).apply { addView(l) }); poll(); refresh()
    }
    private fun poll() {
        status.text="Consultando ESP32…"
        io.execute { try { val r=api.read(); db.insert(r); ui.post { temp.text="Temperatura: %.1f °C".format(r.temperature); state.text="Actuador: ${if(r.actuatorOn) "ON" else "OFF"} · umbral ${r.threshold} °C"; status.text="Conectado"; refresh() } }
            catch(e:Exception) { ui.post { status.text="Error de lectura: ${e.message}" } } }
    }
    private fun send(action:String) {
        status.text="Enviando $action…"
        io.execute { try { val (code,body)=api.command(action,++counter); if(code!=200) error("HTTP $code $body"); ui.post { status.text="ACK: $body"; poll() } }
            catch(e:Exception) { synchronized(pending) { pending.addLast(action) }; ui.post { status.text="Comando en cola: $action (${e.message})" } } }
    }
    private fun retry() {
        val a=synchronized(pending) { if(pending.isEmpty()) null else pending.removeFirst() }
        if(a==null) status.text="No hay comandos pendientes" else send(a)
    }
    private fun refresh() {
        if(!::history.isInitialized) return
        val f=SimpleDateFormat("dd/MM HH:mm:ss",Locale.getDefault())
        history.text=db.latest().joinToString("\n") { "${f.format(Date(it.timestamp))} · %.1f°C · umbral %d · %s".format(it.temperature,it.threshold,if(it.actuatorOn) "ON" else "OFF") }.ifBlank { "Sin datos" }
    }
    override fun onDestroy() { io.shutdown(); if(::db.isInitialized) db.close(); super.onDestroy() }
}
