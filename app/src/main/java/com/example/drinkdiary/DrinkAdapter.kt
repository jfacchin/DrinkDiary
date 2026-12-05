package com.example.drinkdiary

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.drinkdiary.data.Drink
import com.example.drinkdiary.databinding.ItemDrinkBinding
import java.util.Locale
import android.net.Uri

// turns the list of drinks into cards for the my drinks grid.
// onDrinkClick runs when a card is tapped so the list can open that drink's details
class DrinkAdapter(
    private val onDrinkClick: (Drink) -> Unit
) : RecyclerView.Adapter<DrinkAdapter.DrinkViewHolder>() {

    private var drinks: List<Drink> = emptyList()

    // called with the latest drinks from the database, then redraws the grid
    fun updateDrinks(newDrinks: List<Drink>) {
        drinks = newDrinks
        notifyDataSetChanged()
    }

    // holds one card's views so they don't have to be looked up again
    class DrinkViewHolder(
        val binding: ItemDrinkBinding
    ) : RecyclerView.ViewHolder(binding.root)

    // makes a new empty card from item_drink.xml
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): DrinkViewHolder {
        val binding = ItemDrinkBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DrinkViewHolder(binding)
    }

    override fun getItemCount(): Int = drinks.size

    // fills a card with one drink's info. cards get reused while scrolling,
    // so every field is set each time
    override fun onBindViewHolder(
        holder: DrinkViewHolder,
        position: Int
    ) {
        val drink = drinks[position]

        // show the photo, or clear it so the cup placeholder behind it shows
        if (drink.photoUri != null) {
            holder.binding.drinkImage.setImageURI(Uri.parse(drink.photoUri))
        } else {
            holder.binding.drinkImage.setImageDrawable(null)
        }

        holder.binding.drinkName.text = drink.name
        holder.binding.drinkCafe.text = drink.cafe
        holder.binding.drinkType.text = drink.type

        // only show the badge if the user would order this drink again
        holder.binding.wouldOrderAgainCard.visibility =
            if (drink.wouldOrderAgain) View.VISIBLE else View.GONE

        holder.binding.drinkPrice.text =
            String.format(Locale.US, "$%.2f", drink.price)

        // filled stars for the rating, empty stars for the rest of the 5
        val rating = drink.rating.coerceIn(0, 5)

        holder.binding.drinkRating.text =
            "★".repeat(rating) + "☆".repeat(5 - rating)

        holder.binding.root.setOnClickListener {
            onDrinkClick(drink)
        }
    }
}
