package com.example.automatemailer.di

import android.content.Context
import androidx.room.Room
import com.example.automatemailer.data.database.EasyMailerDatabase
import com.example.automatemailer.data.database.UserProfileDao
import com.example.automatemailer.data.database.EmailTemplateDao
import com.example.automatemailer.data.repository.EmailTemplateRepository
import com.example.automatemailer.data.repository.UserRepository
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
    fun provideEasyMailerDatabase(@ApplicationContext context: Context): EasyMailerDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            EasyMailerDatabase::class.java,
            "automate_mailer_database"
        )
            .fallbackToDestructiveMigration() // This will recreate database on schema changes
            .build()
    }

    @Provides
    fun provideUserProfileDao(database: EasyMailerDatabase): UserProfileDao {
        return database.userProfileDao()
    }

    @Provides
    fun provideEmailTemplateDao(database: EasyMailerDatabase): EmailTemplateDao {
        return database.emailTemplateDao()
    }

    @Provides
    @Singleton
    fun provideUserRepository(
        userProfileDao: UserProfileDao,
        @ApplicationContext context: Context
    ): UserRepository {
        return UserRepository(userProfileDao, context)
    }

    @Provides
    @Singleton
    fun provideEmailTemplateRepository(
        emailTemplateDao: EmailTemplateDao,
        userRepository: UserRepository
    ): EmailTemplateRepository {
        return EmailTemplateRepository(emailTemplateDao, userRepository)
    }
}