package com.example.drinkdiary

import android.content.Intent
import com.example.drinkdiary.data.Drink
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.drinkdiary.databinding.FragmentDrinkDetailBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// shows everything saved for one drink, plus edit, share and delete
class DrinkDetailFragment : Fragment(R.layout.fragment_drink_detail) {

    private val viewModel: DrinkViewModel by activityViewModels()

    // the drink on screen, kept so the edit result can update it
    private var selectedDrink: Drink? = null

    // gets the edited drink back from the form and updates the same record
    private val editDrinkLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val data = result.data
            val originalDrink = selectedDrink

            if (result.resultCode != android.app.Activity.RESULT_OK ||
                data == null || originalDrink == null
            ) return@registerForActivityResult

            // copy() keeps the same id, so this updates the drink instead of adding a new one
            val updatedDrink = originalDrink.copy(
                name = data.getStringExtra("drink_NameInput").orEmpty(),
                type = data.getStringExtra("drink_typeSpinner").orEmpty(),
                cafe = data.getStringExtra("cafe_name").orEmpty(),
                price = data.getDoubleExtra("price_Input", 0.0),
                rating = data.getIntExtra("drink_rating", 0),
                wouldOrderAgain = data.getBooleanExtra("switchSelection", false),
                notes = data.getStringExtra("notes_Input").orEmpty(),
                allergens = data.getStringArrayListExtra("allergen_Group")
                    ?: emptyList(),
                // keep the old photo if the user didn't pick a new one
                photoUri = data.getStringExtra("photo_uri") ?: originalDrink.photoUri
            )

            viewModel.updateDrink(updatedDrink)
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val binding = FragmentDrinkDetailBinding.bind(view)

        // id sent from the list or the details button
        val drinkId = arguments?.getLong("drinkId") ?: 0L

        // back to the diary list
        binding.btnBack.setOnClickListener {
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, DiaryListFragment())
                    .commit()
            }
        }

        // no id was sent, so there's nothing to show
        if (drinkId == 0L) {
            binding.detailName.text = "Select a drink from your diary"
            return
        }

        // load the drink from the database, this runs again whenever it's edited
        viewModel.getDrink(drinkId).observe(viewLifecycleOwner) { drink ->

            // happens for a moment right after the drink is deleted
            if (drink == null) {
                binding.detailName.text = "Drink not found"
                return@observe
            }

            // ask first so a drink isn't deleted by accident
            binding.buttonDeleteDrink.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Delete Drink")
                    .setMessage("Are you sure you want to delete ${drink.name}?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Delete") { _, _ ->
                        viewModel.deleteDrink(drink)
                        binding.btnBack.performClick()
                    }
                    .show()
            }

            selectedDrink = drink

            // open the same add form, filled in with this drink's info
            binding.buttonEditDrink.setOnClickListener {
                val intent = Intent(requireContext(), AddDrinkActivity::class.java)

                intent.putExtra("editMode", true)
                intent.putExtra("drink_NameInput", drink.name)
                intent.putExtra("drink_typeSpinner", drink.type)
                intent.putExtra("cafe_name", drink.cafe)
                intent.putExtra("price_Input", drink.price)
                intent.putExtra("drink_rating", drink.rating)
                intent.putExtra("switchSelection", drink.wouldOrderAgain)
                intent.putExtra("notes_Input", drink.notes)
                // so the edit form can show the saved photo
                intent.putExtra("photo_uri", drink.photoUri)

                intent.putStringArrayListExtra(
                    "allergen_Group",
                    ArrayList(drink.allergens)
                )

                editDrinkLauncher.launch(intent)
            }

            // share opens the phone's share menu with this drink's info
            binding.buttonShareDrink.setOnClickListener { shareDrink(drink) }

            // fill in the details on screen
            binding.detailName.text = drink.name
            binding.detailCafe.text = "Cafe: ${drink.cafe}"
            binding.detailType.text = "Type: ${drink.type}"

            binding.detailPrice.text = String.format(
                Locale.US, "Price: $%.2f", drink.price
            )

            // filled stars for the rating, empty stars for the rest of the 5
            val rating = drink.rating.coerceIn(0, 5)

            binding.detailRating.text =
                "★".repeat(rating) + "☆".repeat(5 - rating)

            binding.detailOrderAgain.text =
                "Would order again: " +
                        if (drink.wouldOrderAgain) "Yes" else "No"

            binding.detailAllergens.text =
                "Allergens: " + if (drink.allergens.isEmpty()) {
                    "None recorded"
                } else {
                    drink.allergens.joinToString(", ")
                }

            binding.detailNotes.text =
                "Notes: ${drink.notes.ifBlank { "No notes added" }}"

            // show the saved photo, or hide the photo box if there isn't one
            if (!drink.photoUri.isNullOrBlank()) {
                binding.detailPhoto.visibility = View.VISIBLE
                binding.detailPhoto.setImageURI(Uri.parse(drink.photoUri))
            } else {
                binding.detailPhoto.visibility = View.GONE
            }

            // the date the drink was added, like "December 06, 2026"
            val dateFormat = SimpleDateFormat(
                "MMMM dd, yyyy", Locale.US
            )

            binding.detailDate.text =
                "Added: ${dateFormat.format(Date(drink.createdAt))}"
        }
    }

    // builds a short message about the drink and hands it to the share menu
    private fun shareDrink(drink: Drink) {
        val rating = drink.rating.coerceIn(0, 5)
        val message = getString(
            R.string.share_message,
            drink.name,
            drink.cafe,
            drink.type,
            drink.price,
            "★".repeat(rating) + "☆".repeat(5 - rating),
            getString(if (drink.wouldOrderAgain) R.string.yes else R.string.no),
            drink.allergens.joinToString(", ").ifBlank { getString(R.string.share_no_allergens) },
            drink.notes.ifBlank { getString(R.string.share_no_notes) }
        )

        // ACTION_SEND is android's built-in "share this" action, here with plain text
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }

        // the chooser lets the user pick any app that can receive text
        startActivity(Intent.createChooser(intent, getString(R.string.share_chooser_title)))
    }
}