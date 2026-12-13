package com.example.zonajuegos.data.repository

import android.content.Context

object AppDependencies {

    @Volatile
    private var socialRepository: SocialRepository? = null

    @Volatile
    private var authRepository: AuthRepository? = null

    fun social(context: Context): SocialRepository {
        return socialRepository ?: synchronized(this) {
            socialRepository ?: SocialRepository(
                context.applicationContext
            ).also {
                socialRepository = it
            }
        }
    }

    fun auth(): AuthRepository {
        return authRepository ?: synchronized(this) {
            authRepository ?: AuthRepository().also {
                authRepository = it
            }
        }
    }
}