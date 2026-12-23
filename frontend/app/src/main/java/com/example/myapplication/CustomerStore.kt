package com.example.myapplication

/**
 * Customer data models backed by MongoDB Atlas (`user` collection) via CustomerApiClient.
 */
object CustomerStore {

    data class CustomerRequest(
        val id: String,
        val name: String,
        val phone: String,
        val requestDate: String
    )

    data class Customer(
        val id: String,
        val name: String,
        val phone: String,
        val isActive: Boolean
    )
}
