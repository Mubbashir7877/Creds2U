package com.pck.creds2


import android.app.AlertDialog
import android.os.Bundle
import android.view.*
import android.widget.EditText
import androidx.fragment.app.Fragment
import com.pck.creds2.databinding.FragmentLoginBinding
import com.pck.creds2.ui.BarcodePane

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnSetId.setOnClickListener {
            val input = EditText(requireContext()); input.hint = "1234567"
            AlertDialog.Builder(requireContext())
                .setTitle("ID (7 digits)")
                .setView(input)
                .setPositiveButton("Done") { _, _ ->
                    val v = input.text.toString().trim()
                    if (v.matches(Regex("^\\d{7}$"))) {
                        Settings.setId(requireContext(), v)
                        render()
                    } else binding.barcodeId.contentDescription = "ID must be 7 digits."
                }.setNegativeButton("Cancel", null).show()
        }

        binding.btnSetPw.setOnClickListener {
            val input = EditText(requireContext()); input.hint = "min 12 chars"
            AlertDialog.Builder(requireContext())
                .setTitle("Password (≥12)")
                .setView(input)
                .setPositiveButton("Done") { _, _ ->
                    val p = input.text.toString()
                    if (p.length in 12..18 && p.matches(Regex("^[ -~]+$"))) { // printable ASCII only
                        Settings.setPw(requireContext(), p)
                        render()
                    }// else ignore for now
                }.setNegativeButton("Cancel", null).show()
        }
        render()
    }

    private fun render() {
        if (_binding == null) return  // view gone, ignore late callbacks
        (binding.barcodeId as BarcodePane).setData(
            BarcodePane.Data(BarcodePane.Type.CODE128_ID, Settings.getId(requireContext()))
        )
        (binding.barcodePw as BarcodePane).setData(
            BarcodePane.Data(BarcodePane.Type.CODE128_PW, Settings.getPw(requireContext()))
        )
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}
