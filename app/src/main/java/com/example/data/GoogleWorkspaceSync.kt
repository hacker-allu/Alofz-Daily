package com.example.data

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class GoogleWorkspaceSync(private val context: Context) {
    private val SCOPE_CALENDAR = "https://www.googleapis.com/auth/calendar"
    private val SCOPE_TASKS = "https://www.googleapis.com/auth/tasks"
    
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val apiService: GoogleApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://www.googleapis.com/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GoogleApiService::class.java)
    }

    fun getSignInClient(): GoogleSignInClient {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(SCOPE_CALENDAR), Scope(SCOPE_TASKS))
            .build()
        return GoogleSignIn.getClient(context, gso)
    }

    suspend fun getAccessToken(account: Account): String? {
        return withContext(Dispatchers.IO) {
            try {
                val scopes = "oauth2:$SCOPE_CALENDAR $SCOPE_TASKS"
                GoogleAuthUtil.getToken(context, account, scopes)
            } catch (e: com.google.android.gms.auth.UserRecoverableAuthException) {
                throw e
            } catch (e: Exception) {
                Log.e("GoogleWorkspaceSync", "Error getting access token", e)
                null
            }
        }
    }
}
