package com.example.myapplication

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.FragmentCustomerListBinding
import com.example.myapplication.databinding.ItemCustomerBinding

/**
 * Customers tab fragment with real-time search and one-tap Active / Inactive toggle
 * synced directly with MongoDB Atlas.
 */
class CustomerListFragment : Fragment() {

    private var _binding: FragmentCustomerListBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: CustomerAdapter
    private var allCustomers: List<CustomerStore.Customer> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCustomerListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)

        setupRecyclerView()
        setupSearch()
        binding.btnBack.setOnClickListener {
            (activity as? OwnerDashboardActivity)?.selectTab(OwnerNavTab.HOME)
        }
    }

    override fun onResume() {
        super.onResume()
        reloadCustomers()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            reloadCustomers()
        }
    }

    private fun setupRecyclerView() {
        adapter = CustomerAdapter(
            onToggleStatus = { customer -> toggleStatus(customer) },
            onRowClick = { customer -> showCustomerDetailsDialog(customer) }
        )
        binding.rvCustomers.layoutManager = LinearLayoutManager(requireContext())
        binding.rvCustomers.adapter = adapter
    }

    private fun setupSearch() {
        binding.etSearchCustomer.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                applyFilter(s?.toString().orEmpty())
            }
        })
    }

    private fun reloadCustomers() {
        val ctx = context ?: return
        CustomerApiClient.fetchCustomers(ctx) { list, _ ->
            if (!isAdded || _binding == null) return@fetchCustomers
            if (list != null) {
                allCustomers = list
                applyFilter(binding.etSearchCustomer.text?.toString().orEmpty())
            } else {
                allCustomers = CustomerStore.getCustomers(ctx)
                applyFilter(binding.etSearchCustomer.text?.toString().orEmpty())
            }
        }
    }

    private fun applyFilter(query: String) {
        val trimmed = query.trim().lowercase()
        val filtered = if (trimmed.isEmpty()) {
            allCustomers
        } else {
            allCustomers.filter {
                it.name.lowercase().contains(trimmed) || it.phone.lowercase().contains(trimmed)
            }
        }
        adapter.submitList(filtered)
        binding.tvEmptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun toggleStatus(customer: CustomerStore.Customer) {
        val ctx = context ?: return
        CustomerApiClient.toggleCustomerStatus(ctx, customer.id) { updated, err ->
            if (!isAdded || _binding == null) return@toggleCustomerStatus
            if (updated != null) {
                val statusLabel = getString(
                    if (updated.isActive) R.string.status_active else R.string.status_inactive
                )
                Toast.makeText(
                    ctx,
                    getString(R.string.msg_customer_status_updated, updated.name, statusLabel),
                    Toast.LENGTH_SHORT
                ).show()
                reloadCustomers()
            } else {
                Toast.makeText(ctx, err ?: "Failed to update status", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showCustomerDetailsDialog(customer: CustomerStore.Customer) {
        val currentStatus = getString(
            if (customer.isActive) R.string.status_active else R.string.status_inactive
        )
        val toggleActionText = getString(
            if (customer.isActive) R.string.action_mark_inactive else R.string.action_mark_active
        )
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.customer_details_title)
            .setMessage("${customer.name}\n${customer.phone}\nStatus: $currentStatus")
            .setPositiveButton(toggleActionText) { _, _ ->
                toggleStatus(customer)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class CustomerAdapter(
        private val onToggleStatus: (CustomerStore.Customer) -> Unit,
        private val onRowClick: (CustomerStore.Customer) -> Unit
    ) : RecyclerView.Adapter<CustomerAdapter.CustomerViewHolder>() {

        private val items = mutableListOf<CustomerStore.Customer>()

        fun submitList(newItems: List<CustomerStore.Customer>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CustomerViewHolder {
            val binding = ItemCustomerBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return CustomerViewHolder(binding)
        }

        override fun onBindViewHolder(holder: CustomerViewHolder, position: Int) {
            holder.bind(items[position], isLast = position == items.lastIndex)
        }

        override fun getItemCount(): Int = items.size

        inner class CustomerViewHolder(
            private val itemBinding: ItemCustomerBinding
        ) : RecyclerView.ViewHolder(itemBinding.root) {

            fun bind(customer: CustomerStore.Customer, isLast: Boolean) {
                itemBinding.tvCustomerName.text = customer.name
                itemBinding.tvCustomerPhone.text = customer.phone

                if (customer.isActive) {
                    itemBinding.tvStatusBadge.setText(R.string.status_active)
                    itemBinding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_active)
                } else {
                    itemBinding.tvStatusBadge.setText(R.string.status_inactive)
                    itemBinding.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_inactive)
                }

                itemBinding.viewDivider.visibility = if (isLast) View.GONE else View.VISIBLE

                itemBinding.tvStatusBadge.setOnClickListener {
                    onToggleStatus(customer)
                }
                itemBinding.root.setOnClickListener {
                    onRowClick(customer)
                }
            }
        }
    }
}
