package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.ActivityCustomerRequestsBinding
import com.example.myapplication.databinding.ItemCustomerRequestBinding

/**
 * Screen for the Owner to review pending customer registration requests
 * and Approve or Reject each request.
 */
class CustomerRequestsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerRequestsBinding
    private lateinit var adapter: CustomerRequestAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCustomerRequestsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurePurpleHeaderScreen(binding.topBar, binding.rvCustomerRequests)
        binding.tvHeaderTitle.applyGoldGradient()

        setupRecyclerView()
        binding.btnBack.setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        refreshRequests()
    }

    private fun setupRecyclerView() {
        adapter = CustomerRequestAdapter(
            onApprove = { request ->
                CustomerStore.approveRequest(this, request)
                Toast.makeText(
                    this,
                    getString(R.string.msg_customer_approved, request.name),
                    Toast.LENGTH_SHORT
                ).show()
                refreshRequests()
            },
            onReject = { request ->
                CustomerStore.rejectRequest(this, request)
                Toast.makeText(
                    this,
                    getString(R.string.msg_customer_rejected, request.name),
                    Toast.LENGTH_SHORT
                ).show()
                refreshRequests()
            }
        )
        binding.rvCustomerRequests.layoutManager = LinearLayoutManager(this)
        binding.rvCustomerRequests.adapter = adapter
    }

    private fun refreshRequests() {
        val requests = CustomerStore.getPendingRequests(this)
        adapter.submitList(requests)
        binding.tvEmptyState.visibility = if (requests.isEmpty()) View.VISIBLE else View.GONE
    }

    private class CustomerRequestAdapter(
        private val onApprove: (CustomerStore.CustomerRequest) -> Unit,
        private val onReject: (CustomerStore.CustomerRequest) -> Unit
    ) : RecyclerView.Adapter<CustomerRequestAdapter.RequestViewHolder>() {

        private val items = mutableListOf<CustomerStore.CustomerRequest>()

        fun submitList(newItems: List<CustomerStore.CustomerRequest>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
            val binding = ItemCustomerRequestBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return RequestViewHolder(binding)
        }

        override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        inner class RequestViewHolder(
            private val itemBinding: ItemCustomerRequestBinding
        ) : RecyclerView.ViewHolder(itemBinding.root) {

            fun bind(request: CustomerStore.CustomerRequest) {
                itemBinding.tvCustomerName.text = request.name
                itemBinding.tvCustomerPhone.text = request.phone
                itemBinding.tvRequestDate.text = request.requestDate
                itemBinding.btnApprove.setOnClickListener { onApprove(request) }
                itemBinding.btnReject.setOnClickListener { onReject(request) }
            }
        }
    }
}
