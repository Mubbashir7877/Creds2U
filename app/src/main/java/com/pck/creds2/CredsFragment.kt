package com.pck.creds2


import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import com.pck.creds2.databinding.FragmentCredsBinding
import com.pck.creds2.ui.BarcodePane


class CredsFragment : Fragment() {
    private var _binding: FragmentCredsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCredsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnSetQuick.setOnClickListener {
            val input = EditText(requireContext())
            input.hint = "ABC"
            AlertDialog.Builder(requireContext())
                .setTitle("Quick key (3 letters)")
                .setView(input)
                .setPositiveButton("Done") { _, _ ->
                    val raw = input.text.toString().trim().uppercase()
                    if (raw.matches(Regex("^[A-Z]{3}$"))) {
                        Settings.setQuick(requireContext(), raw)
                        render()
                    } else {
                        binding.labelQuick.text = "Must be exactly 3 letters (A–Z)."
                    }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        render()
    }

    private fun render() {
        val text = Settings.getQuick(requireContext())
        binding.labelQuick.text = text
        (binding.barcodeQuick as BarcodePane)
            .setData(BarcodePane.Data(BarcodePane.Type.CODE39, text))
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
