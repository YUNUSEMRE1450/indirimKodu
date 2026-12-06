package com.example.indirimkodu.ui.home

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.indirimkodu.R
import com.example.indirimkodu.data.model.CouponCategory
import com.example.indirimkodu.data.model.CouponSort
import com.example.indirimkodu.databinding.FragmentHomeBinding
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.ui.ViewModelFactory
import com.example.indirimkodu.ui.collectFlow
import com.example.indirimkodu.ui.common.CouponAdapter
import com.google.android.material.chip.Chip

class HomeFragment : Fragment(R.layout.fragment_home) {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels {
        ViewModelFactory { HomeViewModel(appContainer.couponRepository) }
    }

    private lateinit var adapter: CouponAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHomeBinding.bind(view)

        adapter = CouponAdapter { coupon ->
            findNavController().navigate(HomeFragmentDirections.actionHomeToDetail(coupon.id))
        }
        binding.rvCoupons.adapter = adapter

        setupSortChips()
        setupCategoryChips()
        binding.etSearch.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.fabAdd.setOnClickListener {
            findNavController().navigate(HomeFragmentDirections.actionHomeToAdd())
        }
        binding.btnRetry.setOnClickListener { viewModel.retry() }

        collectFlow(viewModel.uiState) { render(it) }
    }

    private fun setupSortChips() {
        val group = binding.chipGroupSort
        CouponSort.entries.forEach { sort ->
            val chip = layoutInflater.inflate(R.layout.item_filter_chip, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = sort.label
            chip.tag = sort
            chip.isChecked = sort == viewModel.uiState.value.sort
            group.addView(chip)
        }
        group.setOnCheckedStateChangeListener { g, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            (g.findViewById<Chip>(id).tag as? CouponSort)?.let { viewModel.setSort(it) }
        }
    }

    private fun setupCategoryChips() {
        val group = binding.chipGroupCategory
        val selected = viewModel.uiState.value.category

        // İlk chip "Tümü": etiketi (tag) null = filtre yok
        val all = layoutInflater.inflate(R.layout.item_filter_chip, group, false) as Chip
        all.id = View.generateViewId()
        all.setText(R.string.category_all)
        all.tag = null
        all.isChecked = selected == null
        group.addView(all)

        CouponCategory.entries.forEach { category ->
            val chip = layoutInflater.inflate(R.layout.item_filter_chip, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = category.label
            chip.tag = category
            chip.isChecked = category == selected
            group.addView(chip)
        }
        group.setOnCheckedStateChangeListener { g, checkedIds ->
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            viewModel.setCategory(g.findViewById<Chip>(id).tag as? CouponCategory)
        }
    }

    private fun render(state: HomeUiState) {
        adapter.submitList(state.coupons)

        binding.progress.isVisible = state.isLoading
        binding.errorGroup.isVisible = state.errorMessage != null
        binding.tvError.text = state.errorMessage

        val showEmpty = !state.isLoading && state.errorMessage == null && state.coupons.isEmpty()
        binding.tvEmpty.isVisible = showEmpty
        binding.tvEmpty.setText(
            if (state.hasActiveFilter) R.string.home_empty_filtered else R.string.home_empty
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
