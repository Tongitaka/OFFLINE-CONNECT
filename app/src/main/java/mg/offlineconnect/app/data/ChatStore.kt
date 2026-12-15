package mg.offlineconnect.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

// status: 0 = miandry, 1 = lasa, 2 = voaray
data class Message(
    val id: String, val peer: String, val mine: Boolean, val text: String, val status: Int,
    val sender: String = ""
)

data class LastMsg(val text: String, val mine: Boolean, val time: Long)

data class Group(val id: String, val name: String, val members: List<String>, val owner: String = "", val rev: Int = 0)

class ChatStore(context: Context) : SQLiteOpenHelper(context, "chat.db", null, 4) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE msg(id TEXT, peer TEXT, mine INTEGER, body TEXT, status INTEGER, time INTEGER, PRIMARY KEY(id, peer, mine))")
        db.execSQL("CREATE TABLE contact(peer TEXT PRIMARY KEY, name TEXT)")
        onUpgrade(db, 1, 4)
    }
    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        if (old < 2) {
            db.execSQL("CREATE TABLE IF NOT EXISTS key(peer TEXT PRIMARY KEY, enc TEXT, sig TEXT)")
            db.execSQL("CREATE TABLE IF NOT EXISTS pkt(id TEXT PRIMARY KEY, body TEXT, time INTEGER)")
        }
        if (old < 3) {
            db.execSQL("ALTER TABLE msg ADD COLUMN sender TEXT")
            db.execSQL("CREATE TABLE IF NOT EXISTS grp(id TEXT PRIMARY KEY, name TEXT, members TEXT)")
        }
        if (old < 4) {
            db.execSQL("ALTER TABLE grp ADD COLUMN owner TEXT DEFAULT ''")
            db.execSQL("ALTER TABLE grp ADD COLUMN rev INTEGER DEFAULT 0")
        }
    }

    fun saveGroup(g: Group) {
        val v = ContentValues().apply {
            put("id", g.id); put("name", g.name); put("members", g.members.joinToString(","))
            put("owner", g.owner); put("rev", g.rev)
        }
        // IGNORE: tsy azon'ny mpikambana iray manova ny vondrona efa hita
        writableDatabase.insertWithOnConflict("grp", null, v, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun groups(): List<Group> =
        readableDatabase.rawQuery("SELECT id,name,members,owner,rev FROM grp ORDER BY name", null).use {
            buildList { while (it.moveToNext()) add(Group(it.getString(0), it.getString(1), it.getString(2).split(",").filter { m -> m.isNotEmpty() }, it.getString(3) ?: "", it.getInt(4))) }
        }

    fun group(id: String): Group? = groups().firstOrNull { it.id == id }

    /** Ny tompony ihany no afaka manova, ary rev vaovao ihany no ekena. */
    fun updateGroup(g: Group) {
        val v = ContentValues().apply {
            put("name", g.name); put("members", g.members.joinToString(",")); put("rev", g.rev)
        }
        writableDatabase.update("grp", v, "id=? AND owner=? AND rev<?", arrayOf(g.id, g.owner, g.rev.toString()))
    }

    fun deleteGroup(id: String) {
        writableDatabase.delete("grp", "id=?", arrayOf(id))
        writableDatabase.delete("msg", "peer=?", arrayOf("g:$id"))
    }

    fun saveKeys(peer: String, enc: String, sig: String) {
        val v = ContentValues().apply { put("peer", peer); put("enc", enc); put("sig", sig) }
        writableDatabase.insertWithOnConflict("key", null, v, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun keys(peer: String): Pair<String, String>? =
        readableDatabase.rawQuery("SELECT enc,sig FROM key WHERE peer=?", arrayOf(peer)).use {
            if (it.moveToFirst()) it.getString(0) to it.getString(1) else null
        }

    // false = efa hita (tsy averina: misoroka loop sy duplicata)
    fun keep(id: String, body: String): Boolean {
        val v = ContentValues().apply { put("id", id); put("body", body); put("time", System.currentTimeMillis()) }
        return writableDatabase.insertWithOnConflict("pkt", null, v, SQLiteDatabase.CONFLICT_IGNORE) != -1L
    }

    fun done(id: String) {
        keep(id, "")
        writableDatabase.update("pkt", ContentValues().apply { put("body", "") }, "id=?", arrayOf(id))
    }

    fun waiting(): List<String> {
        val limit = System.currentTimeMillis() - 86_400_000L
        return readableDatabase.rawQuery(
            "SELECT body FROM pkt WHERE body<>'' AND time>$limit ORDER BY time DESC LIMIT 200", null
        ).use { buildList { while (it.moveToNext()) add(it.getString(0)) } }
    }

    fun last(peer: String): LastMsg? =
        readableDatabase.rawQuery("SELECT body,mine,time FROM msg WHERE peer=? ORDER BY time DESC LIMIT 1", arrayOf(peer)).use {
            if (it.moveToFirst()) LastMsg(it.getString(0), it.getInt(1) == 1, it.getLong(2)) else null
        }

    fun unread(peer: String, since: Long): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM msg WHERE peer=? AND mine=0 AND time>$since", arrayOf(peer)).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }

    fun add(m: Message) {
        val v = ContentValues().apply {
            put("id", m.id); put("peer", m.peer); put("mine", if (m.mine) 1 else 0)
            put("body", m.text); put("status", m.status); put("time", System.currentTimeMillis())
            put("sender", m.sender)
        }
        writableDatabase.insertWithOnConflict("msg", null, v, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun status(id: String, peer: String, status: Int) {
        val v = ContentValues().apply { put("status", status) }
        writableDatabase.update("msg", v, "id=? AND peer=? AND mine=1 AND status<?",
            arrayOf(id, peer, status.toString()))
    }

    fun messages(peer: String): List<Message> =
        readableDatabase.rawQuery("SELECT id,mine,body,status,sender FROM msg WHERE peer=? ORDER BY time", arrayOf(peer)).use {
            buildList { while (it.moveToNext()) add(Message(it.getString(0), peer, it.getInt(1) == 1, it.getString(2), it.getInt(3), it.getString(4) ?: "")) }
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
