package com.example.di

import android.content.Context
import com.example.data.local.MihogoDatabase
import com.example.data.local.SessionStore
import com.example.data.repository.AuthRepository
import com.example.data.repository.CustomerRepository
import com.example.data.repository.OperationsRepository

class MihogoAppContainer(context: Context) {
    val database: MihogoDatabase = MihogoDatabase.getInstance(context)
    val sessionStore: SessionStore = SessionStore(context)
    val authRepository: AuthRepository = AuthRepository(database, sessionStore)
    val customerRepository: CustomerRepository = CustomerRepository(database)
    val operationsRepository: OperationsRepository = OperationsRepository(database, customerRepository)
}
