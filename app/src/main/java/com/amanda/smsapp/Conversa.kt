package com.amanda.smsapp

data class Conversa(
    val phone: String,
    var name: String = phone,
    val messages: MutableList<Message> = mutableListOf()
)
