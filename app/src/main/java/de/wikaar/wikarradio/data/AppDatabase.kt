package de.wikaar.wikarradio.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_stations")
data class FavoriteStation(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val tags: String,
    val streamUrl: String,
    val favicon: String,
    @ColumnInfo(defaultValue = "") val countryCode: String = "",
    @ColumnInfo(defaultValue = "") val state: String = "",
    @ColumnInfo(defaultValue = "0") val bitrate: Int = 0,
    @ColumnInfo(defaultValue = "") val codec: String = "",
    @ColumnInfo(defaultValue = "0") val position: Int = 0,
    @ColumnInfo(defaultValue = "") val homepage: String = "",
    @ColumnInfo(defaultValue = "0") val hls: Boolean = false
) {
    fun toRadioStation() = RadioStation(id, name, country, tags, streamUrl, favicon, countryCode, state, bitrate, codec, homepage, hls)

    companion object {
        fun from(s: RadioStation, position: Int = 0) = FavoriteStation(
            s.id, s.name, s.country, s.tags, s.streamUrl, s.favicon, s.countryCode, s.state, s.bitrate, s.codec, position, s.homepage, s.hls
        )
    }
}

@Entity(tableName = "recent_stations")
data class RecentStation(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val tags: String,
    val streamUrl: String,
    val favicon: String,
    val countryCode: String,
    val state: String,
    val bitrate: Int,
    val codec: String,
    val playedAt: Long,
    @ColumnInfo(defaultValue = "") val homepage: String = "",
    @ColumnInfo(defaultValue = "0") val hls: Boolean = false
) {
    fun toRadioStation() = RadioStation(id, name, country, tags, streamUrl, favicon, countryCode, state, bitrate, codec, homepage, hls)

    companion object {
        fun from(s: RadioStation, playedAt: Long) = RecentStation(
            s.id, s.name, s.country, s.tags, s.streamUrl, s.favicon, s.countryCode, s.state, s.bitrate, s.codec, playedAt, s.homepage, s.hls
        )
    }
}

@Dao
abstract class StationDao {
    @Query("SELECT * FROM favorite_stations ORDER BY position, name COLLATE NOCASE")
    abstract fun observeFavorites(): Flow<List<FavoriteStation>>

    @Query("SELECT * FROM favorite_stations ORDER BY position, name COLLATE NOCASE")
    abstract suspend fun favorites(): List<FavoriteStation>

    @Query("SELECT MAX(position) FROM favorite_stations")
    abstract suspend fun maxPosition(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertFavorite(station: FavoriteStation)

    @Query("DELETE FROM favorite_stations WHERE id = :id")
    abstract suspend fun removeFavorite(id: String)

    @Update
    abstract suspend fun updateFavorites(stations: List<FavoriteStation>)

    /** New favorites go to the end of the user's order. */
    @Transaction
    open suspend fun addFavorite(station: RadioStation) {
        insertFavorite(FavoriteStation.from(station, (maxPosition() ?: -1) + 1))
    }

    /** Re-insert a removed favorite at its old place (undo). */
    @Transaction
    open suspend fun restoreFavorite(station: FavoriteStation) {
        val list = favorites().toMutableList()
        list.add(station.position.coerceIn(0, list.size), station)
        insertFavorite(station)
        updateFavorites(list.mapIndexed { index, s -> s.copy(position = index) })
    }

    /** Saves a new order given as a list of station ids. */
    @Transaction
    open suspend fun reorderFavorites(orderedIds: List<String>) {
        val byId = favorites().associateBy { it.id }
        val ordered = FavoriteOrder.apply(byId.values.toList(), orderedIds)
        updateFavorites(ordered)
    }

    @Query("SELECT * FROM recent_stations ORDER BY playedAt DESC LIMIT 30")
    abstract fun observeRecent(): Flow<List<RecentStation>>

    @Query("SELECT * FROM recent_stations ORDER BY playedAt DESC LIMIT 30")
    abstract suspend fun recent(): List<RecentStation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertRecent(station: RecentStation)

    @Query("DELETE FROM recent_stations WHERE id NOT IN (SELECT id FROM recent_stations ORDER BY playedAt DESC LIMIT 30)")
    abstract suspend fun trimRecent()

    @Query("DELETE FROM recent_stations")
    abstract suspend fun clearRecent()

    @Transaction
    open suspend fun addRecent(station: RadioStation, playedAt: Long) {
        insertRecent(RecentStation.from(station, playedAt))
        trimRecent()
    }
}

/** Pure ordering helper (unit tested). */
object FavoriteOrder {
    /** Returns all favorites with positions 0..n following [orderedIds]; unknown ids are appended. */
    fun apply(favorites: List<FavoriteStation>, orderedIds: List<String>): List<FavoriteStation> {
        val byId = favorites.associateBy { it.id }
        val known = orderedIds.distinct().mapNotNull { byId[it] }
        val rest = favorites.filter { it.id !in orderedIds.toSet() }.sortedBy { it.position }
        return (known + rest).mapIndexed { index, s -> s.copy(position = index) }
    }

    fun move(ids: List<String>, from: Int, to: Int): List<String> {
        if (from !in ids.indices || to !in ids.indices || from == to) return ids
        return ids.toMutableList().apply { add(to, removeAt(from)) }
    }
}

@Database(entities = [FavoriteStation::class, RecentStation::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stations(): StationDao

    companion object {
        /** v1 had favorites only (no order, no region data). Existing favorites are kept, sorted by name. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE favorite_stations ADD COLUMN countryCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE favorite_stations ADD COLUMN state TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE favorite_stations ADD COLUMN bitrate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE favorite_stations ADD COLUMN codec TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE favorite_stations ADD COLUMN position INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "UPDATE favorite_stations SET position = (SELECT COUNT(*) FROM favorite_stations AS f2 " +
                        "WHERE f2.name COLLATE NOCASE < favorite_stations.name COLLATE NOCASE)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS recent_stations (id TEXT NOT NULL, name TEXT NOT NULL, country TEXT NOT NULL, " +
                        "tags TEXT NOT NULL, streamUrl TEXT NOT NULL, favicon TEXT NOT NULL, countryCode TEXT NOT NULL, " +
                        "state TEXT NOT NULL, bitrate INTEGER NOT NULL, codec TEXT NOT NULL, playedAt INTEGER NOT NULL, PRIMARY KEY(id))"
                )
            }
        }

        /** v3: station website (for logo fallback) and HLS flag. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for (table in listOf("favorite_stations", "recent_stations")) {
                    db.execSQL("ALTER TABLE $table ADD COLUMN homepage TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE $table ADD COLUMN hls INTEGER NOT NULL DEFAULT 0")
                }
            }
        }

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "wikar-radio.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { instance = it }
        }
    }
}
