package ru.protokol.app.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ProtokolDatabase =
        Room.databaseBuilder(context, ProtokolDatabase::class.java, "protokol.db").build()

    @Provides
    fun provideMeetingDao(db: ProtokolDatabase): MeetingDao = db.meetingDao()
}
