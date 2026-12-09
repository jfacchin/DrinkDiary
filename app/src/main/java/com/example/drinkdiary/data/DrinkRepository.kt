package com.example.drinkdiary.data

import kotlinx.coroutines.flow.Flow

// the one place the app gets drink data from. the viewmodel uses this, never the dao directly
class DrinkRepository(private val drinkDao: DrinkDao) {

    // every drink, newest first. sends a new list whenever the table changes
    val allDrinks: Flow<List<Drink>> = drinkDao.getAll()

    // one drink by id, or null if it was deleted
    fun getDrink(id: Long): Flow<Drink?> = drinkDao.getById(id)

    // the writes below are suspend functions, so they run off the main thread

    // saves a new drink and returns the id room gave it
    suspend fun insert(drink: Drink): Long = drinkDao.insert(drink)

    // overwrites the drink with the same id
    suspend fun update(drink: Drink) = drinkDao.update(drink)

    // removes the drink from the database
    suspend fun delete(drink: Drink) = drinkDao.delete(drink)
}
