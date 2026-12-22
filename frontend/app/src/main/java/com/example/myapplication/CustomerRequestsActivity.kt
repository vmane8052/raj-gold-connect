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
 * from MongoDB Atlas and Approve or Reject each request.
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
                CustomerApiClient.approveRequest(this, request.id) { ok, err ->
                    if (isFinishing || isDestroyed) return@approveRequest
                    if (ok) {
                        Toast.makeText(
                            this,
                            getString(R.string.msg_customer_approved, request.name),
                            Toast.LENGTH_SHORT
                        ).show()
                        refreshRequests()
                    } else {
                        Toast.makeText(this, err ?: "Failed to approve request", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onReject = { request ->
                CustomerApiClient.rejectRequest(this, request.id) { ok, err ->
                    if (isFinishing || isDestroyed) return@rejectRequest
                    if (ok) {
                        Toast.makeText(
                            this,
                            getString(R.string.msg_customer_rejected, request.name),
                            Toast.LENGTH_SHORT
                        ).show()
                        refreshRequests()
                    } else {
                        Toast.makeText(this, err ?: "Failed to reject request", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        )
        binding.rvCustomerRequests.layoutManager = LinearLayoutManager(this)
        binding.rvCustomerRequests.adapter = adapter
    }

    private fun refreshRequests() {
        CustomerApiClient.fetchPendingRequests(this) { list, err ->
            if (isFinishing || isDestroyed) return@fetchPendingRequests
            if (list != null) {
                adapter.submitList(list)
                binding.tvEmptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } else {
                val fallback = CustomerStore.getPendingRequests(this)
                adapter.submitList(fallback)
                binding.tvEmptyState.visibility = if (fallback.isEmpty()) View.VISIBLE else View.GONE
                if (!err.isNullOrBlank()) {
                    Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
                }
            }
        }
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
