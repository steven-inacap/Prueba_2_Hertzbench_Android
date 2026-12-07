package cl.inacap.monitoriot
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
class ReadingDb(c: Context) : SQLiteOpenHelper(c, "monitor_iot.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE readings(id INTEGER PRIMARY KEY AUTOINCREMENT, temperature REAL NOT NULL, threshold INTEGER NOT NULL, actuator_on INTEGER NOT NULL, created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun insert(r: Reading) {
        val v = ContentValues().apply { put("temperature",r.temperature); put("threshold",r.threshold); put("actuator_on",if(r.actuatorOn) 1 else 0); put("created_at",r.timestamp) }
        writableDatabase.insert("readings", null, v)
    }
    fun latest(): List<Reading> {
        val out = mutableListOf<Reading>()
        readableDatabase.rawQuery("SELECT temperature,threshold,actuator_on,created_at FROM readings ORDER BY id DESC LIMIT 30", null).use { c ->
            while(c.moveToNext()) out += Reading(c.getFloat(0),c.getInt(1),c.getInt(2)==1,c.getLong(3))
        }
        return out
    }
}
