package de.wikaar.wikarradio

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_stations")
data class FavoriteStation(
    @PrimaryKey val id: String,
    val name: String,
    val country: String,
    val tags: String,
    val streamUrl: String,
    val favicon: String
) {
    fun toRadioStation() = RadioStation(id, name, country, tags, streamUrl, favicon)

    companion object {
        fun from(station: RadioStation) = FavoriteStation(
            station.id, station.name, station.country, station.tags, station.streamUrl, station.favicon
        )
    }
}

@Dao
interface FavoritesDao {
    @Query("SELECT * FROM favorite_stations ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<FavoriteStation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(station: FavoriteStation)

    @Query("DELETE FROM favorite_stations WHERE id = :stationId")
    suspend fun remove(stationId: String)
}

@Database(entities = [FavoriteStation::class], version = 1, exportSchema = false)
abstract class FavoritesDatabase : RoomDatabase() {
    abstract fun favoritesDao(): FavoritesDao

    companion object {
        @Volatile private var INSTANCE: FavoritesDatabase? = null

        fun get(context: Context): FavoritesDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FavoritesDatabase::class.java,
                    "wikar-radio.db"
                ).build().also { INSTANCE = it }
            }
    }
}
