package com.tasbi_master.app.data.repository

import android.content.Context
import com.tasbi_master.app.data.local.db.TasbiDatabase

object CounterRepositoryProvider {
    fun get(context: Context): CounterRepository =
        LocalCounterRepository(TasbiDatabase.getInstance(context))
}