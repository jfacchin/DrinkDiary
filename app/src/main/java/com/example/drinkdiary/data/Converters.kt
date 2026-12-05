package com.example.drinkdiary.data

import androidx.room.TypeConverter

// room can't save a list, so allergens are stored as one text value like "Dairy,Nuts"
class Converters {

    // list -> text, used when a drink is saved
    @TypeConverter
    fun fromAllergens(allergens: List<String>): String = allergens.joinToString(",")

    // text -> list, used when a drink is read back. blank text means no allergens
    @TypeConverter
    fun toAllergens(value: String): List<String> =
        if (value.isBlank()) emptyList() else value.split(",")
}
