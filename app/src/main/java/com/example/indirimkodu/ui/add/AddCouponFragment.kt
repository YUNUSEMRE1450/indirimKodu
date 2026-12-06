package com.example.indirimkodu.ui.add

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.indirimkodu.R
import com.example.indirimkodu.data.model.CouponCategory
import com.example.indirimkodu.databinding.FragmentAddCouponBinding
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.ui.ViewModelFactory
import com.example.indirimkodu.ui.collectFlow
import com.example.indirimkodu.ui.common.CouponFormat
import com.example.indirimkodu.ui.showMessage
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import java.util.Calendar
import java.util.TimeZone

class AddCouponFragment : Fragment(R.layout.fragment_add_coupon) {

    private var _binding: FragmentAddCouponBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AddCouponViewModel by viewModels {
        ViewModelFactory { AddCouponViewModel(appContainer.couponRepository) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentAddCouponBinding.bind(view)

        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        // Kategori açılır listesi (inputType none: yazı yazılamaz, sıra enum sırasıyla aynı kalır)
        val categories = CouponCategory.entries
        binding.actvCategory.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categories.map { it.label })
        )
        binding.actvCategory.setOnItemClickListener { _, _, position, _ ->
            viewModel.setCategory(categories[position])
        }

        binding.etExpiry.setOnClickListener { showDatePicker() }
        binding.btnSave.setOnClickListener {
            viewModel.submit(
                brand = binding.etBrand.text?.toString().orEmpty(),
                code = binding.etCode.text?.toString().orEmpty(),
                description = binding.etDescription.text?.toString().orEmpty(),
                minBasketText = binding.etMinBasket.text?.toString().orEmpty()
            )
        }
        listOf(binding.etBrand, binding.etCode, binding.etMinBasket).forEach {
            it.doAfterTextChanged { viewModel.onInputChanged() }
        }

        collectFlow(viewModel.uiState) { render(it) }
        collectFlow(viewModel.events) { event ->
            when (event) {
                is AddCouponEvent.ShowMessage -> showMessage(event.text)
                AddCouponEvent.Saved -> {
                    Toast.makeText(requireContext(), R.string.coupon_shared, Toast.LENGTH_SHORT).show()
                    findNavController().navigateUp()
                }
            }
        }
    }

    private fun render(state: AddCouponUiState) {
        binding.progress.isVisible = state.isSaving
        binding.btnSave.isEnabled = !state.isSaving

        binding.tilBrand.error = state.brandError
        binding.tilCode.error = state.codeError
        binding.tilCategory.error = state.categoryError
        binding.tilMinBasket.error = state.minBasketError
        binding.tilExpiry.error = state.expiryError

        // Ekran döndürülünce kategori/tarih metinlerini ViewModel'deki değerden geri yükle
        state.category?.let { category ->
            if (binding.actvCategory.text?.toString() != category.label) {
                binding.actvCategory.setText(category.label, false)
            }
        }
        state.expiresAtMillis?.let { millis ->
            val text = CouponFormat.formatDate(millis)
            if (binding.etExpiry.text?.toString() != text) binding.etExpiry.setText(text)
        }
    }

    private fun showDatePicker() {
        val constraints = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointForward.now())
            .build()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.hint_expiry)
            .setCalendarConstraints(constraints)
            .build()
        picker.addOnPositiveButtonClickListener { selection ->
            viewModel.setExpiry(endOfDayMillis(selection))
        }
        picker.show(childFragmentManager, "expiry_picker")
    }

    /**
     * Takvim seçimi UTC gece yarısı olarak gelir. Seçilen günün yerel saatle 23:59:59'unu üretiriz;
     * böylece kupon, son kullanma gününün sonuna kadar geçerli sayılır.
     */
    private fun endOfDayMillis(utcMidnightMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMidnightMillis }
        return Calendar.getInstance().apply {
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
