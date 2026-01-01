package com.mainsim.info

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.google.gson.Gson

class SimDataDialogFragment : DialogFragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.result, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val simDataJson = arguments?.getString("simData")
        if (simDataJson != null) {
            val simData = Gson().fromJson(simDataJson, SimDataResponse::class.java)
            displayData(simData)
        }

        view.findViewById<Button>(R.id.btnClose).setOnClickListener {
            dismiss() // Close the dialog
        }

        view.findViewById<Button>(R.id.btnFind).setOnClickListener {
            dismiss() // Close the dialog
            Toast.makeText(requireContext(), "Find button clicked", Toast.LENGTH_SHORT).show()

        }



    }

    private fun displayData(simData: SimDataResponse) {
        view?.apply {
            findViewById<TextView>(R.id.tvPhoneNumber).text = simData.phoneNumber ?: "N/A"
            findViewById<TextView>(R.id.nmbrname).text = simData.name ?: "N/A"
            findViewById<TextView>(R.id.tvLocation).text = simData.address?.replace("\\r", "")?.trim() ?: "N/A"
            findViewById<TextView>(R.id.tvCnic).text = simData.cnic ?: "N/A"
            // You can add logic for the operator later if needed
            findViewById<TextView>(R.id.tvOperator).text = "N/A"
        }
    }

    override fun onStart() {
        super.onStart()
        // Set the dialog's width
        dialog?.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    companion object {
        fun newInstance(simData: SimDataResponse): SimDataDialogFragment {
            val args = Bundle().apply {
                // Pass the SimDataResponse object as a JSON string
                putString("simData", Gson().toJson(simData))
            }
            return SimDataDialogFragment().apply {
                arguments = args
            }
        }
    }
}
