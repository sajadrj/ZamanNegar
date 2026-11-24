package ir.sajadrj.ZamanNegar.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [LandmarkEntity::class], version = 2, exportSchema = false)
abstract class ZamanNegarDatabase : RoomDatabase() {
    abstract fun landmarkDao(): LandmarkDao
}
