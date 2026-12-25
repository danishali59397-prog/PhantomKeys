package com.phantom.keys.data

import android.content.Context
import com.phantom.keys.data.local.PhantomDatabase
import com.phantom.keys.data.prefs.PhantomPrefs
import com.phantom.keys.data.repository.PhantomRepository

class AppContainer(context: Context) {
    val database: PhantomDatabase = PhantomDatabase.getInstance(context)
    val prefs: PhantomPrefs = PhantomPrefs(context)
    val repository: PhantomRepository = PhantomRepository(
        context = context.applicationContext,
        dao = database.phantomDao(),
        prefs = prefs
    )
}
