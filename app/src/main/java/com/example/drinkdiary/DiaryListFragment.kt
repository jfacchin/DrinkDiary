package com.example.drinkdiary

import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.example.drinkdiary.databinding.FragmentDiaryListBinding
import kotlin.math.roundToInt

// the my drinks screen, a grid of every saved drink
class DiaryListFragment : Fragment(R.layout.fragment_diary_list) {

    private val viewModel: DrinkViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val binding = FragmentDiaryListBinding.bind(view)

        // tapping a card opens its details, the drink id is passed in a bundle (fragment to fragment)
        val adapter = DrinkAdapter { drink ->

            val detailFragment = DrinkDetailFragment()

            val bundle = Bundle()
            bundle.putLong("drinkId", drink.id)
            detailFragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, detailFragment)
                .addToBackStack(null)
                .commit()
        }
        // fit as many 96dp wide cards as the screen allows, more columns when the phone is sideways
        val grid = binding.drinkRecyclerView
        val config = resources.configuration
        val maxColumns = if (config.orientation == Configuration.ORIENTATION_LANDSCAPE) 6 else 3
        val usableWidthDp = config.screenWidthDp - 30 // the grid has 15dp of padding on each side
        val columns = (usableWidthDp / 96).coerceIn(1, maxColumns)

        grid.layoutManager = GridLayoutManager(requireContext(), columns)
        grid.adapter = adapter
        // refreshes the grid whenever drinks are added, edited or deleted
        viewModel.allDrinks.observe(viewLifecycleOwner) { drinks ->
            adapter.updateDrinks(drinks)

            // show the "no drinks saved yet" message when the diary is empty
            binding.emptyMessage.visibility =
                if (drinks.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}