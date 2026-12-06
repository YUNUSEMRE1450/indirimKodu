package com.example.indirimkodu.ui.saved

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.indirimkodu.R
import com.example.indirimkodu.databinding.FragmentSavedBinding
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.ui.ViewModelFactory
import com.example.indirimkodu.ui.collectFlow
import com.example.indirimkodu.ui.common.CouponAdapter

class SavedFragment : Fragment(R.layout.fragment_saved) {

    private var _binding: FragmentSavedBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SavedViewModel by viewModels {
        ViewModelFactory { SavedViewModel(appContainer.savedCouponRepository) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSavedBinding.bind(view)

        val adapter = CouponAdapter { coupon ->
            findNavController().navigate(SavedFragmentDirections.actionSavedToDetail(coupon.id))
        }
        binding.rvSaved.adapter = adapter

        collectFlow(viewModel.coupons) { coupons ->
            adapter.submitList(coupons.orEmpty())
            binding.tvEmpty.isVisible = coupons != null && coupons.isEmpty()
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
