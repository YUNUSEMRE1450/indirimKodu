package com.example.indirimkodu.ui.detail

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.indirimkodu.R
import com.example.indirimkodu.data.model.VoteValue
import com.example.indirimkodu.data.model.categoryEnum
import com.example.indirimkodu.data.model.isExpired
import com.example.indirimkodu.databinding.FragmentDetailBinding
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.notification.NotificationHelper
import com.example.indirimkodu.ui.ViewModelFactory
import com.example.indirimkodu.ui.collectFlow
import com.example.indirimkodu.ui.common.CouponFormat
import com.example.indirimkodu.ui.showMessage
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class DetailFragment : Fragment(R.layout.fragment_detail) {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    private val args: DetailFragmentArgs by navArgs()

    private val viewModel: DetailViewModel by viewModels {
        ViewModelFactory {
            DetailViewModel(
                couponId = args.couponId,
                couponRepository = appContainer.couponRepository,
                savedCouponRepository = appContainer.savedCouponRepository,
                authRepository = appContainer.authRepository
            )
        }
    }

    // Sonuç önemsiz: izin verilmezse hatırlatma bildirimi sadece gösterilmez
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailBinding.bind(view)

        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.btnCopy.setOnClickListener { copyCode() }
        binding.btnWorked.setOnClickListener { viewModel.vote(VoteValue.WORKED) }
        binding.btnFailed.setOnClickListener { viewModel.vote(VoteValue.FAILED) }
        binding.btnSave.setOnClickListener {
            val isSaving = !viewModel.uiState.value.isSaved
            viewModel.toggleSave()
            // Süre dolmadan hatırlatabilmek için ilk kaydetmede bildirim izni istenir (Android 13+)
            if (isSaving && NotificationHelper.needsNotificationPermission(requireContext())) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        binding.btnReport.setOnClickListener { showReportDialog() }

        collectFlow(viewModel.uiState) { render(it) }
        collectFlow(viewModel.messages) { showMessage(it) }
    }

    private fun render(state: DetailUiState) {
        binding.progress.isVisible = state.isLoading
        val coupon = state.coupon
        binding.scrollContent.isVisible = coupon != null
        binding.tvNotFound.isVisible = !state.isLoading && coupon == null
        if (coupon == null) return

        binding.tvBrand.text = coupon.brand
        binding.tvCategory.text = coupon.categoryEnum.label
        binding.tvCode.text = coupon.code
        binding.tvDescription.text = coupon.description
        binding.tvDescription.isVisible = coupon.description.isNotBlank()
        binding.tvMinBasket.text = CouponFormat.minBasketText(coupon)
        binding.tvExpiry.text = CouponFormat.expiryText(coupon)

        val banner = when {
            state.isOfflineCopy -> getString(R.string.detail_banner_offline)
            coupon.isExpired -> getString(R.string.detail_banner_expired)
            !coupon.isActive -> getString(R.string.detail_banner_inactive)
            else -> null
        }
        binding.tvBanner.isVisible = banner != null
        binding.tvBanner.text = banner

        // Oylama
        binding.tvVoteSummary.text = CouponFormat.votesSummary(coupon)
        val canVote = !state.isOwnCoupon && !state.isOfflineCopy && !coupon.isExpired && !state.isBusy
        binding.btnWorked.isEnabled = canVote
        binding.btnFailed.isEnabled = canVote
        styleVoteButton(binding.btnWorked, state.myVote == VoteValue.WORKED)
        styleVoteButton(binding.btnFailed, state.myVote == VoteValue.FAILED)

        val hint = when {
            state.isOwnCoupon -> getString(R.string.vote_hint_own)
            state.isOfflineCopy || coupon.isExpired -> getString(R.string.vote_hint_disabled)
            else -> null
        }
        binding.tvVoteHint.isVisible = hint != null
        binding.tvVoteHint.text = hint

        // Kaydet / şikayet
        binding.btnSave.setText(if (state.isSaved) R.string.action_saved else R.string.action_save)
        binding.btnSave.setIconResource(if (state.isSaved) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border)
        binding.btnSave.isEnabled = !state.isBusy
        binding.btnReport.isEnabled = !state.isOwnCoupon && !state.isOfflineCopy && !state.isBusy
    }

    /** Seçili oy butonunun arka planı dolu görünür, diğeri şeffaf kalır. */
    private fun styleVoteButton(button: MaterialButton, selected: Boolean) {
        val color = if (selected) {
            MaterialColors.getColor(button, com.google.android.material.R.attr.colorSecondaryContainer)
        } else {
            Color.TRANSPARENT
        }
        button.backgroundTintList = ColorStateList.valueOf(color)
    }

    private fun copyCode() {
        val code = viewModel.uiState.value.coupon?.code ?: return
        val clipboard = requireContext().getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("kupon", code))
        showMessage(getString(R.string.code_copied))
    }

    private fun showReportDialog() {
        val reasons = resources.getStringArray(R.array.report_reasons)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.report_title)
            .setItems(reasons) { _, which -> viewModel.report(reasons[which]) }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
