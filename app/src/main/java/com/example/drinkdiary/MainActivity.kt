package com.example.drinkdiary

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.example.drinkdiary.data.Drink
import com.example.drinkdiary.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import android.content.Intent


// the main screen: holds the list and details fragments and the bottom bar
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // shared with the list and detail fragments
    private val viewModel: DrinkViewModel by viewModels()

    // id of the newest saved drink, null when the diary is empty
    private var newestDrinkId: Long? = null

    // opens the add drink form and gets the new drink back when the user taps save
    private val addDrinkLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            // user went back without saving
            if (result.resultCode != RESULT_OK || data == null) return@registerForActivityResult

            // these keys have to match the ones AddDrinkActivity puts in the intent
            val drink = Drink(
                photoUri = data.getStringExtra("photo_uri"),
                name = data.getStringExtra("drink_NameInput").orEmpty(),
                type = data.getStringExtra("drink_typeSpinner").orEmpty(),
                cafe = data.getStringExtra("cafe_name").orEmpty(),
                price = data.getDoubleExtra("price_Input", 0.0),
                rating = data.getIntExtra("drink_rating", 0),
                wouldOrderAgain = data.getBooleanExtra("switchSelection", false),
                notes = data.getStringExtra("notes_Input").orEmpty(),
                allergens = data.getStringArrayListExtra("allergen_Group") ?: emptyList()
            )

            // save it to the database, then show it to the user
            viewModel.addDrink(drink) { newId ->
                Snackbar.make(binding.root, getString(R.string.saved_drink, drink.name), Snackbar.LENGTH_SHORT).show()
                // skip opening details if the app went to the background mid-save, it's still in the list
                if (!supportFragmentManager.isStateSaved) showDrinkDetails(newId)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // + add drink opens the form and waits for the result above
        binding.addDrinkButton.setOnClickListener {
            val intent = Intent(this, AddDrinkActivity::class.java)
            addDrinkLauncher.launch(intent)
        }

        // keep the app out from under the status bar and navigation bar
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // start on the list, but not after a rotation since android puts the old screen back
        if (savedInstanceState == null) {
            showFragment(DiaryListFragment())
        }

        // my drinks goes back to the list. clearing the back stack stops a second list from piling on top
        binding.btnDiaryList.setOnClickListener {
            if (supportFragmentManager.backStackEntryCount > 0) {
                supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            } else if (supportFragmentManager.findFragmentById(R.id.fragmentContainer) !is DiaryListFragment) {
                showFragment(DiaryListFragment())
            }
        }

        // the list is newest first, so keep track of the top drink for the details button
        viewModel.allDrinks.observe(this) { drinks ->
            newestDrinkId = drinks.firstOrNull()?.id
        }

        // details opens the newest drink instead of an empty page
        binding.btnDrinkDetail.setOnClickListener {
            // already on a details screen, nothing to do
            if (supportFragmentManager.findFragmentById(R.id.fragmentContainer) is DrinkDetailFragment) {
                return@setOnClickListener
            }
            val id = newestDrinkId
            if (id == null) {
                Snackbar.make(binding.root, R.string.no_drinks_yet, Snackbar.LENGTH_SHORT).show()
            } else {
                showDrinkDetails(id)
            }
        }
    }

    // swaps the screen above the bottom bar
    private fun showFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    // opens the detail screen for one drink, back returns to the list
    private fun showDrinkDetails(drinkId: Long) {
        val detailFragment = DrinkDetailFragment()
        // same "drinkId" key the list uses when you tap a card
        detailFragment.arguments = Bundle().apply { putLong("drinkId", drinkId) }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, detailFragment)
            .addToBackStack(null)
            .commit()
    }
}
