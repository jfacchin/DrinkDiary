package com.example.drinkdiary

import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.GridLayoutManager
import com.example.drinkdiary.databinding.FragmentDiaryListBinding
import kotlin.math.roundToInt

class DiaryListFragment : Fragment(R.layout.fragment_diary_list) {

    private val viewModel: DrinkViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val binding = FragmentDiaryListBinding.bind(view)

        // Open the details screen when a drink is selected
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

        val grid = binding.drinkRecyclerView
        val layoutManager = GridLayoutManager(requireContext(), 3)
        grid.layoutManager = layoutManager
        grid.adapter = adapter

        // Fit the cards to the space inside the list, including in split screen.
        // Portrait keeps the three-column design unless the screen is too narrow.
        val minimumTileWidth = (96 * resources.displayMetrics.density).roundToInt()
        val maxColumns = if (
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        ) 6 else 3

        grid.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val usableWidth = grid.width - grid.paddingLeft - grid.paddingRight
            if (usableWidth > 0) {
                val columns = (usableWidth / minimumTileWidth).coerceIn(1, maxColumns)
                if (layoutManager.spanCount != columns) {
                    layoutManager.spanCount = columns
                }
            }
        }

        // Observe saved drinks from the database
        viewModel.allDrinks.observe(viewLifecycleOwner) { drinks ->

            adapter.updateDrinks(drinks)

            binding.emptyMessage.visibility =
                if (drinks.isEmpty()) View.VISIBLE else View.GONE

        }
    }
}