package com.example.indirimkodu.ui.auth

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.indirimkodu.R
import com.example.indirimkodu.databinding.FragmentLoginBinding
import com.example.indirimkodu.di.appContainer
import com.example.indirimkodu.ui.ViewModelFactory
import com.example.indirimkodu.ui.collectFlow
import com.example.indirimkodu.ui.showMessage
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class LoginFragment : Fragment(R.layout.fragment_login) {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels {
        ViewModelFactory { AuthViewModel(appContainer.authRepository) }
    }

    private val googleSignInHelper by lazy { GoogleSignInHelper(requireContext()) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentLoginBinding.bind(view)

        binding.btnSubmit.setOnClickListener {
            viewModel.submit(
                name = binding.etName.text?.toString().orEmpty(),
                email = binding.etEmail.text?.toString().orEmpty(),
                password = binding.etPassword.text?.toString().orEmpty()
            )
        }
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                binding.btnSubmit.performClick()
                true
            } else false
        }
        binding.btnToggleMode.setOnClickListener { viewModel.toggleMode() }
        binding.btnForgotPassword.setOnClickListener {
            viewModel.resetPassword(binding.etEmail.text?.toString().orEmpty())
        }
        binding.btnGoogle.setOnClickListener { startGoogleSignIn() }

        listOf(binding.etName, binding.etEmail, binding.etPassword).forEach { editText ->
            editText.doAfterTextChanged { viewModel.onInputChanged() }
        }

        collectFlow(viewModel.uiState) { render(it) }
        collectFlow(viewModel.messages) { showMessage(it) }
    }

    private fun render(state: AuthUiState) {
        binding.progress.isVisible = state.isLoading
        binding.btnSubmit.isEnabled = !state.isLoading
        binding.btnGoogle.isEnabled = !state.isLoading
        binding.btnToggleMode.isEnabled = !state.isLoading
        binding.btnForgotPassword.isEnabled = !state.isLoading

        binding.tilName.isVisible = state.isRegisterMode
        binding.btnForgotPassword.isVisible = !state.isRegisterMode
        binding.btnSubmit.setText(if (state.isRegisterMode) R.string.action_register else R.string.action_sign_in)
        binding.btnToggleMode.setText(
            if (state.isRegisterMode) R.string.login_switch_to_login else R.string.login_switch_to_register
        )

        binding.tilName.error = state.nameError
        binding.tilEmail.error = state.emailError
        binding.tilPassword.error = state.passwordError
    }

    private fun startGoogleSignIn() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.onGoogleStarted()
            try {
                // default_web_client_id: google-services.json'dan derleme sırasında otomatik üretilir
                val idToken = googleSignInHelper.requestIdToken(
                    requireActivity(),
                    getString(R.string.default_web_client_id)
                )
                viewModel.signInWithGoogle(idToken)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                viewModel.onGoogleFailed(null)   // kullanıcı vazgeçti
            } catch (e: Exception) {
                viewModel.onGoogleFailed(googleErrorMessage(e))
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
