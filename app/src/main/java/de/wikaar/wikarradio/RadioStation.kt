package de.wikaar.wikarradio

data class RadioStation(
    val id: String, val name: String, val country: String,
    val tags: String, val streamUrl: String, val favicon: String
)
