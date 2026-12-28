package com.example.antharjala.ui.screens

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.antharjala.BuildConfig
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseException
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

enum class LoadState { LOADING, READY, FAILED }

object BorewellRepository {

    private const val TAG = "BorewellRepository"

    private val database =
        FirebaseDatabase.getInstance("https://anthar-jala-watch-7c616-default-rtdb.firebaseio.com/").apply {
            if (BuildConfig.USE_FIREBASE_EMULATOR) useEmulator("10.0.2.2", 9000)
            // Keeps wells readable without signal, and queues new ones until the phone is online.
            setPersistenceEnabled(true)
        }
    private val borewellRef = database.getReference("borewells")

    // Compose redraws the screens when any of these change.
    val borewellList = mutableStateListOf<BorewellData>()
    var loadState by mutableStateOf(LoadState.LOADING)
        private set
    var isConnected by mutableStateOf(false)
        private set

    private val wellsListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val wells = snapshot.children.mapNotNull(::readWell)
            borewellList.clear()
            borewellList.addAll(wells)
            loadState = LoadState.READY
        }

        override fun onCancelled(error: DatabaseError) {
            Log.w(TAG, "Could not load borewells", error.toException())
            loadState = LoadState.FAILED
        }
    }

    init {
        borewellRef.addValueEventListener(wellsListener)
        database.getReference(".info/connected").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                isConnected = snapshot.getValue(Boolean::class.java) == true
            }

            override fun onCancelled(error: DatabaseError) {
                isConnected = false
            }
        })
    }

    /** One badly formed record must not stop every other well from loading. */
    private fun readWell(snapshot: DataSnapshot): BorewellData? = try {
        snapshot.getValue(BorewellData::class.java)?.copy(id = snapshot.key.orEmpty())
    } catch (e: DatabaseException) {
        Log.w(TAG, "Skipped unreadable borewell ${snapshot.key}", e)
        null
    }

    /** Calling this for the first time runs the init block above, which opens the connection. */
    fun start() = Unit

    fun retry() {
        loadState = LoadState.LOADING
        borewellRef.removeEventListener(wellsListener)
        borewellRef.addValueEventListener(wellsListener)
    }

    /**
     * [onResult] runs when the server accepts (true) or rejects (false) the well.
     * While offline it does not run until the connection returns.
     */
    fun addBorewell(borewell: BorewellData, onResult: (Boolean) -> Unit) {
        borewellRef.push().setValue(borewell).addOnCompleteListener { task ->
            if (!task.isSuccessful) Log.w(TAG, "Could not save borewell", task.exception)
            onResult(task.isSuccessful)
        }
    }
}
