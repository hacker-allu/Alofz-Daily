package com.example.data

import kotlinx.coroutines.flow.Flow
import androidx.room.withTransaction

class AppRepository(private val db: AppDatabase) {
    private val taskDao = db.taskDao()
    private val eventDao = db.eventDao()
    private val noteDao = db.noteDao()
    private val transactionDao = db.transactionDao()
    private val deletedItemDao = db.deletedItemDao()

    suspend fun updateAllDataInTransaction(
        tasks: List<Task>?,
        notes: List<Note>?,
        events: List<Event>?,
        transactions: List<Transaction>?
    ) {
        db.withTransaction {
            if (tasks != null) {
                taskDao.clearTasks()
                if (tasks.isNotEmpty()) {
                    taskDao.insertTasks(tasks)
                }
            }
            if (notes != null) {
                noteDao.clearNotes()
                if (notes.isNotEmpty()) {
                    noteDao.insertNotes(notes)
                }
            }
            if (events != null) {
                eventDao.clearEvents()
                if (events.isNotEmpty()) {
                    eventDao.insertEvents(events)
                }
            }
            if (transactions != null) {
                transactionDao.clearTransactions()
                if (transactions.isNotEmpty()) {
                    transactionDao.insertTransactions(transactions)
                }
            }
        }
    }

    // Deleted Items Actions
    val allDeletedItems: Flow<List<DeletedItem>> = deletedItemDao.getAllDeletedItems()
    suspend fun insertDeletedItem(deletedItem: DeletedItem) = deletedItemDao.insertDeletedItem(deletedItem)
    suspend fun deleteDeletedItem(deletedItem: DeletedItem) = deletedItemDao.deleteDeletedItem(deletedItem)
    suspend fun clearAllDeletedItems() = deletedItemDao.clearAllDeletedItems()
    suspend fun pruneDeletedItemsOlderThan(threshold: Long) = deletedItemDao.pruneOldDeletedItems(threshold)

    // Tasks Actions
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()
    suspend fun getAllTasksDirect(): List<Task> = taskDao.getAllTasksDirect()
    suspend fun insertTask(task: Task): Long = taskDao.insertTask(task)
    suspend fun insertTasks(tasks: List<Task>) = taskDao.insertTasks(tasks)
    suspend fun updateTask(task: Task) = taskDao.updateTask(task)
    suspend fun deleteTask(task: Task) = taskDao.deleteTask(task)
    suspend fun clearTasks() = taskDao.clearTasks()

    // Events Actions
    val allEvents: Flow<List<Event>> = eventDao.getAllEvents()
    suspend fun getAllEventsDirect(): List<Event> = eventDao.getAllEventsDirect()
    fun getEventsByDate(date: String): Flow<List<Event>> = eventDao.getEventsByDate(date)
    suspend fun insertEvent(event: Event): Long = eventDao.insertEvent(event)
    suspend fun insertEvents(events: List<Event>) = eventDao.insertEvents(events)
    suspend fun updateEvent(event: Event) = eventDao.updateEvent(event)
    suspend fun deleteEvent(event: Event) = eventDao.deleteEvent(event)
    suspend fun clearEvents() = eventDao.clearEvents()

    // Notes Actions
    val allNotes: Flow<List<Note>> = noteDao.getAllNotes()
    suspend fun getAllNotesDirect(): List<Note> = noteDao.getAllNotesDirect()
    suspend fun insertNote(note: Note) = noteDao.insertNote(note)
    suspend fun insertNotes(notes: List<Note>) = noteDao.insertNotes(notes)
    suspend fun updateNote(note: Note) = noteDao.updateNote(note)
    suspend fun deleteNote(note: Note) = noteDao.deleteNote(note)
    suspend fun clearNotes() = noteDao.clearNotes()

    // Transactions Actions
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    suspend fun getAllTransactionsDirect(): List<Transaction> = transactionDao.getAllTransactionsDirect()
    suspend fun insertTransaction(transaction: Transaction) = transactionDao.insertTransaction(transaction)
    suspend fun insertTransactions(transactions: List<Transaction>) = transactionDao.insertTransactions(transactions)
    suspend fun deleteTransaction(transaction: Transaction) = transactionDao.deleteTransaction(transaction)
    suspend fun clearTransactions() = transactionDao.clearTransactions()
}
