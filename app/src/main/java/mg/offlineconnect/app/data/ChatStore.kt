package mg.offlineconnect.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

// status: 0 = miandry, 1 = lasa, 2 = voaray
data class Message(val id: String, val peer: String, val mine: Boolean, val text: String, val status: Int)

class ChatStore(context: Context) : SQLiteOpenHelper(context, "chat.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE msg(id TEXT, peer TEXT, mine INTEGER, body TEXT, status INTEGER, time INTEGER, PRIMARY KEY(id, peer, mine))")
        db.execSQL("CREATE TABLE contact(peer TEXT PRIMARY KEY, name TEXT)")
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {}

    fun add(m: Message) {
        val v = ContentValues().apply {
            put("id", m.id); put("peer", m.peer); put("mine", if (m.mine) 1 else 0)
            put("body", m.text); put("status", m.status); put("time", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("msg", null, v, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun status(id: String, peer: String, status: Int) {
        val v = ContentValues().apply { put("status", status) }
        writableDatabase.update("msg", v, "id=? AND peer=? AND mine=1 AND status<?",
            arrayOf(id, peer, status.toString()))
    }

    fun messages(peer: String): List<Message> =
        readableDatabase.rawQuery("SELECT id,mine,body,status FROM msg WHERE peer=? ORDER BY time", arrayOf(peer)).use {
            buildList { while (it.moveToNext()) add(Message(it.getString(0), peer, it.getInt(1) == 1, it.getString(2), it.getInt(3))) }
        }

    fun saveContact(peer: String, name: String) {
        val v = ContentValues().apply { put("peer", peer); put("name", name) }
        writableDatabase.insertWithOnConflict("contact", null, v, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun contacts(): Map<String, String> =
        readableDatabase.rawQuery("SELECT peer,name FROM contact ORDER BY name", null).use {
            buildMap { while (it.moveToNext()) put(it.getString(0), it.getString(1)) }
        }
}
