package com.example.myapplication

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.databinding.FragmentCustomerNotificationsBinding
import com.example.myapplication.databinding.ItemCustomerNotificationBinding

/**
 * Customer Notifications tab displaying alerts sent by the shop owner from MongoDB.
 */
class CustomerNotificationsFragment : Fragment() {

    private var _binding: FragmentCustomerNotificationsBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: NotificationAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCustomerNotificationsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyTopSystemBarInset(binding.topBar)

        adapter = NotificationAdapter()
        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadNotifications()
    }

    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden && _binding != null) {
            loadNotifications()
        }
    }

    fun loadNotifications() {
        val ctx = context ?: return
        NotificationApiClient.fetchNotifications(ctx, notifyIfNew = false) { list, _ ->
            if (!isAdded || _binding == null) return@fetchNotifications
            if (list != null) {
                adapter.submitList(list)
                binding.tvEmptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                list.firstOrNull()?.let { NotificationApiClient.markLatestAsSeen(ctx, it.id) }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class NotificationAdapter :
        RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

        private val items = mutableListOf<NotificationApiClient.NotificationItem>()

        fun submitList(newItems: List<NotificationApiClient.NotificationItem>) {
            items.clear()
            items.addAll(newItems)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
            val binding = ItemCustomerNotificationBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return NotificationViewHolder(binding)
        }

        override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
            holder.bind(items[position])
        }

        override fun getItemCount(): Int = items.size

        class NotificationViewHolder(
            private val itemBinding: ItemCustomerNotificationBinding
        ) : RecyclerView.ViewHolder(itemBinding.root) {

            fun bind(item: NotificationApiClient.NotificationItem) {
                itemBinding.tvNotifTitle.text = item.title
                itemBinding.tvNotifMessage.text = item.message
                itemBinding.tvNotifTime.text = item.timeLabel
            }
        }
    }
}
