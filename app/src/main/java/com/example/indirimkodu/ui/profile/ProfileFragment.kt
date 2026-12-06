package com.example.indirimkodu.ui.profile

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.indirimkodu.R
import com.example.indirimkodu.databinding.FragmentProfileBinding
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.ui.ViewModelFactory
import com.example.indirimkodu.ui.auth.GoogleSignInHelper
import com.example.indirimkodu.ui.collectFlow
import com.example.indirimkodu.ui.common.CouponAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels {
        ViewModelFactory {
            ProfileViewModel(
                authRepository = appContainer.authRepository,
                userRepository = appContainer.userRepository,
                couponRepository = appContainer.couponRepository
            )
        }
    }

    private lateinit var adapter: CouponAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)

        adapter = CouponAdapter { coupon ->
            findNavController().navigate(ProfileFragmentDirections.actionProfileToDetail(coupon.id))
        }
        binding.rvMyCoupons.adapter = adapter

        binding.toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_logout) {
                confirmLogout()
                true
            } else false
        }

        collectFlow(viewModel.uiState) { render(it) }
    }

    private fun render(state: ProfileUiState) {
        binding.tvAvatar.text = state.displayName.firstOrNull()?.uppercase() ?: "?"
        binding.tvName.text = state.displayName
        binding.tvEmail.text = state.email
        binding.tvSharedCount.text = state.sharedCount.toString()
        binding.tvPoints.text = state.points.toString()
        binding.tvReliability.text = state.reliabilityPercent?.let { "%$it" } ?: "—"

        adapter.submitList(state.coupons)
        binding.tvEmpty.isVisible = !state.isLoading && state.coupons.isEmpty()
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(R.string.logout_confirm)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_logout) { _, _ -> logout() }
            .show()
    }

    /** Önce Google tarafındaki izi temizler, sonra Firebase oturumunu kapatır; yönlendirmeyi MainActivity yapar. */
    private fun logout() {
        val googleHelper = GoogleSignInHelper(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                googleHelper.clearCredentialState()
            } finally {
                viewModel.signOut()
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
